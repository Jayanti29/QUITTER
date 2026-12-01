package com.quitter.api.auth;

import com.quitter.api.security.JwtService;
import com.quitter.api.smoking.SmokingBaseline;
import com.quitter.api.smoking.SmokingBaselineRepository;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AppUserRepository userRepository;
    private final SmokingBaselineRepository baselineRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;

    public AuthController(
            AppUserRepository userRepository,
            SmokingBaselineRepository baselineRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            CurrentUserService currentUserService) {
        this.userRepository = userRepository;
        this.baselineRepository = baselineRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        AppUser user = new AppUser();
        user.setName(req.name().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setAge(req.age());
        user.setOccupation(req.occupation());
        user.setDailyRoutine(req.dailyRoutine() != null ? req.dailyRoutine() : "College");
        if (req.wakeUpTime() != null) {
            user.setWakeUpTime(req.wakeUpTime());
        } else {
            user.setWakeUpTime(LocalTime.of(6, 30));
        }
        if (req.sleepTime() != null) {
            user.setSleepTime(req.sleepTime());
        } else {
            user.setSleepTime(LocalTime.of(22, 30));
        }
        user = userRepository.save(user);

        SmokingBaseline baseline = new SmokingBaseline();
        baseline.setUser(user);
        baseline.setDailyCigarettes(req.baselineDailyCigarettes() != null ? req.baselineDailyCigarettes() : 5);
        baseline.setPricePerCigarette(req.pricePerCigarette() != null ? req.pricePerCigarette() : 20.0);
        baseline.setCurrencySymbol(req.currencySymbol() != null && !req.currencySymbol().isBlank() ? req.currencySymbol() : "₹");
        baseline.setDesiredQuitDate(req.desiredQuitDate());
        baseline.setActive(true);
        baselineRepository.save(baseline);

        String token = jwtService.generateToken(user.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new AuthDtos.AuthResponse(token, toSummary(user)));
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, req.password()));
        AppUser user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Account not found."));
        String token = jwtService.generateToken(user.getEmail());
        return new AuthDtos.AuthResponse(token, toSummary(user));
    }

    @GetMapping("/me")
    public AuthDtos.UserSummary me(Authentication authentication) {
        return toSummary(currentUserService.requireUser(authentication));
    }

    public static AuthDtos.UserSummary toSummary(AppUser user) {
        return new AuthDtos.UserSummary(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getAge(),
                user.getOccupation(),
                user.getDailyRoutine(),
                user.getPreferredLanguage(),
                user.getWakeUpTime(),
                user.getSleepTime(),
                user.getPersonalityTraits(),
                user.getInterests(),
                user.getGoals(),
                user.getTriggers(),
                user.getAiProfileSummary(),
                user.getLatestMood(),
                user.isOnboardingCompleted(),
                user.isAiConsentGranted(),
                user.isDarkModeEnabled(),
                user.getLongestStreakDays()
        );
    }
}
