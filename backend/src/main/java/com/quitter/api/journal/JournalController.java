package com.quitter.api.journal;

import com.quitter.api.common.ResourceNotFoundException;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/journal")
public class JournalController {

    public record JournalRequest(
            LocalDate entryDate,
            @NotBlank String mood,
            @Min(1) @Max(10) int anxietyLevel,
            boolean experiencedCraving,
            boolean smoked,
            String anxiousAbout,
            String beforeCraving,
            String whatHelpedResist,
            String gratefulFor,
            String improveTomorrow,
            String freeText,
            boolean excludeFromAi
    ) {}

    public record JournalResponse(
            Long id,
            LocalDate entryDate,
            String mood,
            int anxietyLevel,
            boolean experiencedCraving,
            boolean smoked,
            String anxiousAbout,
            String beforeCraving,
            String whatHelpedResist,
            String gratefulFor,
            String improveTomorrow,
            String freeText,
            boolean excludeFromAi,
            Instant createdAt
    ) {}

    public record MoodLogRequest(@NotBlank String mood, @Min(1) @Max(10) int energyLevel, @Min(1) @Max(10) int anxietyLevel) {}
    public record MoodResponse(Long id, LocalDate entryDate, String mood, int energyLevel, int anxietyLevel, Instant recordedAt) {}

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final JournalEntryRepository journalRepository;
    private final MoodEntryRepository moodRepository;

    public JournalController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            JournalEntryRepository journalRepository,
            MoodEntryRepository moodRepository) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.journalRepository = journalRepository;
        this.moodRepository = moodRepository;
    }

    @GetMapping
    public List<JournalResponse> listEntries(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return journalRepository.findByUserOrderByEntryDateDescCreatedAtDesc(user)
                .stream()
                .map(JournalController::toResponse)
                .toList();
    }

    @PostMapping
    @Transactional
    public JournalResponse createEntry(Authentication authentication, @Valid @RequestBody JournalRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        JournalEntry entry = new JournalEntry();
        entry.setUser(user);
        applyRequest(entry, req);
        entry = journalRepository.save(entry);

        MoodEntry mood = new MoodEntry();
        mood.setUser(user);
        mood.setEntryDate(entry.getEntryDate());
        mood.setMood(entry.getMood());
        mood.setAnxietyLevel(entry.getAnxietyLevel());
        moodRepository.save(mood);

        user.setLatestMood(entry.getMood());
        userRepository.save(user);

        return toResponse(entry);
    }

    @PutMapping("/{id}")
    @Transactional
    public JournalResponse updateEntry(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody JournalRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        JournalEntry entry = journalRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
        applyRequest(entry, req);
        return toResponse(journalRepository.save(entry));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteEntry(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        JournalEntry entry = journalRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found."));
        journalRepository.delete(entry);
    }

    @GetMapping("/moods")
    public List<MoodResponse> listMoods(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return moodRepository.findByUserOrderByRecordedAtDesc(user).stream()
                .map(m -> new MoodResponse(m.getId(), m.getEntryDate(), m.getMood(), m.getEnergyLevel(), m.getAnxietyLevel(), m.getRecordedAt()))
                .toList();
    }

    @PostMapping("/moods")
    @Transactional
    public MoodResponse logMood(Authentication authentication, @Valid @RequestBody MoodLogRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        MoodEntry m = new MoodEntry();
        m.setUser(user);
        m.setMood(req.mood().trim());
        m.setEnergyLevel(req.energyLevel());
        m.setAnxietyLevel(req.anxietyLevel());
        m = moodRepository.save(m);

        user.setLatestMood(m.getMood());
        userRepository.save(user);
        return new MoodResponse(m.getId(), m.getEntryDate(), m.getMood(), m.getEnergyLevel(), m.getAnxietyLevel(), m.getRecordedAt());
    }

    private void applyRequest(JournalEntry entry, JournalRequest req) {
        entry.setEntryDate(req.entryDate() != null ? req.entryDate() : LocalDate.now());
        entry.setMood(req.mood().trim());
        entry.setAnxietyLevel(req.anxietyLevel());
        entry.setExperiencedCraving(req.experiencedCraving());
        entry.setSmoked(req.smoked());
        entry.setAnxiousAbout(req.anxiousAbout());
        entry.setBeforeCraving(req.beforeCraving());
        entry.setWhatHelpedResist(req.whatHelpedResist());
        entry.setGratefulFor(req.gratefulFor());
        entry.setImproveTomorrow(req.improveTomorrow());
        entry.setFreeText(req.freeText());
        entry.setExcludeFromAi(req.excludeFromAi());
    }

    public static JournalResponse toResponse(JournalEntry e) {
        return new JournalResponse(
                e.getId(), e.getEntryDate(), e.getMood(), e.getAnxietyLevel(),
                e.isExperiencedCraving(), e.isSmoked(), e.getAnxiousAbout(), e.getBeforeCraving(),
                e.getWhatHelpedResist(), e.getGratefulFor(), e.getImproveTomorrow(),
                e.getFreeText(), e.isExcludeFromAi(), e.getCreatedAt());
    }
}
