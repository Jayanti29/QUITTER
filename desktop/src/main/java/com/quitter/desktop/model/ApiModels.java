package com.quitter.desktop.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ApiModels {
    private ApiModels() {}

    public record RegisterRequest(
            String name, String email, String password, Integer age, String occupation,
            String dailyRoutine, Integer baselineDailyCigarettes, Double pricePerCigarette,
            String currencySymbol, LocalDate desiredQuitDate, LocalTime wakeUpTime, LocalTime sleepTime
    ) {}

    public record LoginRequest(String email, String password) {}

    public record UserSummary(
            Long id, String name, String email, Integer age, String occupation, String dailyRoutine,
            String preferredLanguage, LocalTime wakeUpTime, LocalTime sleepTime,
            String personalityTraits, String interests, String goals, String triggers,
            String aiProfileSummary, String latestMood, boolean onboardingCompleted,
            boolean aiConsentGranted, boolean darkModeEnabled, int longestStreakDays
    ) {}

    public record AuthResponse(String token, UserSummary user) {}

    public record OnboardingRequest(
            String name, Integer age, String occupation, String dailyRoutine, String preferredLanguage,
            LocalTime wakeUpTime, LocalTime sleepTime, int dailyCigarettes, int cigarettesPerPack,
            double pricePerCigarette, String currencySymbol, Integer yearsSmoking, String preferredSmokingTimes,
            Integer previousQuitAttempts, String mainReasons, String quittingApproach, LocalDate desiredQuitDate,
            String triggers, String personalityTraits, String interests, String goals,
            boolean aiConsentGranted, boolean darkModeEnabled
    ) {}

    public record ProfileUpdateRequest(
            String name, Integer age, String occupation, String dailyRoutine, String preferredLanguage,
            LocalTime wakeUpTime, LocalTime sleepTime, String triggers, String personalityTraits,
            String interests, String goals, boolean aiConsentGranted, boolean darkModeEnabled
    ) {}

    public record BaselineResponse(
            Long id, int dailyCigarettes, int cigarettesPerPack, double pricePerCigarette,
            String currencySymbol, Integer yearsSmoking, String preferredSmokingTimes,
            Integer previousQuitAttempts, String mainReasons, String quittingApproach, LocalDate desiredQuitDate
    ) {}

    public record ProfileResponse(UserSummary user, BaselineResponse baseline) {}

    public record LogSmokingRequest(
            LocalDate logDate, LocalTime eventTime, String timezone, Boolean smoked,
            int cigaretteCount, String triggerReason, String mood, String notes
    ) {}

    public record UpdateBaselineRequest(
            int dailyCigarettes, int cigarettesPerPack, double pricePerCigarette, String currencySymbol,
            Integer yearsSmoking, String preferredSmokingTimes, Integer previousQuitAttempts,
            String mainReasons, String quittingApproach, LocalDate desiredQuitDate
    ) {}

    public record SmokingLogResponse(
            Long id, LocalDate logDate, LocalTime eventTime, String timezone, boolean smoked,
            int cigaretteCount, String triggerReason, String mood, String notes,
            int baselineCigarettesSnapshot, double pricePerCigaretteSnapshot
    ) {}

    public record DailySummary(
            LocalDate date, int cigarettesSmoked, int cigarettesAvoided,
            double estimatedMoneySaved, double reductionPercentage, String status
    ) {}

    public record DashboardResponse(
            String userName, LocalDate currentDate, String greeting, String dailyMotivationalMessage,
            String latestMood, String currencySymbol, int baselineDailyCigarettes, double pricePerCigarette,
            int smokedToday, int avoidedToday, double savedToday, double todayReductionPercent,
            String todayStatus, int currentSmokeFreeStreak, int longestSmokeFreeStreak,
            int totalSmokeFreeDays, int totalCigarettesAvoided, double totalEstimatedMoneySaved,
            long totalCravingsResisted,
            int movementMinutesToday,
            int waterGlassesToday,
            int weeklyCigarettes, int monthlyCigarettes, String savingsEstimateLabel,
            List<DailySummary> recentDays
    ) {}

    public record LogMutationResponse(SmokingLogResponse log, String supportiveMessage, DashboardResponse dashboard) {}

    public record MoodCheckInRequest(String mood) {}
    public record LumiReply(String mood, String message) {}

    public record QuitlineResource(String title, String phoneOrTiming, String description, String officialUrl) {}
    public record SupportBundle(String headline, String guidanceNote, List<QuitlineResource> resources) {}

    // Phase 2 models
    public record TimetableEventRequest(
            String title, String category, DayOfWeek dayOfWeek, LocalDate specificDate,
            LocalTime startTime, LocalTime endTime, boolean recurring, boolean completed,
            boolean missed, int reminderMinutesBefore, String notes
    ) {}

    public record RescheduleRequest(LocalTime newStartTime, LocalTime newEndTime, LocalDate newDate, DayOfWeek newDayOfWeek) {}

    public record TimetableEventResponse(
            Long id, String title, String category, DayOfWeek dayOfWeek, LocalDate specificDate,
            LocalTime startTime, LocalTime endTime, boolean recurring, boolean completed,
            boolean missed, int reminderMinutesBefore, String notes, String googleEventId
    ) {}

    public record HabitRequest(String title, String category) {}
    public record HabitResponse(Long id, String title, String category, int currentStreak, LocalDate lastCompletedDate, int totalCompletions, boolean completedToday) {}

    public record JournalRequest(
            LocalDate entryDate, String mood, int anxietyLevel, boolean experiencedCraving, boolean smoked,
            String anxiousAbout, String beforeCraving, String whatHelpedResist, String gratefulFor,
            String improveTomorrow, String freeText, boolean excludeFromAi
    ) {}

    public record JournalResponse(
            Long id, LocalDate entryDate, String mood, int anxietyLevel, boolean experiencedCraving, boolean smoked,
            String anxiousAbout, String beforeCraving, String whatHelpedResist, String gratefulFor,
            String improveTomorrow, String freeText, boolean excludeFromAi, Instant createdAt
    ) {}

    public record GoalRequest(String title, double targetAmount, String rewardDescription) {}
    public record GoalResponse(Long id, String title, double targetAmount, String rewardDescription, boolean unlocked, boolean redeemed, double progressPercent) {}

    public record SavingsSummaryResponse(
            String currencySymbol, double dailySavings, double weeklySavings, double monthlySavings,
            double totalEstimatedSavings, double redeemedAmount, double availableRewardBalance,
            int totalCigarettesAvoided, double projectedAnnualSpendAtBaseline, List<GoalResponse> goals
    ) {}

    public record ExpenseCalculationResponse(
            int dailyCigarettes, double pricePerCigarette, double dailyCost,
            double weeklyCost, double monthlyCost, double yearlyCost
    ) {}

    // Phase 3 models
    public record StartCravingRequest(
            int initialIntensity, String triggerType, String contextNotes,
            int timerDurationSeconds, String groundingUsed, int roundNumber
    ) {}

    public record CompleteCravingRequest(
            int postTimerIntensity, boolean cravingPassed, String replacementActivity, String contextNotes
    ) {}

    public record CravingResponse(
            Long id, int initialIntensity, Integer postTimerIntensity, String triggerType,
            String contextNotes, int timerDurationSeconds, String groundingUsed,
            String replacementActivity, boolean cravingPassed, int roundNumber,
            Instant occurredAt, String recommendedNextStep
    ) {}

    public record ChatRequest(String message) {}
    public record ChatMessageDto(Long id, String role, String content, Instant createdAt) {}

    public record TriggerInsightDto(String triggerName, long occurrences, String detectedPattern, String evidenceExplanation, String suggestedResponse) {}
    public record TimetableInterventionDto(String timeSlot, String riskyActivity, String suggestedRoutine) {}
    public record SocialRefusalScript(String scenario, String script) {}
    public record TriggerAnalysisBundle(String disclaimer, List<TriggerInsightDto> insights, List<TimetableInterventionDto> timetableInterventions, List<SocialRefusalScript> socialScripts) {}

    public record WeeklyAiReportResponse(
            LocalDate weekStart, LocalDate weekEnd, int weeklyCigarettes, int totalSmokeFreeDays,
            double estimatedMoneySaved, long cravingsResisted, List<String> commonEmotionalThemes,
            List<TriggerInsightDto> topTriggers, String narrativeSummary, String nextWeekGentlePlan, String disclaimer
    ) {}

    public record ActivityRecommendation(
            String category, String title, String description, int timeMinutes,
            String approximateCost, String difficulty, String whyRecommended, String externalResourceUrl
    ) {}

    public record DailyDiscoverBundle(
            ActivityRecommendation newHobby, ActivityRecommendation bookRecommendation,
            ActivityRecommendation physicalActivity, ActivityRecommendation creativeChallenge,
            ActivityRecommendation learningChallenge, ActivityRecommendation socialOrOutdoor
    ) {}

    // Phase 4 models
    public record WorkoutPlan(String category, String level, String title, String durationRange, String guide) {}
    public record LogActivityRequest(
            LocalDate activityDate, String category, String fitnessLevel, String title,
            int durationMinutes, int steps, int energyLevel, int perceivedStamina
    ) {}
    public record ActivityResponse(
            Long id, LocalDate activityDate, String category, String fitnessLevel,
            String title, int durationMinutes, int steps, int energyLevel, int perceivedStamina
    ) {}
    public record WellnessSummary(
            int minutesToday, int totalSessions, int totalMinutes, double averageStamina,
            String gradualProgressionTip, String medicalDisclaimer,
            List<WorkoutPlan> catalog, List<ActivityResponse> recentLogs
    ) {}

    public record HydrationRequest(int glasses, String drinkName) {}
    public record NutritionItem(String category, String title, String benefit, String details) {}
    public record NutritionOverview(
            int glassesToday, int millilitersToday, int dailyTargetGlasses,
            String medicalClarification, List<NutritionItem> healthyDrinks,
            List<NutritionItem> balancedMeals, List<String> simpleGroceryList
    ) {}

    public record BookItem(
            String key, String title, String author, String category, String description,
            String officialUrl, int progressPercent, String personalNotes
    ) {}
    public record UpdateBookProgressRequest(int progressPercent, String personalNotes) {}

    public record BadgeStatus(String badgeCode, String title, String description, boolean unlocked, Instant unlockedAt) {}
    public record AchievementBundle(int unlockedCount, int totalCount, String supportiveNote, List<BadgeStatus> badges) {}

    // Phase 5 models
    public record AnalyticsBundle(
            LocalDate startDate, LocalDate endDate, String currencySymbol,
            int totalCigarettesSmoked, int totalCigarettesAvoided, double totalEstimatedMoneySaved,
            int smokeFreeDays, int currentStreak, int longestStreak,
            long cravingsLogged, long cravingsResisted, int exerciseSessions, int exerciseMinutes,
            int unlockedAchievements, java.util.Map<String, Long> triggerFrequency,
            java.util.Map<String, Long> moodFrequency, List<DailySummary> dailySeries
    ) {}

    public record NotificationPrefDto(
            boolean journalingEnabled, boolean waterEnabled, boolean exerciseEnabled,
            boolean meditationEnabled, boolean timetableEnabled, boolean sleepEnabled,
            boolean cravingRiskEnabled, boolean dailyCheckInEnabled,
            int waterFrequencyMinutes, LocalTime quietHoursStart, LocalTime quietHoursEnd
    ) {}

    public record ReminderDto(Long id, String reminderType, String message, LocalTime scheduledTime, boolean readFlag, Instant createdAt) {}

    public record CalendarStatusResponse(boolean oauthConfigured, boolean connected, String connectedEmail, Instant lastSyncedAt, String authUrl) {}
    public record SyncResultResponse(int exportedCount, int importedCount, String message) {}

    public record PrivacySettingsRequest(boolean localOnlyMode, String newPin, boolean clearPin) {}
    public record PrivacySettingsResponse(boolean localOnlyMode, boolean pinEnabled) {}
}
