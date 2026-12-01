package com.quitter.api.reports;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.quitter.api.achievements.Achievement;
import com.quitter.api.achievements.AchievementRepository;
import com.quitter.api.craving.CravingLog;
import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.journal.MoodEntry;
import com.quitter.api.journal.MoodEntryRepository;
import com.quitter.api.smoking.*;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import com.quitter.api.wellness.ActivityLog;
import com.quitter.api.wellness.ActivityLogRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
public class AnalyticsController {

    public record AnalyticsBundle(
            LocalDate startDate,
            LocalDate endDate,
            String currencySymbol,
            int totalCigarettesSmoked,
            int totalCigarettesAvoided,
            double totalEstimatedMoneySaved,
            int smokeFreeDays,
            int currentStreak,
            int longestStreak,
            long cravingsLogged,
            long cravingsResisted,
            int exerciseSessions,
            int exerciseMinutes,
            int unlockedAchievements,
            Map<String, Long> triggerFrequency,
            Map<String, Long> moodFrequency,
            List<SmokingCalculationService.DailySummary> dailySeries
    ) {}

    private final CurrentUserService currentUserService;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository smokingLogRepository;
    private final SmokingCalculationService calculationService;
    private final CravingLogRepository cravingRepository;
    private final MoodEntryRepository moodRepository;
    private final ActivityLogRepository activityRepository;
    private final AchievementRepository achievementRepository;

    public AnalyticsController(
            CurrentUserService currentUserService,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository smokingLogRepository,
            SmokingCalculationService calculationService,
            CravingLogRepository cravingRepository,
            MoodEntryRepository moodRepository,
            ActivityLogRepository activityRepository,
            AchievementRepository achievementRepository) {
        this.currentUserService = currentUserService;
        this.baselineRepository = baselineRepository;
        this.smokingLogRepository = smokingLogRepository;
        this.calculationService = calculationService;
        this.cravingRepository = cravingRepository;
        this.moodRepository = moodRepository;
        this.activityRepository = activityRepository;
        this.achievementRepository = achievementRepository;
    }

    @GetMapping("/analytics")
    public AnalyticsBundle getAnalytics(
            Authentication authentication,
            @RequestParam(defaultValue = "30") int days) {
        AppUser user = currentUserService.requireUser(authentication);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(Math.max(1, days - 1));

        SmokingBaseline baseline = baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline b = new SmokingBaseline();
                    b.setUser(user);
                    return b;
                });

        List<SmokingLog> allLogs = smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        SmokingCalculationService.OverallStats overall = calculationService.computeOverallStats(user, baseline, allLogs, end);

        List<SmokingLog> periodLogs = allLogs.stream()
                .filter(l -> !l.getLogDate().isBefore(start) && !l.getLogDate().isAfter(end))
                .toList();
        List<SmokingCalculationService.DailySummary> series = calculationService.summarizeByDate(periodLogs, baseline);

        int periodSmoked = series.stream().mapToInt(SmokingCalculationService.DailySummary::cigarettesSmoked).sum();
        int periodAvoided = series.stream().mapToInt(SmokingCalculationService.DailySummary::cigarettesAvoided).sum();
        double periodSaved = Math.round(series.stream().mapToDouble(SmokingCalculationService.DailySummary::estimatedMoneySaved).sum() * 100.0) / 100.0;
        int periodFreeDays = (int) series.stream().filter(d -> d.status() == DaySmokingStatus.SMOKE_FREE).count();

        Map<String, Long> triggerFreq = new LinkedHashMap<>();
        for (SmokingLog l : periodLogs) {
            if (l.isSmoked() && l.getTriggerReason() != null && !l.getTriggerReason().isBlank()) {
                triggerFreq.merge(l.getTriggerReason().trim(), 1L, Long::sum);
            }
        }
        List<CravingLog> cravings = cravingRepository.findByUserOrderByOccurredAtDesc(user);
        for (CravingLog c : cravings) {
            if (c.getTriggerType() != null && !c.getTriggerType().isBlank()) {
                triggerFreq.merge(c.getTriggerType().trim(), 1L, Long::sum);
            }
        }

        Map<String, Long> moodFreq = new LinkedHashMap<>();
        for (MoodEntry m : moodRepository.findByUserOrderByRecordedAtDesc(user)) {
            moodFreq.merge(m.getMood(), 1L, Long::sum);
        }

        List<ActivityLog> activities = activityRepository.findByUserOrderByActivityDateDescCreatedAtDesc(user);
        int exerciseMins = activities.stream().mapToInt(ActivityLog::getDurationMinutes).sum();
        List<Achievement> badges = achievementRepository.findByUserOrderByUnlockedAtDesc(user);

        return new AnalyticsBundle(
                start,
                end,
                baseline.getCurrencySymbol(),
                periodSmoked,
                periodAvoided,
                periodSaved,
                periodFreeDays,
                overall.currentSmokeFreeStreak(),
                overall.longestSmokeFreeStreak(),
                cravings.size(),
                cravings.stream().filter(CravingLog::isCravingPassed).count(),
                activities.size(),
                exerciseMins,
                badges.size(),
                triggerFreq,
                moodFreq,
                series
        );
    }

    @GetMapping(value = "/export/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportPdf(
            Authentication authentication,
            @RequestParam(defaultValue = "30") int days) {
        AppUser user = currentUserService.requireUser(authentication);
        AnalyticsBundle data = getAnalytics(authentication, days);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document();
        PdfWriter.getInstance(doc, out);
        doc.open();

        doc.add(new Paragraph("Quitter — Personal Progress Report", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));
        doc.add(new Paragraph("Companion profile: " + user.getName() + " (" + user.getEmail() + ")"));
        doc.add(new Paragraph("Period: " + data.startDate() + " to " + data.endDate()));
        doc.add(new Paragraph(" "));

        doc.add(new Paragraph("Summary Metrics", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
        doc.add(new Paragraph("• Smoke-free days in period: " + data.smokeFreeDays()));
        doc.add(new Paragraph("• Current smoke-free streak: " + data.currentStreak() + " day(s)"));
        doc.add(new Paragraph("• Longest preserved streak: " + data.longestStreak() + " day(s)"));
        doc.add(new Paragraph("• Cigarettes smoked in period: " + data.totalCigarettesSmoked()));
        doc.add(new Paragraph("• Cigarettes avoided vs. baseline: " + data.totalCigarettesAvoided()));
        doc.add(new Paragraph("• Estimated money saved: " + data.currencySymbol() + String.format("%.2f", data.totalEstimatedMoneySaved())));
        doc.add(new Paragraph("• Cravings resisted: " + data.cravingsResisted() + " of " + data.cravingsLogged()));
        doc.add(new Paragraph("• Movement & mindfulness: " + data.exerciseSessions() + " session(s), " + data.exerciseMinutes() + " min total"));
        doc.add(new Paragraph("• Unlocked milestones: " + data.unlockedAchievements()));
        doc.add(new Paragraph(" "));

        if (!data.triggerFrequency().isEmpty()) {
            doc.add(new Paragraph("Observed Trigger Frequencies", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
            data.triggerFrequency().forEach((k, v) -> doc.add(new Paragraph("• " + k + ": " + v)));
            doc.add(new Paragraph(" "));
        }

        doc.add(new Paragraph("Support Reminder: National Tobacco Quitline (India) 1800-11-2356 | NIMHANS Bengaluru Tue–Sun 8 AM–8 PM."));
        doc.close();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=quitter-progress-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(out.toByteArray());
    }
}
