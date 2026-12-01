package com.quitter.api.craving;

import com.quitter.api.common.ResourceNotFoundException;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/cravings")
public class CravingController {

    public record StartCravingRequest(
            @Min(1) @Max(10) int initialIntensity,
            String triggerType,
            String contextNotes,
            int timerDurationSeconds,
            String groundingUsed,
            int roundNumber
    ) {}

    public record CompleteCravingRequest(
            @Min(1) @Max(10) int postTimerIntensity,
            boolean cravingPassed,
            String replacementActivity,
            String contextNotes
    ) {}

    public record CravingResponse(
            Long id,
            int initialIntensity,
            Integer postTimerIntensity,
            String triggerType,
            String contextNotes,
            int timerDurationSeconds,
            String groundingUsed,
            String replacementActivity,
            boolean cravingPassed,
            int roundNumber,
            Instant occurredAt,
            String recommendedNextStep
    ) {}

    public record CravingStats(long totalSessions, long totalResisted) {}

    private final CurrentUserService currentUserService;
    private final CravingLogRepository cravingRepository;

    public CravingController(CurrentUserService currentUserService, CravingLogRepository cravingRepository) {
        this.currentUserService = currentUserService;
        this.cravingRepository = cravingRepository;
    }

    @GetMapping
    public List<CravingResponse> list(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        return cravingRepository.findByUserOrderByOccurredAtDesc(user).stream()
                .map(c -> toResponse(c, suggestForTrigger(c.getTriggerType())))
                .toList();
    }

    @GetMapping("/stats")
    public CravingStats stats(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        List<CravingLog> all = cravingRepository.findByUserOrderByOccurredAtDesc(user);
        long resisted = cravingRepository.countByUserAndCravingPassedTrue(user);
        return new CravingStats(all.size(), resisted);
    }

    @PostMapping
    @Transactional
    public CravingResponse startSession(Authentication authentication, @Valid @RequestBody StartCravingRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        CravingLog log = new CravingLog();
        log.setUser(user);
        log.setInitialIntensity(req.initialIntensity());
        log.setTriggerType(req.triggerType());
        log.setContextNotes(req.contextNotes());
        log.setTimerDurationSeconds(req.timerDurationSeconds() > 0 ? req.timerDurationSeconds() : 300);
        log.setGroundingUsed(req.groundingUsed() != null && !req.groundingUsed().isBlank() ? req.groundingUsed() : "4-4-6 Slow Breathing");
        log.setRoundNumber(Math.max(1, req.roundNumber()));
        String suggestion = suggestForTrigger(req.triggerType());
        log.setReplacementActivity(suggestion);
        log = cravingRepository.save(log);
        return toResponse(log, suggestion);
    }

    @PutMapping("/{id}/complete")
    @Transactional
    public CravingResponse completeSession(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody CompleteCravingRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        CravingLog log = cravingRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Craving session not found."));
        log.setPostTimerIntensity(req.postTimerIntensity());
        log.setCravingPassed(req.cravingPassed());
        if (req.replacementActivity() != null && !req.replacementActivity().isBlank()) {
            log.setReplacementActivity(req.replacementActivity());
        }
        if (req.contextNotes() != null && !req.contextNotes().isBlank()) {
            log.setContextNotes(req.contextNotes());
        }
        log = cravingRepository.save(log);
        String msg = req.cravingPassed()
                ? "You surfed the urge and came out stronger! That resisted craving is saved to your progress."
                : "Cravings can come in waves — it is completely okay to start another 5-minute round, talk to Lumi, or reach out to a trusted person.";
        return toResponse(log, msg);
    }

    public static String suggestForTrigger(String trigger) {
        if (trigger == null) return "Sip cool lemon water and take 5 slow breaths.";
        String t = trigger.toLowerCase();
        if (t.contains("meal") || t.contains("lunch")) return "Brush your teeth or take a brisk 5-minute walk immediately after your meal.";
        if (t.contains("bored")) return "15-minute mini mission: make lemon water, read 5 pages, or try 'Surprise Me' in Discover Yourself.";
        if (t.contains("anxi") || t.contains("stress")) return "4-4-6 grounding breath + gentle shoulder stretch, or chat with Lumi about what's on your mind.";
        if (t.contains("social") || t.contains("friend")) return "Use your prepared refusal script and hold a warm cup of tea/water in your hands.";
        if (t.contains("study")) return "Step away from your desk for a 5-minute walk and hydrate before resuming.";
        if (t.contains("lone")) return "Message Lumi or call a supportive friend for a 5-minute catch-up.";
        return "Drink a full glass of water, stretch for 3 minutes, and ride the wave one minute at a time.";
    }

    private CravingResponse toResponse(CravingLog c, String msg) {
        return new CravingResponse(
                c.getId(), c.getInitialIntensity(), c.getPostTimerIntensity(),
                c.getTriggerType(), c.getContextNotes(), c.getTimerDurationSeconds(),
                c.getGroundingUsed(), c.getReplacementActivity(), c.isCravingPassed(),
                c.getRoundNumber(), c.getOccurredAt(), msg);
    }
}
