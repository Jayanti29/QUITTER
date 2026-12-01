package com.quitter.api.wellness;

import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/wellness")
public class WellnessController {

    public record WorkoutPlan(String category, String level, String title, String durationRange, String guide) {}

    public record LogActivityRequest(
            LocalDate activityDate,
            @NotBlank String category,
            @NotBlank String fitnessLevel,
            @NotBlank String title,
            @Min(1) @Max(300) int durationMinutes,
            @Min(0) int steps,
            @Min(1) @Max(10) int energyLevel,
            @Min(1) @Max(10) int perceivedStamina
    ) {}

    public record ActivityResponse(
            Long id, LocalDate activityDate, String category, String fitnessLevel,
            String title, int durationMinutes, int steps, int energyLevel, int perceivedStamina
    ) {}

    public record WellnessSummary(
            int minutesToday,
            int totalSessions,
            int totalMinutes,
            double averageStamina,
            String gradualProgressionTip,
            String medicalDisclaimer,
            List<WorkoutPlan> catalog,
            List<ActivityResponse> recentLogs
    ) {}

    private static final List<WorkoutPlan> CATALOG = List.of(
            new WorkoutPlan("WALKING", "BEGINNER", "Gentle 10-Min Fresh-Air Walk", "5–10 min", "Walk at a comfortable pace focusing on relaxed shoulders."),
            new WorkoutPlan("YOGA", "BEGINNER", "Morning Stretch & Sun Flow", "5–10 min", "Cat-cow, neck rolls, gentle seated twist, and child's pose."),
            new WorkoutPlan("BREATHING", "BEGINNER", "4-4-6 Calming Breathwork", "5 min", "Inhale 4s, hold 4s, exhale slowly 6s to ease craving tension."),
            new WorkoutPlan("MEDITATION", "BEGINNER", "Guided Body-Scan Meditation", "8 min", "Notice tension from shoulders to toes without judging thoughts."),
            new WorkoutPlan("STRETCHING", "INTERMEDIATE", "Post-Study Desk Release", "15–20 min", "Hamstring stretch, chest opener, wrist circles, and back twist."),
            new WorkoutPlan("BODYWEIGHT", "INTERMEDIATE", "Balanced Bodyweight Circuit", "15–25 min", "Squats, wall push-ups, glute bridges, and plank holds."),
            new WorkoutPlan("CARDIO", "ADVANCED", "Energizing Brisk Walk / Jog Mix", "30–45 min", "Alternating brisk walking and light cardio intervals."),
            new WorkoutPlan("YOGA", "ADVANCED", "Full Flow & Mindfulness", "30–45 min", "Sun salutations, balance poses, and 10-min mindful savasana.")
    );

    private final CurrentUserService currentUserService;
    private final ActivityLogRepository activityRepository;

    public WellnessController(CurrentUserService currentUserService, ActivityLogRepository activityRepository) {
        this.currentUserService = currentUserService;
        this.activityRepository = activityRepository;
    }

    @GetMapping("/summary")
    public WellnessSummary getSummary(
            Authentication authentication,
            @RequestParam(required = false) String level) {
        AppUser user = currentUserService.requireUser(authentication);
        List<ActivityLog> logs = activityRepository.findByUserOrderByActivityDateDescCreatedAtDesc(user);
        LocalDate today = LocalDate.now();
        int minsToday = logs.stream().filter(a -> today.equals(a.getActivityDate())).mapToInt(ActivityLog::getDurationMinutes).sum();
        int totalMins = logs.stream().mapToInt(ActivityLog::getDurationMinutes).sum();
        double avgStamina = logs.isEmpty() ? 0.0 : Math.round(logs.stream().mapToInt(ActivityLog::getPerceivedStamina).average().orElse(0.0) * 10.0) / 10.0;

        List<WorkoutPlan> filteredCatalog = (level == null || level.isBlank() || "ALL".equalsIgnoreCase(level))
                ? CATALOG
                : CATALOG.stream().filter(w -> w.level().equalsIgnoreCase(level)).toList();

        String tip = logs.size() >= 5
                ? "Great consistency! You can gradually increase your session duration by 5 minutes this week."
                : "Start with short 5–10 minute beginner sessions to build steady momentum.";

        return new WellnessSummary(
                minsToday,
                logs.size(),
                totalMins,
                avgStamina,
                tip,
                "Regular movement supports overall fitness, mood, and stamina; exercise is not claimed to reverse past smoking damage.",
                filteredCatalog,
                logs.stream().limit(15).map(WellnessController::toResponse).toList()
        );
    }

    @PostMapping("/activities")
    @Transactional
    public ActivityResponse logActivity(Authentication authentication, @Valid @RequestBody LogActivityRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setActivityDate(req.activityDate() != null ? req.activityDate() : LocalDate.now());
        log.setCategory(req.category().trim().toUpperCase());
        log.setFitnessLevel(req.fitnessLevel().trim().toUpperCase());
        log.setTitle(req.title().trim());
        log.setDurationMinutes(req.durationMinutes());
        log.setSteps(req.steps());
        log.setEnergyLevel(req.energyLevel());
        log.setPerceivedStamina(req.perceivedStamina());
        log.setCompleted(true);
        return toResponse(activityRepository.save(log));
    }

    private static ActivityResponse toResponse(ActivityLog a) {
        return new ActivityResponse(
                a.getId(), a.getActivityDate(), a.getCategory(), a.getFitnessLevel(),
                a.getTitle(), a.getDurationMinutes(), a.getSteps(), a.getEnergyLevel(), a.getPerceivedStamina());
    }
}
