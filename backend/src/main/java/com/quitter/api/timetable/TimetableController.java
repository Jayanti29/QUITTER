package com.quitter.api.timetable;

import com.quitter.api.common.ResourceNotFoundException;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TimetableController {

    public record EventRequest(
            @NotBlank String title,
            String category,
            DayOfWeek dayOfWeek,
            LocalDate specificDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            boolean recurring,
            boolean completed,
            boolean missed,
            int reminderMinutesBefore,
            String notes
    ) {}

    public record RescheduleRequest(
            @NotNull LocalTime newStartTime,
            @NotNull LocalTime newEndTime,
            LocalDate newDate,
            DayOfWeek newDayOfWeek
    ) {}

    public record EventResponse(
            Long id,
            String title,
            String category,
            DayOfWeek dayOfWeek,
            LocalDate specificDate,
            LocalTime startTime,
            LocalTime endTime,
            boolean recurring,
            boolean completed,
            boolean missed,
            int reminderMinutesBefore,
            String notes,
            String googleEventId
    ) {}

    public record HabitRequest(@NotBlank String title, String category) {}

    public record HabitResponse(
            Long id,
            String title,
            String category,
            int currentStreak,
            LocalDate lastCompletedDate,
            int totalCompletions,
            boolean completedToday
    ) {}

    private final CurrentUserService currentUserService;
    private final TimetableEventRepository eventRepository;
    private final HabitRepository habitRepository;

    public TimetableController(
            CurrentUserService currentUserService,
            TimetableEventRepository eventRepository,
            HabitRepository habitRepository) {
        this.currentUserService = currentUserService;
        this.eventRepository = eventRepository;
        this.habitRepository = habitRepository;
    }

    @GetMapping("/timetable")
    public List<EventResponse> listEvents(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return eventRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user)
                .stream()
                .map(TimetableController::toResponse)
                .toList();
    }

    @GetMapping("/timetable/today")
    public List<EventResponse> todayEvents(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        LocalDate today = LocalDate.now();
        DayOfWeek dow = today.getDayOfWeek();
        return eventRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user)
                .stream()
                .filter(e -> (e.getSpecificDate() != null && e.getSpecificDate().equals(today))
                        || (e.isRecurring() && (e.getDayOfWeek() == null || e.getDayOfWeek() == dow)))
                .map(TimetableController::toResponse)
                .toList();
    }

    @PostMapping("/timetable")
    @Transactional
    public EventResponse createEvent(Authentication authentication, @Valid @RequestBody EventRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        TimetableEvent event = new TimetableEvent();
        event.setUser(user);
        applyRequest(event, req);
        return toResponse(eventRepository.save(event));
    }

    @PutMapping("/timetable/{id}")
    @Transactional
    public EventResponse updateEvent(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody EventRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        TimetableEvent event = eventRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable event not found."));
        applyRequest(event, req);
        return toResponse(eventRepository.save(event));
    }

    @PostMapping("/timetable/{id}/reschedule")
    @Transactional
    public EventResponse rescheduleEvent(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody RescheduleRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        TimetableEvent event = eventRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable event not found."));
        event.setStartTime(req.newStartTime());
        event.setEndTime(req.newEndTime());
        if (req.newDate() != null) event.setSpecificDate(req.newDate());
        if (req.newDayOfWeek() != null) event.setDayOfWeek(req.newDayOfWeek());
        event.setMissed(false);
        return toResponse(eventRepository.save(event));
    }

    @DeleteMapping("/timetable/{id}")
    @Transactional
    public void deleteEvent(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        TimetableEvent event = eventRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable event not found."));
        eventRepository.delete(event);
    }

    @PostMapping("/timetable/seed-college")
    @Transactional
    public List<EventResponse> seedCollegeRoutine(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        if (!eventRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user).isEmpty()) {
            return eventRepository.findByUserOrderByStartTimeAscDisplayOrderAsc(user)
                    .stream().map(TimetableController::toResponse).toList();
        }
        List<TimetableEvent> defaults = List.of(
                makeEvent(user, "Wake up + hydrate", "MEAL", LocalTime.of(6, 30), LocalTime.of(7, 0), 1),
                makeEvent(user, "Yoga / stretching", "EXERCISE", LocalTime.of(7, 0), LocalTime.of(7, 30), 2),
                makeEvent(user, "College", "COLLEGE", LocalTime.of(8, 15), LocalTime.of(16, 15), 3),
                makeEvent(user, "Lunch + 5-min walk", "MEAL", LocalTime.of(13, 0), LocalTime.of(13, 30), 4),
                makeEvent(user, "Relax + hobby", "HOBBY", LocalTime.of(16, 30), LocalTime.of(17, 30), 5),
                makeEvent(user, "Exercise / walking", "EXERCISE", LocalTime.of(18, 0), LocalTime.of(18, 45), 6),
                makeEvent(user, "Study / career growth", "STUDY", LocalTime.of(19, 30), LocalTime.of(21, 0), 7),
                makeEvent(user, "Journaling + meditation", "MEDITATION", LocalTime.of(21, 30), LocalTime.of(22, 0), 8),
                makeEvent(user, "Sleep routine", "SLEEP", LocalTime.of(22, 30), LocalTime.of(23, 0), 9)
        );
        return eventRepository.saveAll(defaults).stream().map(TimetableController::toResponse).toList();
    }

    @GetMapping("/habits")
    public List<HabitResponse> listHabits(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        LocalDate today = LocalDate.now();
        return habitRepository.findByUserOrderByCreatedAtAsc(user).stream()
                .map(h -> toHabitResponse(h, today))
                .toList();
    }

    @PostMapping("/habits")
    @Transactional
    public HabitResponse createHabit(Authentication authentication, @Valid @RequestBody HabitRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        Habit h = new Habit();
        h.setUser(user);
        h.setTitle(req.title().trim());
        h.setCategory(req.category() != null && !req.category().isBlank() ? req.category() : "WELLNESS");
        return toHabitResponse(habitRepository.save(h), LocalDate.now());
    }

    @PostMapping("/habits/{id}/complete")
    @Transactional
    public HabitResponse completeHabitToday(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        Habit h = habitRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Habit not found."));
        LocalDate today = LocalDate.now();
        if (!today.equals(h.getLastCompletedDate())) {
            boolean consecutive = today.minusDays(1).equals(h.getLastCompletedDate());
            h.setCurrentStreak(consecutive ? h.getCurrentStreak() + 1 : 1);
            h.setLastCompletedDate(today);
            h.setTotalCompletions(h.getTotalCompletions() + 1);
            h = habitRepository.save(h);
        }
        return toHabitResponse(h, today);
    }

    @DeleteMapping("/habits/{id}")
    @Transactional
    public void deleteHabit(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        Habit h = habitRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Habit not found."));
        habitRepository.delete(h);
    }

    private void applyRequest(TimetableEvent event, EventRequest req) {
        if (req.endTime().isBefore(req.startTime())) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        event.setTitle(req.title().trim());
        event.setCategory(req.category() != null && !req.category().isBlank() ? req.category() : "ROUTINE");
        event.setDayOfWeek(req.dayOfWeek());
        event.setSpecificDate(req.specificDate());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setRecurring(req.recurring());
        event.setCompleted(req.completed());
        event.setMissed(req.missed());
        event.setReminderMinutesBefore(Math.max(0, req.reminderMinutesBefore()));
        event.setNotes(req.notes());
    }

    private TimetableEvent makeEvent(AppUser user, String title, String category, LocalTime start, LocalTime end, int order) {
        TimetableEvent e = new TimetableEvent();
        e.setUser(user);
        e.setTitle(title);
        e.setCategory(category);
        e.setStartTime(start);
        e.setEndTime(end);
        e.setRecurring(true);
        e.setDisplayOrder(order);
        return e;
    }

    public static EventResponse toResponse(TimetableEvent e) {
        return new EventResponse(
                e.getId(), e.getTitle(), e.getCategory(), e.getDayOfWeek(), e.getSpecificDate(),
                e.getStartTime(), e.getEndTime(), e.isRecurring(), e.isCompleted(), e.isMissed(),
                e.getReminderMinutesBefore(), e.getNotes(), e.getGoogleEventId());
    }

    private static HabitResponse toHabitResponse(Habit h, LocalDate today) {
        return new HabitResponse(
                h.getId(), h.getTitle(), h.getCategory(), h.getCurrentStreak(),
                h.getLastCompletedDate(), h.getTotalCompletions(), today.equals(h.getLastCompletedDate()));
    }
}
