package com.quitter.api.ai;

import com.quitter.api.user.AppUser;
import com.quitter.api.user.AppUserRepository;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/lumi")
public class LumiController {

    public record MoodCheckInRequest(@NotBlank String mood) {}
    public record LumiReply(String mood, String message) {}

    private final CurrentUserService currentUserService;
    private final AppUserRepository userRepository;
    private final LumiAiService lumiAiService;

    public LumiController(
            CurrentUserService currentUserService,
            AppUserRepository userRepository,
            LumiAiService lumiAiService) {
        this.currentUserService = currentUserService;
        this.userRepository = userRepository;
        this.lumiAiService = lumiAiService;
    }

    @PostMapping("/mood-checkin")
    public LumiReply moodCheckIn(Authentication authentication, @Valid @RequestBody MoodCheckInRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        user.setLatestMood(req.mood().trim());
        userRepository.save(user);
        String reply = lumiAiService.generateMoodCheckInReply(user, req.mood());
        return new LumiReply(user.getLatestMood(), reply);
    }
}
