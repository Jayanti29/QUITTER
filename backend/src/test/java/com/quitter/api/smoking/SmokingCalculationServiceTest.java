package com.quitter.api.smoking;

import com.quitter.api.user.AppUser;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SmokingCalculationServiceTest {

    private final SmokingCalculationService service = new SmokingCalculationService();

    @Test
    void calculatesExactReductionPercentageAndMoneySaved() {
        assertEquals(3, service.cigarettesReduced(5, 2));
        assertEquals(60.0, service.reductionPercentage(5, 2));
        assertEquals(60.0, service.moneySaved(5, 2, 20.0));
    }

    @Test
    void doesNotCountNegativeSavingsWhenExceedingBaseline() {
        assertEquals(0, service.cigarettesReduced(5, 8));
        assertEquals(0.0, service.moneySaved(5, 8, 20.0));
        assertEquals(-60.0, service.reductionPercentage(5, 8));
    }

    @Test
    void classifiesMissingDaysAsNoDataInsteadOfZero() {
        assertEquals(DaySmokingStatus.NO_DATA, service.classifyDay(false, 5, 0));
        assertEquals(DaySmokingStatus.SMOKE_FREE, service.classifyDay(true, 5, 0));
        assertEquals(DaySmokingStatus.REDUCED, service.classifyDay(true, 5, 3));
        assertEquals(DaySmokingStatus.INCREASED, service.classifyDay(true, 5, 5));
    }

    @Test
    void preservesHistoricalSnapshotsAndLongestStreakAcrossRelapse() {
        AppUser user = new AppUser();
        user.setName("Jayanti");
        user.setLongestStreakDays(0);

        SmokingBaseline currentBaseline = new SmokingBaseline();
        currentBaseline.setDailyCigarettes(10);
        currentBaseline.setPricePerCigarette(30.0);

        LocalDate today = LocalDate.of(2026, 12, 2);

        // Day -4, -3, -2: 3 consecutive smoke-free days with older baseline 5 @ Rs.20
        SmokingLog d4 = log(today.minusDays(4), false, 0, 5, 20.0);
        SmokingLog d3 = log(today.minusDays(3), false, 0, 5, 20.0);
        SmokingLog d2 = log(today.minusDays(2), false, 0, 5, 20.0);

        // Day -1: Relapse of 2 cigarettes (two separate logs of 1 cig each)
        SmokingLog d1a = log(today.minusDays(1), true, 1, 5, 20.0);
        SmokingLog d1b = log(today.minusDays(1), true, 1, 5, 20.0);

        // Today: Smoke-free check-in
        SmokingLog d0 = log(today, false, 0, 10, 30.0);

        SmokingCalculationService.OverallStats stats = service.computeOverallStats(
                user, currentBaseline, List.of(d0, d1a, d1b, d2, d3, d4), today);

        // Current streak is 1 (today), but longest streak (3) is preserved!
        assertEquals(1, stats.currentSmokeFreeStreak());
        assertEquals(3, stats.longestSmokeFreeStreak());
        assertEquals(4, stats.totalSmokeFreeDays());
        // Avoided: 5 + 5 + 5 + (5-2) + 10 = 28
        assertEquals(28, stats.totalCigarettesAvoided());
        // Saved: 100 + 100 + 100 + 60 + 300 = 660
        assertEquals(660.0, stats.totalEstimatedMoneySaved());
        assertEquals(DaySmokingStatus.SMOKE_FREE, stats.todayStatus());
    }

    private SmokingLog log(LocalDate date, boolean smoked, int count, int baselineSnap, double priceSnap) {
        SmokingLog l = new SmokingLog();
        l.setLogDate(date);
        l.setEventTime(LocalTime.of(13, 10));
        l.setSmoked(smoked);
        l.setCigaretteCount(count);
        l.setBaselineCigarettesSnapshot(baselineSnap);
        l.setPricePerCigaretteSnapshot(priceSnap);
        return l;
    }
}
