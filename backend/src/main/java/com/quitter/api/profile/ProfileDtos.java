package com.quitter.api.profile;

import com.quitter.api.auth.AuthDtos;
import com.quitter.api.smoking.SmokingDtos;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.time.LocalTime;

public final class ProfileDtos {
    private ProfileDtos() {}

    public record OnboardingRequest(
            @NotBlank String name,
            Integer age,
            String occupation,
            String dailyRoutine,
            String preferredLanguage,
            LocalTime wakeUpTime,
            LocalTime sleepTime,
            @Min(1) int dailyCigarettes,
            @Min(1) int cigarettesPerPack,
            @Positive double pricePerCigarette,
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
            @NotBlank String name,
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

    public record ProfileResponse(
            AuthDtos.UserSummary user,
            SmokingDtos.BaselineResponse baseline
    ) {}
}
