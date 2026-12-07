package com.quitter.api.ai;

import com.quitter.api.craving.CravingController;
import com.quitter.api.craving.CravingLog;
import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.journal.JournalEntry;
import com.quitter.api.journal.JournalEntryRepository;
import com.quitter.api.smoking.SmokingLog;
import com.quitter.api.smoking.SmokingLogRepository;
import com.quitter.api.timetable.TimetableEvent;
import com.quitter.api.timetable.TimetableEventRepository;
import com.quitter.api.user.AppUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;

/**
 * Trigger Intelligence Engine:
 * Correlates smoking times, cravings, non-excluded journal entries, and timetable breaks
 * into concise, supportive suggestions without assuming causation from correlation.
 */
@Service
public class TriggerIntelligenceService {

    private static final Set<String> IGNORED_TRIGGERS = Set.of(
            "smoke-free check-in", "quick add", "unspecified", "unspecified moment", "corrected entry", "other"
    );

    public record TriggerInsightDto(
            String triggerName,
            long occurrences,
            String detectedPattern,
            String evidenceExplanation,
            String suggestedResponse
    ) {}

    public record TimetableInterventionDto(
            String timeSlot,
            String riskyActivity,
            String suggestedRoutine
    ) {}

    public record SocialRefusalScript(String scenario, String script) {}

    public record TriggerAnalysisBundle(
            String disclaimer,
            List<TriggerInsightDto> insights,
            List<TimetableInterventionDto> timetableInterventions,
            List<SocialRefusalScript> socialScripts
    ) {}

    private final SmokingLogRepository smokingLogRepository;
    private final CravingLogRepository cravingRepository;
    private final JournalEntryRepository journalRepository;
    private final TimetableEventRepository timetableRepository;
    private final AIInsightRepository aiInsightRepository;

    public TriggerIntelligenceService(
            SmokingLogRepository smokingLogRepository,
            CravingLogRepository cravingRepository,
            JournalEntryRepository journalRepository,
            TimetableEventRepository timetableRepository,
            AIInsightRepository aiInsightRepository) {
        this.smokingLogRepository = smokingLogRepository;
        this.cravingRepository = cravingRepository;
        this.journalRepository = journalRepository;
        this.timetableRepository = timetableRepository;
        this.aiInsightRepository = aiInsightRepository;
    }

    @Transactional
    public TriggerAnalysisBundle analyze(AppUser user) {
        List<SmokingLog> smokingLogs = smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        List<CravingLog> cravings = cravingRepository.findByUserOrderByOccurredAtDesc(user);
        List<JournalEntry> journals = journalRepository.findByUserAndExcludeFromAiFalseOrderByEntryDateDescCreatedAtDesc(user);
        List<TimetableEvent> events = timetableRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user);

        Map<String, Integer> triggerCounts = new LinkedHashMap<>();
        Map<Integer, Integer> hourCounts = new HashMap<>();

        for (SmokingLog log : smokingLogs) {
            if (log.isSmoked()) {
                hourCounts.merge(log.getEventTime().getHour(), 1, Integer::sum);
                String reason = normalizeTrigger(log.getTriggerReason());
                if (reason != null) {
                    triggerCounts.merge(reason, 1, Integer::sum);
                }
            }
        }
        for (CravingLog c : cravings) {
            String reason = normalizeTrigger(c.getTriggerType());
            if (reason != null) {
                triggerCounts.merge(reason, 1, Integer::sum);
            }
        }
        for (JournalEntry j : journals) {
            if (j.isExperiencedCraving()) {
                String reason = normalizeTrigger(j.getBeforeCraving());
                if (reason != null) {
                    triggerCounts.merge(reason, 1, Integer::sum);
                }
            }
        }

        if (triggerCounts.isEmpty() && user.getTriggers() != null && !user.getTriggers().isBlank()) {
            for (String t : user.getTriggers().split(",")) {
                String clean = normalizeTrigger(t);
                if (clean != null) {
                    triggerCounts.put(clean, 0);
                }
            }
        }

        List<TriggerInsightDto> insights = triggerCounts.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(3)
                .map(entry -> buildInsight(entry.getKey(), entry.getValue()))
                .toList();

        if (!insights.isEmpty()) {
            TriggerInsightDto top = insights.getFirst();
            AIInsight saved = new AIInsight();
            saved.setUser(user);
            saved.setTriggerName(top.triggerName());
            saved.setDetectedPattern(top.detectedPattern());
            saved.setEvidenceExplanation(top.evidenceExplanation());
            saved.setSuggestedResponse(top.suggestedResponse());
            aiInsightRepository.save(saved);
        }

        List<TimetableInterventionDto> interventions = buildTimetableInterventions(events, smokingLogs, hourCounts);
        List<SocialRefusalScript> scripts = List.of(
                new SocialRefusalScript("Friends on a break", "\"Taking a break from smoking — grab a tea with me?\""),
                new SocialRefusalScript("After lunch", "\"Going for a quick 5-min walk — catch you in a bit!\""),
                new SocialRefusalScript("Social pressure", "\"I'm good, thanks! Protecting my stamina this week.\"")
        );

        return new TriggerAnalysisBundle(
                "Based on observed patterns in your logs — supportive suggestions only, not a diagnosis.",
                insights,
                interventions,
                scripts
        );
    }

    private TriggerInsightDto buildInsight(String trigger, int count) {
        String evidence = count > 0
                ? String.format("Logged %d time(s)", count)
                : "From onboarding profile";
        String pattern = switch (trigger.toLowerCase()) {
            case "after meals" -> "Urges appear soon after meals.";
            case "when bored", "boredom" -> "Urges appear during unscheduled gaps.";
            case "during anxiety", "anxiety", "stressed", "stress" -> "Cravings appear around stressful moments.";
            case "while studying", "studying" -> "Urges surface during study breaks.";
            case "with friends", "social pressure" -> "Social breaks often cue cravings.";
            default -> "Observed around " + trigger + ".";
        };
        String response = CravingController.suggestForTrigger(trigger);
        return new TriggerInsightDto(trigger, count, pattern, evidence, response);
    }

    private List<TimetableInterventionDto> buildTimetableInterventions(
            List<TimetableEvent> events,
            List<SmokingLog> logs,
            Map<Integer, Integer> hourCounts) {
        List<TimetableInterventionDto> list = new ArrayList<>();
        for (TimetableEvent ev : events) {
            int startHr = ev.getStartTime().getHour();
            int endHr = ev.getEndTime().getHour();
            boolean overlapsRisk = hourCounts.entrySet().stream()
                    .anyMatch(e -> e.getKey() >= startHr && e.getKey() <= endHr && e.getValue() > 0);
            if (overlapsRisk || "MEAL".equalsIgnoreCase(ev.getCategory()) || "BREAK".equalsIgnoreCase(ev.getCategory())) {
                LocalTime t1 = ev.getStartTime();
                String plan = String.format("%s %s · %s 5-min walk · %s music/water",
                        t1, ev.getTitle(), t1.plusMinutes(10), t1.plusMinutes(15));
                list.add(new TimetableInterventionDto(t1 + "–" + ev.getEndTime(), ev.getTitle(), plan));
                if (list.size() >= 2) break;
            }
        }
        if (list.isEmpty() && logs.stream().anyMatch(SmokingLog::isSmoked)) {
            int peakHour = hourCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(13);
            LocalTime t = LocalTime.of(peakHour, 0);
            list.add(new TimetableInterventionDto(
                    t.toString(),
                    "Peak smoking hour",
                    t + " Hydrate · " + t.plusMinutes(10) + " 5-min walk · " + t.plusMinutes(15) + " music"));
        }
        return list;
    }

    private String normalizeTrigger(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || IGNORED_TRIGGERS.contains(trimmed.toLowerCase())) {
            return null;
        }
        return trimmed;
    }
}
