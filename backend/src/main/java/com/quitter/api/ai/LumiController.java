package com.quitter.api.ai;

import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.journal.JournalEntry;
import com.quitter.api.journal.JournalEntryRepository;
import com.quitter.api.smoking.*;
import com.quitter.api.timetable.TimetableEventRepository;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/lumi")
public class LumiController {

    public record MoodCheckInRequest(@NotBlank String mood) {}
    public record LumiReply(String mood, String message) {}

    public record ChatRequest(@NotBlank String message) {}
    public record ChatMessageDto(Long id, String role, String content, Instant createdAt) {}

    public record WeeklyAiReportResponse(
            LocalDate weekStart,
            LocalDate weekEnd,
            int weeklyCigarettes,
            int totalSmokeFreeDays,
            double estimatedMoneySaved,
            long cravingsResisted,
            List<String> commonEmotionalThemes,
            List<TriggerIntelligenceService.TriggerInsightDto> topTriggers,
            String narrativeSummary,
            String nextWeekGentlePlan,
            String disclaimer
    ) {}

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final LumiAiService lumiAiService;
    private final LumiChatMessageRepository chatRepository;
    private final TriggerIntelligenceService triggerService;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository smokingLogRepository;
    private final SmokingCalculationService calculationService;
    private final JournalEntryRepository journalRepository;
    private final CravingLogRepository cravingRepository;
    private final TimetableEventRepository timetableRepository;

    public LumiController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            LumiAiService lumiAiService,
            LumiChatMessageRepository chatRepository,
            TriggerIntelligenceService triggerService,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository smokingLogRepository,
            SmokingCalculationService calculationService,
            JournalEntryRepository journalRepository,
            CravingLogRepository cravingRepository,
            TimetableEventRepository timetableRepository) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.lumiAiService = lumiAiService;
        this.chatRepository = chatRepository;
        this.triggerService = triggerService;
        this.baselineRepository = baselineRepository;
        this.smokingLogRepository = smokingLogRepository;
        this.calculationService = calculationService;
        this.journalRepository = journalRepository;
        this.cravingRepository = cravingRepository;
        this.timetableRepository = timetableRepository;
    }

    @PostMapping("/mood-checkin")
    public LumiReply moodCheckIn(Authentication authentication, @Valid @RequestBody MoodCheckInRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        user.setLatestMood(req.mood().trim());
        userRepository.save(user);
        String reply = lumiAiService.generateMoodCheckInReply(user, req.mood());
        return new LumiReply(user.getLatestMood(), reply);
    }

    @GetMapping("/chat")
    public List<ChatMessageDto> getChatHistory(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        List<LumiChatMessage> recent = new ArrayList<>(chatRepository.findTop30ByUserOrderByCreatedAtDesc(user));
        Collections.reverse(recent);
        return recent.stream()
                .map(m -> new ChatMessageDto(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt()))
                .toList();
    }

    @PostMapping("/chat")
    @Transactional
    public ChatMessageDto sendMessage(Authentication authentication, @Valid @RequestBody ChatRequest req) {
        AppUser user = currentUserService.requireUser(authentication);

        LumiChatMessage userMsg = new LumiChatMessage();
        userMsg.setUser(user);
        userMsg.setRole("USER");
        userMsg.setContent(req.message().trim());
        chatRepository.save(userMsg);

        String context = buildConsentedContext(user);
        String replyText = lumiAiService.chatWithLumi(user, req.message().trim(), context);

        LumiChatMessage aiMsg = new LumiChatMessage();
        aiMsg.setUser(user);
        aiMsg.setRole("LUMI");
        aiMsg.setContent(replyText);
        aiMsg = chatRepository.save(aiMsg);

        return new ChatMessageDto(aiMsg.getId(), aiMsg.getRole(), aiMsg.getContent(), aiMsg.getCreatedAt());
    }

    @GetMapping("/triggers")
    public TriggerIntelligenceService.TriggerAnalysisBundle getTriggerAnalysis(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return triggerService.analyze(user);
    }

    @GetMapping("/weekly-report")
    public WeeklyAiReportResponse getWeeklyReport(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);

        SmokingBaseline baseline = baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline b = new SmokingBaseline();
                    b.setUser(user);
                    return b;
                });
        List<SmokingLog> logs = smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        SmokingCalculationService.OverallStats stats = calculationService.computeOverallStats(user, baseline, logs, today);
        TriggerIntelligenceService.TriggerAnalysisBundle triggerBundle = triggerService.analyze(user);

        List<JournalEntry> nonExcludedJournals = journalRepository.findByUserAndExcludeFromAiFalseOrderByEntryDateDescCreatedAtDesc(user);
        List<String> themes = nonExcludedJournals.stream()
                .filter(j -> !j.getEntryDate().isBefore(weekStart))
                .map(JournalEntry::getMood)
                .distinct()
                .limit(5)
                .toList();
        if (themes.isEmpty()) {
            themes = List.of(user.getLatestMood() != null ? user.getLatestMood() : "Steady");
        }

        long cravingsResisted = cravingRepository.countByUserAndCravingPassedTrue(user);
        String summaryInput = String.format(
                "Weekly smoked: %d, Smoke-free days: %d, Total avoided: %d, Saved: %s%.0f, Cravings resisted: %d, Moods: %s",
                stats.weeklyCigarettes(), stats.totalSmokeFreeDays(), stats.totalCigarettesAvoided(),
                baseline.getCurrencySymbol(), stats.totalEstimatedMoneySaved(), cravingsResisted, themes);

        String narrative = lumiAiService.generateWeeklyInsightNarrative(user, summaryInput);
        String nextPlan = triggerBundle.timetableInterventions().isEmpty()
                ? "Schedule a 5-minute walk after lunch and check in with Lumi whenever boredom strikes."
                : triggerBundle.timetableInterventions().getFirst().suggestedRoutine();

        return new WeeklyAiReportResponse(
                weekStart,
                today,
                stats.weeklyCigarettes(),
                stats.totalSmokeFreeDays(),
                stats.totalEstimatedMoneySaved(),
                cravingsResisted,
                themes,
                triggerBundle.insights(),
                narrative,
                nextPlan,
                "Weekly AI insights highlight observed trends only and do not diagnose medical or psychological conditions."
        );
    }

    private String buildConsentedContext(AppUser user) {
        if (!user.isAiConsentGranted()) {
            return "AI consent disabled: using general supportive wellness context only.";
        }
        long timetableBlocks = timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user).size();
        long nonExcludedJournals = journalRepository.findByUserAndExcludeFromAiFalseOrderByEntryDateDescCreatedAtDesc(user).size();
        long cravingsResisted = cravingRepository.countByUserAndCravingPassedTrue(user);
        return String.format(
                "Personality: %s | Interests: %s | Goals: %s | Triggers: %s | Latest mood: %s | Timetable blocks: %d | Consented journal entries: %d | Cravings resisted: %d",
                user.getPersonalityTraits(), user.getInterests(), user.getGoals(), user.getTriggers(),
                user.getLatestMood(), timetableBlocks, nonExcludedJournals, cravingsResisted);
    }
}
