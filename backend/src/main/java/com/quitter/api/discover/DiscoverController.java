package com.quitter.api.discover;

import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/discover")
public class DiscoverController {

    public record ActivityRecommendation(
            String category,
            String title,
            String description,
            int timeMinutes,
            String approximateCost,
            String difficulty,
            String whyRecommended,
            String externalResourceUrl
    ) {}

    public record DailyDiscoverBundle(
            ActivityRecommendation newHobby,
            ActivityRecommendation bookRecommendation,
            ActivityRecommendation physicalActivity,
            ActivityRecommendation creativeChallenge,
            ActivityRecommendation learningChallenge,
            ActivityRecommendation socialOrOutdoor
    ) {}

    private static final List<ActivityRecommendation> CATALOG = List.of(
            new ActivityRecommendation("Creative Challenge", "5-Frame Pastel Photo Walk", "Take 5 aesthetic photos of light, shadows, or flowers around your campus or street.", 15, "Free", "Easy", "Matches Creative / Aesthetic / Photography interests", ""),
            new ActivityRecommendation("Creative Challenge", "Canva Moodboard Mini-Poster", "Design a calm wallpaper or vision board for your next milestone.", 20, "Free", "Easy", "Matches Creative & Aesthetic organisation traits", "https://www.canva.com/"),
            new ActivityRecommendation("Learning Challenge", "20-Minute Coding Kata", "Solve one focused algorithmic or UI puzzle without switching tabs.", 20, "Free", "Medium", "Matches Ambitious / Coding / Curious profile", ""),
            new ActivityRecommendation("Learning Challenge", "Mini Science Documentary Break", "Watch one short science or technology explainer over herbal tea.", 15, "Free", "Easy", "Matches Curious & Love Learning traits", ""),
            new ActivityRecommendation("New Hobby", "Mindful Sketching & Doodling", "Sketch one everyday object on paper for 10 minutes to keep hands busy.", 10, "Free", "Easy", "Great hand-occupation alternative to smoking", ""),
            new ActivityRecommendation("New Hobby", "Scrapbook / Habit Bullet Spread", "Set up a neat pastel weekly tracker page in a notebook.", 15, "Low (₹0–₹100)", "Easy", "Matches Aesthetic & Organised traits", ""),
            new ActivityRecommendation("Physical Activity", "Brisk 10-Minute Fresh-Air Walk", "Walk outdoors without your phone in hand and notice 5 things around you.", 10, "Free", "Easy", "Clears post-meal or study cravings rapidly", ""),
            new ActivityRecommendation("Physical Activity", "Gentle Neck & Shoulder Reset Yoga", "Five gentle stretches to release desk tension.", 10, "Free", "Easy", "Great for anxious or stressed moments", ""),
            new ActivityRecommendation("Social / Outdoor", "Tea Walk With a Friend", "Invite a friend for lemon tea or a walk instead of a smoke break.", 15, "₹20–₹50", "Easy", "Matches Social & Supportive connection goals", ""),
            new ActivityRecommendation("Social / Outdoor", "Solo Sunset Park Visit", "Sit outdoors at a park or terrace with your favourite playlist.", 20, "Free", "Easy", "Matches Introverted & Independent peace", ""),
            new ActivityRecommendation("Book Recommendation", "Allen Carr's Easy Way to Stop Smoking", "A dedicated book about understanding and breaking smoking dependence.", 20, "₹300–₹450", "Easy", "Evidence-aligned mindset support for quitting", "https://www.allencarr.com/"),
            new ActivityRecommendation("Book Recommendation", "Atomic Habits by James Clear", "Build small daily routines that gradually replace smoking cues.", 20, "₹350–₹550", "Easy", "Matches habit building & self-growth goals", "https://jamesclear.com/atomic-habits")
    );

    private final CurrentUserService currentUserService;

    public DiscoverController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/daily")
    public DailyDiscoverBundle getDaily(
            Authentication authentication,
            @RequestParam(required = false, defaultValue = "30") int maxMinutes,
            @RequestParam(required = false, defaultValue = "MEDIUM") String energy) {
        AppUser user = currentUserService.requireUser(authentication);
        String profileText = ((user.getPersonalityTraits() == null ? "" : user.getPersonalityTraits()) + " "
                + (user.getInterests() == null ? "" : user.getInterests())).toLowerCase();

        List<ActivityRecommendation> filtered = CATALOG.stream()
                .filter(a -> a.timeMinutes() <= Math.max(10, maxMinutes))
                .toList();
        if (filtered.isEmpty()) filtered = CATALOG;

        return new DailyDiscoverBundle(
                pickBest("New Hobby", filtered, profileText),
                pickBest("Book Recommendation", filtered, profileText),
                pickBest("Physical Activity", filtered, profileText),
                pickBest("Creative Challenge", filtered, profileText),
                pickBest("Learning Challenge", filtered, profileText),
                pickBest("Social / Outdoor", filtered, profileText)
        );
    }

    @GetMapping("/surprise")
    public ActivityRecommendation surpriseMe(
            Authentication authentication,
            @RequestParam(required = false, defaultValue = "30") int maxMinutes) {
        currentUserService.requireUser(authentication);
        List<ActivityRecommendation> pool = CATALOG.stream()
                .filter(a -> a.timeMinutes() <= Math.max(10, maxMinutes))
                .toList();
        if (pool.isEmpty()) pool = CATALOG;
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private ActivityRecommendation pickBest(String category, List<ActivityRecommendation> pool, String profileText) {
        List<ActivityRecommendation> matches = pool.stream()
                .filter(a -> a.category().equalsIgnoreCase(category))
                .toList();
        if (matches.isEmpty()) {
            matches = CATALOG.stream().filter(a -> a.category().equalsIgnoreCase(category)).toList();
        }
        return matches.stream()
                .max(Comparator.comparingInt(a -> scoreMatch(a, profileText)))
                .orElse(CATALOG.getFirst());
    }

    private int scoreMatch(ActivityRecommendation rec, String profileText) {
        int score = 0;
        for (String kw : List.of("creative", "coding", "photo", "read", "social", "introvert", "aesthetic", "curious")) {
            if (profileText.contains(kw) && (rec.whyRecommended().toLowerCase().contains(kw) || rec.title().toLowerCase().contains(kw))) {
                score += 2;
            }
        }
        return score;
    }
}
