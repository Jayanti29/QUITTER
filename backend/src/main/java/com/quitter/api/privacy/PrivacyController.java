package com.quitter.api.privacy;

import com.quitter.api.achievements.AchievementRepository;
import com.quitter.api.ai.AIInsightRepository;
import com.quitter.api.ai.LumiChatMessageRepository;
import com.quitter.api.auth.AuthController;
import com.quitter.api.books.BookProgressRepository;
import com.quitter.api.calendar.GoogleCalendarLinkRepository;
import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.journal.JournalEntryRepository;
import com.quitter.api.journal.MoodEntryRepository;
import com.quitter.api.notifications.NotificationItemRepository;
import com.quitter.api.notifications.NotificationPreferenceRepository;
import com.quitter.api.nutrition.HydrationLogRepository;
import com.quitter.api.savings.SavingsGoalRepository;
import com.quitter.api.smoking.SmokingBaselineRepository;
import com.quitter.api.smoking.SmokingController;
import com.quitter.api.smoking.SmokingLogRepository;
import com.quitter.api.timetable.HabitRepository;
import com.quitter.api.timetable.TimetableController;
import com.quitter.api.timetable.TimetableEventRepository;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import com.quitter.api.wellness.ActivityLogRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/privacy")
public class PrivacyController {

    public record PrivacySettingsRequest(boolean localOnlyMode, String newPin, boolean clearPin) {}
    public record PrivacySettingsResponse(boolean localOnlyMode, boolean pinEnabled) {}
    public record PinVerifyRequest(String pin) {}
    public record PinVerifyResponse(boolean valid) {}

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository smokingLogRepository;
    private final CravingLogRepository cravingRepository;
    private final JournalEntryRepository journalRepository;
    private final MoodEntryRepository moodRepository;
    private final TimetableEventRepository timetableRepository;
    private final HabitRepository habitRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final ActivityLogRepository activityRepository;
    private final HydrationLogRepository hydrationRepository;
    private final BookProgressRepository bookRepository;
    private final AchievementRepository achievementRepository;
    private final LumiChatMessageRepository chatRepository;
    private final AIInsightRepository insightRepository;
    private final NotificationItemRepository notifItemRepository;
    private final NotificationPreferenceRepository notifPrefRepository;
    private final GoogleCalendarLinkRepository calendarLinkRepository;

    public PrivacyController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository smokingLogRepository,
            CravingLogRepository cravingRepository,
            JournalEntryRepository journalRepository,
            MoodEntryRepository moodRepository,
            TimetableEventRepository timetableRepository,
            HabitRepository habitRepository,
            SavingsGoalRepository savingsGoalRepository,
            ActivityLogRepository activityRepository,
            HydrationLogRepository hydrationRepository,
            BookProgressRepository bookRepository,
            AchievementRepository achievementRepository,
            LumiChatMessageRepository chatRepository,
            AIInsightRepository insightRepository,
            NotificationItemRepository notifItemRepository,
            NotificationPreferenceRepository notifPrefRepository,
            GoogleCalendarLinkRepository calendarLinkRepository) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.baselineRepository = baselineRepository;
        this.smokingLogRepository = smokingLogRepository;
        this.cravingRepository = cravingRepository;
        this.journalRepository = journalRepository;
        this.moodRepository = moodRepository;
        this.timetableRepository = timetableRepository;
        this.habitRepository = habitRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.activityRepository = activityRepository;
        this.hydrationRepository = hydrationRepository;
        this.bookRepository = bookRepository;
        this.achievementRepository = achievementRepository;
        this.chatRepository = chatRepository;
        this.insightRepository = insightRepository;
        this.notifItemRepository = notifItemRepository;
        this.notifPrefRepository = notifPrefRepository;
        this.calendarLinkRepository = calendarLinkRepository;
    }

    @GetMapping("/settings")
    public PrivacySettingsResponse getSettings(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return new PrivacySettingsResponse(user.isLocalOnlyMode(), user.getPrivatePinHash() != null);
    }

    @PutMapping("/settings")
    @Transactional
    public PrivacySettingsResponse updateSettings(Authentication authentication, @RequestBody PrivacySettingsRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        user.setLocalOnlyMode(req.localOnlyMode());
        if (req.clearPin()) {
            user.setPrivatePinHash(null);
        } else if (req.newPin() != null && !req.newPin().isBlank()) {
            if (req.newPin().trim().length() < 4) {
                throw new IllegalArgumentException("PIN must be at least 4 characters.");
            }
            user.setPrivatePinHash(passwordEncoder.encode(req.newPin().trim()));
        }
        user = userRepository.save(user);
        return new PrivacySettingsResponse(user.isLocalOnlyMode(), user.getPrivatePinHash() != null);
    }

    @PostMapping("/verify-pin")
    public PinVerifyResponse verifyPin(Authentication authentication, @RequestBody PinVerifyRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        if (user.getPrivatePinHash() == null) {
            return new PinVerifyResponse(true);
        }
        boolean ok = req.pin() != null && passwordEncoder.matches(req.pin().trim(), user.getPrivatePinHash());
        return new PinVerifyResponse(ok);
    }

    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> exportAllUserData(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        Map<String, Object> bundle = new LinkedHashMap<>();
        bundle.put("exportedAt", Instant.now().toString());
        bundle.put("user", AuthController.toSummary(user));
        bundle.put("baselines", baselineRepository.findByUserOrderByEffectiveFromDesc(user).stream().map(SmokingController::toBaselineResponse).toList());
        bundle.put("smokingLogs", smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user).stream().map(SmokingController::toLogResponse).toList());
        bundle.put("timetable", timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user).stream().map(TimetableController::toResponse).toList());
        bundle.put("journalCount", journalRepository.countByUser(user));
        bundle.put("achievementsCount", achievementRepository.findByUserOrderByUnlockedAtDesc(user).size());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quitter-backup.json")
                .contentType(MediaType.APPLICATION_JSON)
                .body(bundle);
    }

    @DeleteMapping("/account")
    @Transactional
    public void deleteAccount(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        notifItemRepository.deleteAll(notifItemRepository.findByUserOrderByCreatedAtDesc(user));
        notifPrefRepository.findByUser(user).ifPresent(notifPrefRepository::delete);
        calendarLinkRepository.findByUser(user).ifPresent(calendarLinkRepository::delete);
        insightRepository.deleteAll(insightRepository.findByUserOrderByGeneratedAtDesc(user));
        chatRepository.deleteAll(chatRepository.findTop30ByUserOrderByCreatedAtDesc(user));
        achievementRepository.deleteAll(achievementRepository.findByUserOrderByUnlockedAtDesc(user));
        bookRepository.deleteAll(bookRepository.findByUser(user));
        hydrationRepository.deleteAll(hydrationRepository.findByUserOrderByLoggedAtDesc(user));
        activityRepository.deleteAll(activityRepository.findByUserOrderByActivityDateDescCreatedAtDesc(user));
        savingsGoalRepository.deleteAll(savingsGoalRepository.findByUserOrderByCreatedAtDesc(user));
        habitRepository.deleteAll(habitRepository.findByUserOrderByCreatedAtAsc(user));
        timetableRepository.deleteAll(timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user));
        moodRepository.deleteAll(moodRepository.findByUserOrderByRecordedAtDesc(user));
        journalRepository.deleteAll(journalRepository.findByUserOrderByEntryDateDescCreatedAtDesc(user));
        cravingRepository.deleteAll(cravingRepository.findByUserOrderByOccurredAtDesc(user));
        smokingLogRepository.deleteAll(smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user));
        baselineRepository.deleteAll(baselineRepository.findByUserOrderByEffectiveFromDesc(user));
        userRepository.delete(user);
    }
}
