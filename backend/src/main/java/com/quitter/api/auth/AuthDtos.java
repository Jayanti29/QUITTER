package com.quitter.api.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 100) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 120) String password,
            Integer age,
            String occupation,
            String dailyRoutine,
            @Min(1) Integer baselineDailyCigarettes,
            @Positive Double pricePerCigarette,
            String currencySymbol,
            LocalDate desiredQuitDate,
            LocalTime wakeUpTime,
            LocalTime sleepTime
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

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

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}
}
