package com.quitter.api.notifications;

import com.quitter.api.ai.TriggerIntelligenceService;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    public record PreferenceDto(
            boolean journalingEnabled,
            boolean waterEnabled,
            boolean exerciseEnabled,
            boolean meditationEnabled,
            boolean timetableEnabled,
            boolean sleepEnabled,
            boolean cravingRiskEnabled,
            boolean dailyCheckInEnabled,
            int waterFrequencyMinutes,
            LocalTime quietHoursStart,
            LocalTime quietHoursEnd
    ) {}

    public record ReminderDto(Long id, String reminderType, String message, LocalTime scheduledTime, boolean readFlag, Instant createdAt) {}

    private final CurrentUserService currentUserService;
    private final NotificationPreferenceRepository prefRepository;
    private final NotificationItemRepository itemRepository;
    private final TriggerIntelligenceService triggerService;

    public NotificationController(
            CurrentUserService currentUserService,
            NotificationPreferenceRepository prefRepository,
            NotificationItemRepository itemRepository,
            TriggerIntelligenceService triggerService) {
        this.currentUserService = currentUserService;
        this.prefRepository = prefRepository;
        this.itemRepository = itemRepository;
        this.triggerService = triggerService;
    }

    @GetMapping("/preferences")
    public PreferenceDto getPreferences(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return toDto(getOrCreatePref(user));
    }

    @PutMapping("/preferences")
    @Transactional
    public PreferenceDto updatePreferences(Authentication authentication, @RequestBody PreferenceDto req) {
        AppUser user = currentUserService.requireUser(authentication);
        NotificationPreference p = getOrCreatePref(user);
        p.setJournalingEnabled(req.journalingEnabled());
        p.setWaterEnabled(req.waterEnabled());
        p.setExerciseEnabled(req.exerciseEnabled());
        p.setMeditationEnabled(req.meditationEnabled());
        p.setTimetableEnabled(req.timetableEnabled());
        p.setSleepEnabled(req.sleepEnabled());
        p.setCravingRiskEnabled(req.cravingRiskEnabled());
        p.setDailyCheckInEnabled(req.dailyCheckInEnabled());
        p.setWaterFrequencyMinutes(Math.max(30, req.waterFrequencyMinutes()));
        if (req.quietHoursStart() != null) p.setQuietHoursStart(req.quietHoursStart());
        if (req.quietHoursEnd() != null) p.setQuietHoursEnd(req.quietHoursEnd());
        return toDto(prefRepository.save(p));
    }

    @GetMapping
    public List<ReminderDto> listReminders(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return itemRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(n -> new ReminderDto(n.getId(), n.getReminderType(), n.getMessage(), n.getScheduledTime(), n.isReadFlag(), n.getCreatedAt()))
                .toList();
    }

    @PostMapping("/generate-smart")
    @Transactional
    public List<ReminderDto> generateSmartReminders(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        NotificationPreference p = getOrCreatePref(user);
        List<NotificationItem> created = new ArrayList<>();

        if (p.isWaterEnabled() && !isInQuietHours(LocalTime.of(11, 0), p)) {
            created.add(makeItem(user, "WATER", "Time for a refreshing glass of water or lemon mint water 💧", LocalTime.of(11, 0)));
        }
        if (p.isCravingRiskEnabled()) {
            var bundle = triggerService.analyze(user);
            if (!bundle.timetableInterventions().isEmpty()) {
                var iv = bundle.timetableInterventions().getFirst();
                created.add(makeItem(user, "CRAVING_RISK", "Gentle heads-up for " + iv.riskyActivity() + ": " + iv.suggestedRoutine(), LocalTime.of(13, 5)));
            }
        }
        if (p.isJournalingEnabled() && !isInQuietHours(LocalTime.of(21, 30), p)) {
            created.add(makeItem(user, "JOURNAL", "Evening wind-down: jot down one grateful moment in My Journal 📓", LocalTime.of(21, 30)));
        }
        if (p.isSleepEnabled()) {
            created.add(makeItem(user, "SLEEP", "Prepare for restful sleep — put screens away gently 🌙", p.getQuietHoursStart()));
        }

        return itemRepository.saveAll(created).stream()
                .map(n -> new ReminderDto(n.getId(), n.getReminderType(), n.getMessage(), n.getScheduledTime(), n.isReadFlag(), n.getCreatedAt()))
                .toList();
    }

    public static boolean isInQuietHours(LocalTime candidate, NotificationPreference p) {
        LocalTime start = p.getQuietHoursStart();
        LocalTime end = p.getQuietHoursEnd();
        if (start.equals(end)) return false;
        if (start.isBefore(end)) {
            return !candidate.isBefore(start) && candidate.isBefore(end);
        }
        return !candidate.isBefore(start) || candidate.isBefore(end);
    }

    private NotificationItem makeItem(AppUser user, String type, String msg, LocalTime time) {
        NotificationItem n = new NotificationItem();
        n.setUser(user);
        n.setReminderType(type);
        n.setMessage(msg);
        n.setScheduledTime(time);
        return n;
    }

    private NotificationPreference getOrCreatePref(AppUser user) {
        return prefRepository.findByUser(user).orElseGet(() -> {
            NotificationPreference np = new NotificationPreference();
            np.setUser(user);
            return prefRepository.save(np);
        });
    }

    private PreferenceDto toDto(NotificationPreference p) {
        return new PreferenceDto(
                p.isJournalingEnabled(), p.isWaterEnabled(), p.isExerciseEnabled(),
                p.isMeditationEnabled(), p.isTimetableEnabled(), p.isSleepEnabled(),
                p.isCravingRiskEnabled(), p.isDailyCheckInEnabled(),
                p.getWaterFrequencyMinutes(), p.getQuietHoursStart(), p.getQuietHoursEnd());
    }
}
