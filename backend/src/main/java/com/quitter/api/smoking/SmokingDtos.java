package com.quitter.api.smoking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class SmokingDtos {
    private SmokingDtos() {}

    public record LogSmokingRequest(
            @NotNull LocalDate logDate,
            LocalTime eventTime,
            String timezone,
            @NotNull Boolean smoked,
            @Min(0) @Max(200) int cigaretteCount,
            String triggerReason,
            String mood,
            String notes
    ) {}

    public record UpdateBaselineRequest(
            @Min(1) @Max(200) int dailyCigarettes,
            @Min(1) @Max(100) int cigarettesPerPack,
            @Positive double pricePerCigarette,
            String currencySymbol,
            Integer yearsSmoking,
            String preferredSmokingTimes,
            Integer previousQuitAttempts,
            String mainReasons,
            String quittingApproach,
            LocalDate desiredQuitDate
    ) {}

    public record SmokingLogResponse(
            Long id,
            LocalDate logDate,
            LocalTime eventTime,
            String timezone,
            boolean smoked,
            int cigaretteCount,
            String triggerReason,
            String mood,
            String notes,
            int baselineCigarettesSnapshot,
            double pricePerCigaretteSnapshot
    ) {}

    public record BaselineResponse(
            Long id,
            int dailyCigarettes,
            int cigarettesPerPack,
            double pricePerCigarette,
            String currencySymbol,
            Integer yearsSmoking,
            String preferredSmokingTimes,
            Integer previousQuitAttempts,
            String mainReasons,
            String quittingApproach,
            LocalDate desiredQuitDate
    ) {}

    public record DashboardResponse(
            String userName,
            LocalDate currentDate,
            String greeting,
            String dailyMotivationalMessage,
            String latestMood,
            String currencySymbol,
            int baselineDailyCigarettes,
            double pricePerCigarette,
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
            long totalCravingsResisted,
            int movementMinutesToday,
            int waterGlassesToday,
            int weeklyCigarettes,
            int monthlyCigarettes,
            String savingsEstimateLabel,
            List<SmokingCalculationService.DailySummary> recentDays
    ) {}

    public record LogMutationResponse(
            SmokingLogResponse log,
            String supportiveMessage,
            DashboardResponse dashboard
    ) {}
}
