package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

/**
 * Pure, testable smoking cessation calculations.
 * Follows Quitter principles:
 * - Missing days are NO_DATA (never treated as zero cigarettes).
 * - Money saved is counted only when cigarettes are genuinely avoided vs. baseline.
 * - Each day's consumption is aggregated once per day (no double-counting smoke-free days).
 * - Relapses never punish the user or erase their longest historical streak.
 */
@Service
public class SmokingCalculationService {

    public record DailySummary(
            LocalDate date,
            int cigarettesSmoked,
            int cigarettesAvoided,
            double estimatedMoneySaved,
            double reductionPercentage,
            DaySmokingStatus status
    ) {}

    public record OverallStats(
            int smokedToday,
            int avoidedToday,
            double savedToday,
            double todayReductionPercent,
            DaySmokingStatus todayStatus,
            int currentSmokeFreeStreak,
            int longestSmokeFreeStreak,
            int totalSmokeFreeDays,
            int totalCigarettesAvoided,
            double totalEstimatedMoneySaved,
            int weeklyCigarettes,
            int monthlyCigarettes
    ) {}

    public int cigarettesReduced(int baselineDaily, int actualDaily) {
        return Math.max(0, baselineDaily - Math.max(0, actualDaily));
    }

    public double reductionPercentage(int baselineDaily, int actualDaily) {
        if (baselineDaily <= 0) {
            return 0.0;
        }
        double pct = ((double) (baselineDaily - Math.max(0, actualDaily)) / baselineDaily) * 100.0;
        return Math.round(pct * 10.0) / 10.0;
    }

    public double moneySaved(int baselineDaily, int actualDaily, double pricePerCigarette) {
        if (pricePerCigarette <= 0) {
            return 0.0;
        }
        int avoided = cigarettesReduced(baselineDaily, actualDaily);
        return Math.round(avoided * pricePerCigarette * 100.0) / 100.0;
    }

    public DaySmokingStatus classifyDay(boolean hasRecordedData, int baselineDaily, int totalCigarettesThatDay) {
        if (!hasRecordedData) {
            return DaySmokingStatus.NO_DATA;
        }
        if (totalCigarettesThatDay <= 0) {
            return DaySmokingStatus.SMOKE_FREE;
        }
        if (totalCigarettesThatDay < baselineDaily) {
            return DaySmokingStatus.REDUCED;
        }
        return DaySmokingStatus.INCREASED;
    }

    /**
     * Aggregates raw SmokingLog entries by date so multiple entries or check-ins on the same day
     * are summed accurately without double-counting smoke-free days.
     */
    public List<DailySummary> summarizeByDate(List<SmokingLog> logs, SmokingBaseline fallbackBaseline) {
        Map<LocalDate, List<SmokingLog>> byDate = new TreeMap<>(Comparator.reverseOrder());
        for (SmokingLog log : logs) {
            byDate.computeIfAbsent(log.getLogDate(), k -> new ArrayList<>()).add(log);
        }

        List<DailySummary> summaries = new ArrayList<>();
        for (Map.Entry<LocalDate, List<SmokingLog>> entry : byDate.entrySet()) {
            List<SmokingLog> dayLogs = entry.getValue();
            int smokedCount = 0;
            for (SmokingLog log : dayLogs) {
                if (log.isSmoked()) {
                    smokedCount += Math.max(0, log.getCigaretteCount());
                }
            }
            // Use the historical snapshot stored on that day's logs (or fallback baseline)
            SmokingLog reference = dayLogs.getFirst();
            int baselineDaily = reference.getBaselineCigarettesSnapshot() > 0
                    ? reference.getBaselineCigarettesSnapshot()
                    : fallbackBaseline.getDailyCigarettes();
            double pricePerCig = reference.getPricePerCigaretteSnapshot() > 0
                    ? reference.getPricePerCigaretteSnapshot()
                    : fallbackBaseline.getPricePerCigarette();

            DaySmokingStatus status = classifyDay(true, baselineDaily, smokedCount);
            int avoided = cigarettesReduced(baselineDaily, smokedCount);
            double saved = moneySaved(baselineDaily, smokedCount, pricePerCig);
            double reductionPct = reductionPercentage(baselineDaily, smokedCount);

            summaries.add(new DailySummary(
                    entry.getKey(),
                    smokedCount,
                    avoided,
                    saved,
                    reductionPct,
                    status
            ));
        }
        return summaries;
    }

    public OverallStats computeOverallStats(
            AppUser user,
            SmokingBaseline baseline,
            List<SmokingLog> logs,
            LocalDate today) {

        List<DailySummary> dailySummaries = summarizeByDate(logs, baseline);
        Map<LocalDate, DailySummary> byDate = new HashMap<>();
        for (DailySummary ds : dailySummaries) {
            byDate.put(ds.date(), ds);
        }

        DailySummary todaySummary = byDate.get(today);
        int smokedToday = todaySummary != null ? todaySummary.cigarettesSmoked() : 0;
        int avoidedToday = todaySummary != null ? todaySummary.cigarettesAvoided() : 0;
        double savedToday = todaySummary != null ? todaySummary.estimatedMoneySaved() : 0.0;
        double todayReduction = todaySummary != null ? todaySummary.reductionPercentage() : 0.0;
        DaySmokingStatus todayStatus = todaySummary != null ? todaySummary.status() : DaySmokingStatus.NO_DATA;

        int totalSmokeFreeDays = 0;
        int totalAvoided = 0;
        double totalSaved = 0.0;
        int weeklyCigs = 0;
        int monthlyCigs = 0;

        LocalDate weekAgo = today.minusDays(6);
        LocalDate monthAgo = today.minusDays(29);

        for (DailySummary ds : dailySummaries) {
            if (ds.status() == DaySmokingStatus.SMOKE_FREE) {
                totalSmokeFreeDays++;
            }
            totalAvoided += ds.cigarettesAvoided();
            totalSaved += ds.estimatedMoneySaved();
            if (!ds.date().isBefore(weekAgo) && !ds.date().isAfter(today)) {
                weeklyCigs += ds.cigarettesSmoked();
            }
            if (!ds.date().isBefore(monthAgo) && !ds.date().isAfter(today)) {
                monthlyCigs += ds.cigarettesSmoked();
            }
        }

        // Compute current smoke-free streak strictly from consecutive recorded SMOKE_FREE days
        // Missing days break the continuous recorded streak rather than pretending they were 0.
        int currentStreak = 0;
        LocalDate cursor = byDate.containsKey(today) ? today : today.minusDays(1);
        while (byDate.containsKey(cursor) && byDate.get(cursor).status() == DaySmokingStatus.SMOKE_FREE) {
            currentStreak++;
            cursor = cursor.minusDays(1);
        }

        // Compute longest historical streak across all recorded dates (never erased on relapse)
        int computedLongest = computeLongestRecordedStreak(byDate);
        int longestStreak = Math.max(user.getLongestStreakDays(), Math.max(currentStreak, computedLongest));

        return new OverallStats(
                smokedToday,
                avoidedToday,
                Math.round(savedToday * 100.0) / 100.0,
                todayReduction,
                todayStatus,
                currentStreak,
                longestStreak,
                totalSmokeFreeDays,
                totalAvoided,
                Math.round(totalSaved * 100.0) / 100.0,
                weeklyCigs,
                monthlyCigs
        );
    }

    private int computeLongestRecordedStreak(Map<LocalDate, DailySummary> byDate) {
        if (byDate.isEmpty()) {
            return 0;
        }
        List<LocalDate> sortedDates = new ArrayList<>(byDate.keySet());
        Collections.sort(sortedDates);

        int maxRun = 0;
        int currentRun = 0;
        LocalDate prevSmokeFreeDate = null;

        for (LocalDate d : sortedDates) {
            if (byDate.get(d).status() == DaySmokingStatus.SMOKE_FREE) {
                if (prevSmokeFreeDate != null && prevSmokeFreeDate.plusDays(1).equals(d)) {
                    currentRun++;
                } else {
                    currentRun = 1;
                }
                prevSmokeFreeDate = d;
                maxRun = Math.max(maxRun, currentRun);
            } else {
                currentRun = 0;
                prevSmokeFreeDate = null;
            }
        }
        return maxRun;
    }
}
