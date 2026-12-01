package com.quitter.api.profile;

import com.quitter.api.ai.LumiAiService;
import com.quitter.api.auth.AuthController;
import com.quitter.api.smoking.SmokingBaseline;
import com.quitter.api.smoking.SmokingBaselineRepository;
import com.quitter.api.smoking.SmokingController;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final SmokingBaselineRepository baselineRepository;
    private final LumiAiService lumiAiService;

    public ProfileController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            SmokingBaselineRepository baselineRepository,
            LumiAiService lumiAiService) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.baselineRepository = baselineRepository;
        this.lumiAiService = lumiAiService;
    }

    @GetMapping
    public ProfileDtos.ProfileResponse getProfile(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        SmokingBaseline baseline = getOrCreateDefaultBaseline(user);
        return new ProfileDtos.ProfileResponse(
                AuthController.toSummary(user),
                SmokingController.toBaselineResponse(baseline));
    }

    @PutMapping("/onboarding")
    @Transactional
    public ProfileDtos.ProfileResponse completeOnboarding(
            Authentication authentication,
            @Valid @RequestBody ProfileDtos.OnboardingRequest req) {

        AppUser user = currentUserService.requireUser(authentication);
        user.setName(req.name().trim());
        user.setAge(req.age());
        user.setOccupation(req.occupation());
        user.setDailyRoutine(req.dailyRoutine());
        if (req.preferredLanguage() != null && !req.preferredLanguage().isBlank()) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        if (req.wakeUpTime() != null) user.setWakeUpTime(req.wakeUpTime());
        if (req.sleepTime() != null) user.setSleepTime(req.sleepTime());
        user.setTriggers(req.triggers());
        user.setPersonalityTraits(req.personalityTraits());
        user.setInterests(req.interests());
        user.setGoals(req.goals());
        user.setAiConsentGranted(req.aiConsentGranted());
        user.setDarkModeEnabled(req.darkModeEnabled());
        user.setOnboardingCompleted(true);

        // Archive previous active baseline so history remains preserved
        baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .ifPresent(prev -> {
                    prev.setActive(false);
                    baselineRepository.save(prev);
                });

        SmokingBaseline baseline = new SmokingBaseline();
        baseline.setUser(user);
        baseline.setDailyCigarettes(req.dailyCigarettes());
        baseline.setCigarettesPerPack(req.cigarettesPerPack() > 0 ? req.cigarettesPerPack() : 20);
        baseline.setPricePerCigarette(req.pricePerCigarette());
        baseline.setCurrencySymbol(req.currencySymbol() != null && !req.currencySymbol().isBlank() ? req.currencySymbol() : "₹");
        baseline.setYearsSmoking(req.yearsSmoking());
        baseline.setPreferredSmokingTimes(req.preferredSmokingTimes());
        baseline.setPreviousQuitAttempts(req.previousQuitAttempts());
        baseline.setMainReasons(req.mainReasons());
        baseline.setQuittingApproach(req.quittingApproach() != null ? req.quittingApproach() : "Gradual & Mindful");
        baseline.setDesiredQuitDate(req.desiredQuitDate());
        baseline.setActive(true);
        baseline = baselineRepository.save(baseline);

        user.setAiProfileSummary(lumiAiService.generateOnboardingProfile(user, baseline.getDailyCigarettes()));
        user = userRepository.save(user);

        return new ProfileDtos.ProfileResponse(
                AuthController.toSummary(user),
                SmokingController.toBaselineResponse(baseline));
    }

    @PutMapping
    @Transactional
    public ProfileDtos.ProfileResponse updateProfile(
            Authentication authentication,
            @Valid @RequestBody ProfileDtos.ProfileUpdateRequest req) {

        AppUser user = currentUserService.requireUser(authentication);
        user.setName(req.name().trim());
        user.setAge(req.age());
        user.setOccupation(req.occupation());
        user.setDailyRoutine(req.dailyRoutine());
        if (req.preferredLanguage() != null && !req.preferredLanguage().isBlank()) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        if (req.wakeUpTime() != null) user.setWakeUpTime(req.wakeUpTime());
        if (req.sleepTime() != null) user.setSleepTime(req.sleepTime());
        user.setTriggers(req.triggers());
        user.setPersonalityTraits(req.personalityTraits());
        user.setInterests(req.interests());
        user.setGoals(req.goals());
        user.setAiConsentGranted(req.aiConsentGranted());
        user.setDarkModeEnabled(req.darkModeEnabled());
        user = userRepository.save(user);

        SmokingBaseline baseline = getOrCreateDefaultBaseline(user);
        return new ProfileDtos.ProfileResponse(
                AuthController.toSummary(user),
                SmokingController.toBaselineResponse(baseline));
    }

    private SmokingBaseline getOrCreateDefaultBaseline(AppUser user) {
        return baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline def = new SmokingBaseline();
                    def.setUser(user);
                    return baselineRepository.save(def);
                });
    }
}
