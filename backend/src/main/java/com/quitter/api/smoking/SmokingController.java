package com.quitter.api.smoking;

import com.quitter.api.ai.LumiAiService;
import com.quitter.api.common.ResourceNotFoundException;
import com.quitter.api.craving.CravingLogRepository;
import com.quitter.api.nutrition.HydrationLog;
import com.quitter.api.nutrition.HydrationLogRepository;
import com.quitter.api.user.AppUser;
import com.quitter.api.wellness.ActivityLog;
import com.quitter.api.wellness.ActivityLogRepository;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

@RestController
@RequestMapping("/api/smoking")
public class SmokingController {

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository logRepository;
    private final SmokingCalculationService calculationService;
    private final CravingLogRepository cravingRepository;
    private final ActivityLogRepository activityRepository;
    private final HydrationLogRepository hydrationRepository;
    private final LumiAiService lumiAiService;

    public SmokingController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository logRepository,
            SmokingCalculationService calculationService,
            CravingLogRepository cravingRepository,
            ActivityLogRepository activityRepository,
            HydrationLogRepository hydrationRepository,
            LumiAiService lumiAiService) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.baselineRepository = baselineRepository;
        this.logRepository = logRepository;
        this.calculationService = calculationService;
        this.cravingRepository = cravingRepository;
        this.activityRepository = activityRepository;
        this.hydrationRepository = hydrationRepository;
        this.lumiAiService = lumiAiService;
    }

    @GetMapping("/dashboard")
    public SmokingDtos.DashboardResponse getDashboard(
            Authentication authentication,
            @RequestParam(required = false) String timezone) {
        AppUser user = currentUserService.requireUser(authentication);
        ZoneId zone = resolveZone(timezone);
        LocalDate today = LocalDate.now(zone);
        return buildDashboard(user, today);
    }

    @GetMapping("/logs")
    public List<SmokingDtos.SmokingLogResponse> getLogs(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return logRepository.findByUserOrderByLogDateDescEventTimeDesc(user)
                .stream()
                .map(SmokingController::toLogResponse)
                .toList();
    }

    @PostMapping("/logs")
    @Transactional
    public ResponseEntity<SmokingDtos.LogMutationResponse> createLog(
            Authentication authentication,
            @Valid @RequestBody SmokingDtos.LogSmokingRequest req) {

        AppUser user = currentUserService.requireUser(authentication);
        SmokingBaseline baseline = getOrCreateDefaultBaseline(user);

        SmokingLog entry = new SmokingLog();
        entry.setUser(user);
        applyLogFields(entry, req, baseline);
        entry = logRepository.save(entry);

        ZoneId zone = resolveZone(req.timezone());
        LocalDate today = LocalDate.now(zone);
        SmokingDtos.DashboardResponse dashboard = buildDashboard(user, today);

        // Persist updated longest streak if beaten (never reduces longest streak on relapse)
        if (dashboard.longestSmokeFreeStreak() > user.getLongestStreakDays()) {
            user.setLongestStreakDays(dashboard.longestSmokeFreeStreak());
            userRepository.save(user);
        }

        String supportiveMessage = entry.isSmoked()
                ? lumiAiService.generateRelapseSupportMessage(user, entry.getTriggerReason())
                : "Beautiful job checking in smoke-free today! Every healthy choice strengthens your routine.";

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SmokingDtos.LogMutationResponse(toLogResponse(entry), supportiveMessage, dashboard));
    }

    @PutMapping("/logs/{id}")
    @Transactional
    public SmokingDtos.LogMutationResponse updateLog(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody SmokingDtos.LogSmokingRequest req) {

        AppUser user = currentUserService.requireUser(authentication);
        SmokingLog entry = logRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Smoking log entry not found."));
        SmokingBaseline baseline = getOrCreateDefaultBaseline(user);

        applyLogFields(entry, req, baseline);
        entry = logRepository.save(entry);

        ZoneId zone = resolveZone(req.timezone());
        SmokingDtos.DashboardResponse dashboard = buildDashboard(user, LocalDate.now(zone));
        String supportiveMessage = entry.isSmoked()
                ? "Entry updated. Remember, every log helps us understand your patterns without judgment."
                : "Entry updated — celebrating your smoke-free day!";

        return new SmokingDtos.LogMutationResponse(toLogResponse(entry), supportiveMessage, dashboard);
    }

    @DeleteMapping("/logs/{id}")
    @Transactional
    public SmokingDtos.DashboardResponse deleteLog(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam(required = false) String timezone) {

        AppUser user = currentUserService.requireUser(authentication);
        SmokingLog entry = logRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Smoking log entry not found."));
        logRepository.delete(entry);

        return buildDashboard(user, LocalDate.now(resolveZone(timezone)));
    }

    @PutMapping("/baseline")
    @Transactional
    public SmokingDtos.BaselineResponse updateBaseline(
            Authentication authentication,
            @Valid @RequestBody SmokingDtos.UpdateBaselineRequest req) {

        AppUser user = currentUserService.requireUser(authentication);
        baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .ifPresent(prev -> {
                    prev.setActive(false);
                    baselineRepository.save(prev);
                });

        SmokingBaseline next = new SmokingBaseline();
        next.setUser(user);
        next.setDailyCigarettes(req.dailyCigarettes());
        next.setCigarettesPerPack(req.cigarettesPerPack());
        next.setPricePerCigarette(req.pricePerCigarette());
        next.setCurrencySymbol(req.currencySymbol() != null && !req.currencySymbol().isBlank() ? req.currencySymbol() : "₹");
        next.setYearsSmoking(req.yearsSmoking());
        next.setPreferredSmokingTimes(req.preferredSmokingTimes());
        next.setPreviousQuitAttempts(req.previousQuitAttempts());
        next.setMainReasons(req.mainReasons());
        next.setQuittingApproach(req.quittingApproach() != null ? req.quittingApproach() : "Gradual & Mindful");
        next.setDesiredQuitDate(req.desiredQuitDate());
        next.setActive(true);
        next = baselineRepository.save(next);
        return toBaselineResponse(next);
    }

    private void applyLogFields(SmokingLog entry, SmokingDtos.LogSmokingRequest req, SmokingBaseline baseline) {
        boolean smoked = Boolean.TRUE.equals(req.smoked()) && req.cigaretteCount() > 0;
        entry.setLogDate(req.logDate());
        entry.setEventTime(req.eventTime() != null ? req.eventTime() : LocalTime.now());
        entry.setTimezone(req.timezone() != null && !req.timezone().isBlank() ? req.timezone() : "Asia/Kolkata");
        entry.setSmoked(smoked);
        entry.setCigaretteCount(smoked ? req.cigaretteCount() : 0);
        entry.setTriggerReason(req.triggerReason());
        entry.setMood(req.mood());
        entry.setNotes(req.notes());
        if (entry.getBaselineCigarettesSnapshot() <= 0) {
            entry.setBaselineCigarettesSnapshot(baseline.getDailyCigarettes());
            entry.setPricePerCigaretteSnapshot(baseline.getPricePerCigarette());
        }
    }

    private SmokingDtos.DashboardResponse buildDashboard(AppUser user, LocalDate today) {
        SmokingBaseline baseline = getOrCreateDefaultBaseline(user);
        List<SmokingLog> logs = logRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        SmokingCalculationService.OverallStats stats = calculationService.computeOverallStats(user, baseline, logs, today);
        List<SmokingCalculationService.DailySummary> daily = calculationService.summarizeByDate(logs, baseline)
                .stream()
                .limit(14)
                .toList();

        String greeting = buildGreeting(user.getName(), LocalTime.now());
        String dailyMessage = lumiAiService.generateDailyMessage(user, stats.todayStatus(), stats.currentSmokeFreeStreak());

        int movementToday = activityRepository.findByUserAndActivityDate(user, today)
                .stream().mapToInt(ActivityLog::getDurationMinutes).sum();
        int waterToday = hydrationRepository.findByUserAndLogDate(user, today)
                .stream().mapToInt(HydrationLog::getGlasses).sum();

        return new SmokingDtos.DashboardResponse(
                user.getName(),
                today,
                greeting,
                dailyMessage,
                user.getLatestMood(),
                baseline.getCurrencySymbol(),
                baseline.getDailyCigarettes(),
                baseline.getPricePerCigarette(),
                stats.smokedToday(),
                stats.avoidedToday(),
                stats.savedToday(),
                stats.todayReductionPercent(),
                stats.todayStatus(),
                stats.currentSmokeFreeStreak(),
                stats.longestSmokeFreeStreak(),
                stats.totalSmokeFreeDays(),
                stats.totalCigarettesAvoided(),
                stats.totalEstimatedMoneySaved(),
                cravingRepository.countByUserAndCravingPassedTrue(user),
                movementToday,
                waterToday,
                stats.weeklyCigarettes(),
                stats.monthlyCigarettes(),
                "Estimated from your baseline average consumption",
                daily
        );
    }

    private SmokingBaseline getOrCreateDefaultBaseline(AppUser user) {
        return baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline def = new SmokingBaseline();
                    def.setUser(user);
                    return baselineRepository.save(def);
                });
    }

    private ZoneId resolveZone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(timezone);
        } catch (Exception ex) {
            return ZoneId.systemDefault();
        }
    }

    private String buildGreeting(String name, LocalTime now) {
        int hour = now.getHour();
        String partOfDay = hour < 12 ? "GOOD MORNING" : (hour < 17 ? "GOOD AFTERNOON" : "GOOD EVENING");
        return partOfDay + " ♡ · Hello, " + name + "!";
    }

    public static SmokingDtos.SmokingLogResponse toLogResponse(SmokingLog log) {
        return new SmokingDtos.SmokingLogResponse(
                log.getId(),
                log.getLogDate(),
                log.getEventTime(),
                log.getTimezone(),
                log.isSmoked(),
                log.getCigaretteCount(),
                log.getTriggerReason(),
                log.getMood(),
                log.getNotes(),
                log.getBaselineCigarettesSnapshot(),
                log.getPricePerCigaretteSnapshot()
        );
    }

    public static SmokingDtos.BaselineResponse toBaselineResponse(SmokingBaseline baseline) {
        return new SmokingDtos.BaselineResponse(
                baseline.getId(),
                baseline.getDailyCigarettes(),
                baseline.getCigarettesPerPack(),
                baseline.getPricePerCigarette(),
                baseline.getCurrencySymbol(),
                baseline.getYearsSmoking(),
                baseline.getPreferredSmokingTimes(),
                baseline.getPreviousQuitAttempts(),
                baseline.getMainReasons(),
                baseline.getQuittingApproach(),
                baseline.getDesiredQuitDate()
        );
    }
}
