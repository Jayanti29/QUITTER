package com.quitter.api.achievements;

import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.journal.JournalEntryRepository;
import com.quitter.api.smoking.*;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import com.quitter.api.wellness.ActivityLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gamification & Achievements:
 * Preserves unlocked historical achievements permanently — relapses never revoke earned badges.
 */
@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    public record BadgeStatus(
            String badgeCode,
            String title,
            String description,
            boolean unlocked,
            Instant unlockedAt
    ) {}

    public record AchievementBundle(
            int unlockedCount,
            int totalCount,
            String supportiveNote,
            List<BadgeStatus> badges
    ) {}

    private record BadgeDef(String code, String title, String description) {}

    private static final List<BadgeDef> DEFINITIONS = List.of(
            new BadgeDef("FIRST_DAY", "First 24 Hours 🌸", "Completed your first recorded smoke-free day."),
            new BadgeDef("THREE_DAYS", "3 Smoke-Free Days ✨", "Reached 3 smoke-free days — preserved even if you stumble later."),
            new BadgeDef("SEVEN_DAYS", "7-Day Milestone 🌿", "Completed a full 7-day smoke-free streak."),
            new BadgeDef("FOURTEEN_DAYS", "14-Day Milestone 💜", "Two weeks of smoke-free momentum."),
            new BadgeDef("THIRTY_DAYS", "30-Day Bloom 👑", "Thirty days smoke-free — a huge personal milestone!"),
            new BadgeDef("CRAVING_SURFER", "Urge Surfer 🌊", "Resisted at least 1 craving in Emergency Craving Mode."),
            new BadgeDef("MINDFUL_MOVER", "Body & Mind Mover 🧘", "Logged a movement, yoga, or breathing session."),
            new BadgeDef("JOURNAL_KEEPER", "Reflective Heart 📓", "Saved your first emotional journal entry.")
    );

    private final CurrentUserService currentUserService;
    private final AchievementRepository achievementRepository;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository smokingLogRepository;
    private final SmokingCalculationService calculationService;
    private final CravingLogRepository cravingRepository;
    private final ActivityLogRepository activityRepository;
    private final JournalEntryRepository journalRepository;

    public AchievementController(
            CurrentUserService currentUserService,
            AchievementRepository achievementRepository,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository smokingLogRepository,
            SmokingCalculationService calculationService,
            CravingLogRepository cravingRepository,
            ActivityLogRepository activityRepository,
            JournalEntryRepository journalRepository) {
        this.currentUserService = currentUserService;
        this.achievementRepository = achievementRepository;
        this.baselineRepository = baselineRepository;
        this.smokingLogRepository = smokingLogRepository;
        this.calculationService = calculationService;
        this.cravingRepository = cravingRepository;
        this.activityRepository = activityRepository;
        this.journalRepository = journalRepository;
    }

    @GetMapping
    @Transactional
    public AchievementBundle getAchievements(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        evaluateAndUnlock(user);

        Map<String, Achievement> unlockedMap = achievementRepository.findByUserOrderByUnlockedAtDesc(user)
                .stream().collect(Collectors.toMap(Achievement::getBadgeCode, a -> a));

        List<BadgeStatus> list = DEFINITIONS.stream()
                .map(def -> {
                    Achievement a = unlockedMap.get(def.code());
                    return new BadgeStatus(def.code(), def.title(), def.description(), a != null, a != null ? a.getUnlockedAt() : null);
                })
                .toList();

        return new AchievementBundle(
                unlockedMap.size(),
                DEFINITIONS.size(),
                "Your badges are yours forever — a lapse never erases what you've already achieved.",
                list
        );
    }

    private void evaluateAndUnlock(AppUser user) {
        SmokingBaseline baseline = baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline b = new SmokingBaseline();
                    b.setUser(user);
                    return b;
                });
        List<SmokingLog> logs = smokingLogRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        SmokingCalculationService.OverallStats stats = calculationService.computeOverallStats(user, baseline, logs, LocalDate.now());

        if (stats.totalSmokeFreeDays() >= 1) unlockIfNew(user, "FIRST_DAY");
        if (stats.longestSmokeFreeStreak() >= 3 || stats.totalSmokeFreeDays() >= 3) unlockIfNew(user, "THREE_DAYS");
        if (stats.longestSmokeFreeStreak() >= 7) unlockIfNew(user, "SEVEN_DAYS");
        if (stats.longestSmokeFreeStreak() >= 14) unlockIfNew(user, "FOURTEEN_DAYS");
        if (stats.longestSmokeFreeStreak() >= 30) unlockIfNew(user, "THIRTY_DAYS");
        if (cravingRepository.countByUserAndCravingPassedTrue(user) >= 1) unlockIfNew(user, "CRAVING_SURFER");
        if (activityRepository.countByUserAndCompletedTrue(user) >= 1) unlockIfNew(user, "MINDFUL_MOVER");
        if (journalRepository.countByUser(user) >= 1) unlockIfNew(user, "JOURNAL_KEEPER");
    }

    private void unlockIfNew(AppUser user, String code) {
        if (achievementRepository.existsByUserAndBadgeCode(user, code)) {
            return;
        }
        DEFINITIONS.stream().filter(d -> d.code().equals(code)).findFirst().ifPresent(def -> {
            Achievement a = new Achievement();
            a.setUser(user);
            a.setBadgeCode(def.code());
            a.setTitle(def.title());
            a.setDescription(def.description());
            achievementRepository.save(a);
        });
    }
}
