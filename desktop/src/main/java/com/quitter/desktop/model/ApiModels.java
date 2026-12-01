package com.quitter.desktop.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ApiModels {
    private ApiModels() {}

    public record RegisterRequest(
            String name,
            String email,
            String password,
            Integer age,
            String occupation,
            String dailyRoutine,
            Integer baselineDailyCigarettes,
            Double pricePerCigarette,
            String currencySymbol,
            LocalDate desiredQuitDate,
            LocalTime wakeUpTime,
            LocalTime sleepTime
    ) {}

    public record LoginRequest(String email, String password) {}

    public record UserSummary(
            Long id,
            String name,
            String email,
            Integer age,
            String occupation,
            String dailyRoutine,
            String preferredLanguage,
            LocalTime wakeUpTime,
            LocalTime sleepTime,
            String personalityTraits,
            String interests,
            String goals,
            String triggers,
            String aiProfileSummary,
            String latestMood,
            boolean onboardingCompleted,
            boolean aiConsentGranted,
            boolean darkModeEnabled,
            int longestStreakDays
    ) {}

    public record AuthResponse(String token, UserSummary user) {}

    public record OnboardingRequest(
            String name,
            Integer age,
            String occupation,
            String dailyRoutine,
            String preferredLanguage,
            LocalTime wakeUpTime,
            LocalTime sleepTime,
            int dailyCigarettes,
            int cigarettesPerPack,
            double pricePerCigarette,
            String currencySymbol,
            Integer yearsSmoking,
            String preferredSmokingTimes,
            Integer previousQuitAttempts,
            String mainReasons,
            String quittingApproach,
            LocalDate desiredQuitDate,
            String triggers,
            String personalityTraits,
            String interests,
            String goals,
            boolean aiConsentGranted,
            boolean darkModeEnabled
    ) {}

    public record ProfileUpdateRequest(
            String name,
            Integer age,
            String occupation,
            String dailyRoutine,
            String preferredLanguage,
            LocalTime wakeUpTime,
            LocalTime sleepTime,
            String triggers,
            String personalityTraits,
            String interests,
            String goals,
            boolean aiConsentGranted,
            boolean darkModeEnabled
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

    public record ProfileResponse(UserSummary user, BaselineResponse baseline) {}

    public record LogSmokingRequest(
            LocalDate logDate,
            LocalTime eventTime,
            String timezone,
            Boolean smoked,
            int cigaretteCount,
            String triggerReason,
            String mood,
            String notes
    ) {}

    public record UpdateBaselineRequest(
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

    public record DailySummary(
            LocalDate date,
            int cigarettesSmoked,
            int cigarettesAvoided,
            double estimatedMoneySaved,
            double reductionPercentage,
            String status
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
            String todayStatus,
            int currentSmokeFreeStreak,
            int longestSmokeFreeStreak,
            int totalSmokeFreeDays,
            int totalCigarettesAvoided,
            double totalEstimatedMoneySaved,
            int weeklyCigarettes,
            int monthlyCigarettes,
            String savingsEstimateLabel,
            List<DailySummary> recentDays
    ) {}

    public record LogMutationResponse(
            SmokingLogResponse log,
            String supportiveMessage,
            DashboardResponse dashboard
    ) {}

    public record MoodCheckInRequest(String mood) {}
    public record LumiReply(String mood, String message) {}

    public record QuitlineResource(String title, String phoneOrTiming, String description, String officialUrl) {}
    public record SupportBundle(String headline, String guidanceNote, List<QuitlineResource> resources) {}
}
