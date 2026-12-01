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
 * to surface supportive patterns and replacement routines without assuming causation from correlation.
 */
@Service
public class TriggerIntelligenceService {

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
                String reason = normalizeTrigger(log.getTriggerReason());
                triggerCounts.merge(reason, 1, Integer::sum);
                hourCounts.merge(log.getEventTime().getHour(), 1, Integer::sum);
            }
        }
        for (CravingLog c : cravings) {
            String reason = normalizeTrigger(c.getTriggerType());
            triggerCounts.merge(reason, 1, Integer::sum);
        }
        for (JournalEntry j : journals) {
            if (j.isExperiencedCraving() && j.getBeforeCraving() != null && !j.getBeforeCraving().isBlank()) {
                triggerCounts.merge(normalizeTrigger(j.getBeforeCraving()), 1, Integer::sum);
            }
        }

        // Seed from user's onboarding triggers if no logs exist yet
        if (triggerCounts.isEmpty() && user.getTriggers() != null && !user.getTriggers().isBlank()) {
            for (String t : user.getTriggers().split(",")) {
                if (!t.isBlank()) {
                    triggerCounts.put(t.trim(), 0);
                }
            }
        }

        List<TriggerInsightDto> insights = triggerCounts.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(entry -> buildInsight(entry.getKey(), entry.getValue()))
                .toList();

        // Persist latest insight summary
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
                new SocialRefusalScript("Friends offer a cigarette on break", "\"I'm taking a break from smoking right now — grab a tea with me instead?\""),
                new SocialRefusalScript("Post-lunch group smoke", "\"I'm doing a quick 5-minute walk after lunch to clear my head — catch you in a bit!\""),
                new SocialRefusalScript("Stressful social gathering", "\"I'm good, thanks! Trying to protect my stamina this week.\"")
        );

        return new TriggerAnalysisBundle(
                "Note: Trigger patterns highlight observed correlations in your logs and non-excluded journal entries. They are supportive suggestions, not psychological or medical diagnoses.",
                insights,
                interventions,
                scripts
        );
    }

    private TriggerInsightDto buildInsight(String trigger, int count) {
        String evidence = count > 0
                ? String.format("Observed %d time(s) across your smoking logs, craving checks, and journal reflections.", count)
                : "Selected in your personal trigger profile during onboarding.";
        String pattern = switch (trigger.toLowerCase()) {
            case "after meals" -> "Repeated smoking or cravings soon after meals (such as lunch breaks).";
            case "when bored", "boredom" -> "Urges appear during unscheduled gaps or low-stimulation moments.";
            case "during anxiety", "anxiety", "stressed", "stress" -> "Cravings correlate with anxious or high-pressure moments.";
            case "while studying", "studying" -> "Urges surface during study breaks or mental fatigue.";
            case "with friends", "social pressure" -> "Social breaks with peers often cue smoking habits.";
            default -> "Noticed around '" + trigger + "' moments.";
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
                LocalTime t2 = t1.plusMinutes(10);
                LocalTime t3 = t1.plusMinutes(15);
                LocalTime t4 = t1.plusMinutes(20);
                String plan = String.format("%s: %s · %s: 5-min walk · %s: Listen to music or hydrate · %s: Return refreshed",
                        t1, ev.getTitle(), t2, t3, t4);
                list.add(new TimetableInterventionDto(t1 + " – " + ev.getEndTime(), ev.getTitle(), plan));
            }
        }
        if (list.isEmpty() && logs.stream().anyMatch(SmokingLog::isSmoked)) {
            int peakHour = hourCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(13);
            LocalTime t = LocalTime.of(peakHour, 0);
            list.add(new TimetableInterventionDto(
                    t + " window",
                    "Most frequent smoking hour",
                    t + ": Hydrate · " + t.plusMinutes(10) + ": 5-minute walk · " + t.plusMinutes(15) + ": Music or lemon water"));
        }
        return list;
    }

    private String normalizeTrigger(String raw) {
        if (raw == null || raw.isBlank()) return "Unspecified moment";
        return raw.trim();
    }
}
