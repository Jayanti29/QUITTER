package com.quitter.api.nutrition;

import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/nutrition")
public class NutritionController {

    public record HydrationRequest(@Min(1) int glasses, String drinkName) {}

    public record NutritionItem(String category, String title, String benefit, String details) {}

    public record NutritionOverview(
            int glassesToday,
            int millilitersToday,
            int dailyTargetGlasses,
            String medicalClarification,
            List<NutritionItem> healthyDrinks,
            List<NutritionItem> balancedMeals,
            List<String> simpleGroceryList
    ) {}

    private final CurrentUserService currentUserService;
    private final HydrationLogRepository hydrationRepository;

    public NutritionController(CurrentUserService currentUserService, HydrationLogRepository hydrationRepository) {
        this.currentUserService = currentUserService;
        this.hydrationRepository = hydrationRepository;
    }

    @GetMapping("/overview")
    public NutritionOverview getOverview(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        List<HydrationLog> todayLogs = hydrationRepository.findByUserAndLogDate(user, LocalDate.now());
        int glasses = todayLogs.stream().mapToInt(HydrationLog::getGlasses).sum();
        int ml = todayLogs.stream().mapToInt(HydrationLog::getMilliliters).sum();

        return new NutritionOverview(
                glasses,
                ml,
                8,
                "Important note: No drink, juice, or food flushes nicotine out or detoxifies lungs. Your body handles nicotine metabolism and recovery naturally after quitting — staying hydrated and eating balanced meals simply keeps you nourished and energized.",
                List.of(
                        new NutritionItem("Hydration", "Lemon Mint Water", "Refreshing hydration", "Water with fresh lemon juice, mint leaves, and a pinch of black salt."),
                        new NutritionItem("Hydration", "Cucumber Infused Water", "Light & cooling", "Sliced cucumber + lemon in chilled water to keep handy during study."),
                        new NutritionItem("Hydration", "Fresh Watermelon Drink", "Refreshing hydration", "Blended watermelon with mint — no added sugar needed.")
                ),
                List.of(
                        new NutritionItem("Fruit Bowl", "Seasonal Fruit Bowl", "Vitamin-rich food", "Papaya, apple, pomegranate, and guava for natural fibre and micronutrients."),
                        new NutritionItem("Balanced Indian Meal", "Dal, Roti, Sabzi & Curd", "Protein & fibre", "Moong/toor dal, 2 phulkas, seasonal green sabzi, cucumber salad, and plain dahi."),
                        new NutritionItem("Balanced Indian Meal", "Paneer / Sprouts Poha or Besan Chilla", "Steady energy", "Protein-rich breakfast to prevent blood-sugar dips that trigger cravings.")
                ),
                List.of(
                        "Lemons, fresh mint, cucumbers, watermelon",
                        "Apples, guavas, oranges, pomegranate",
                        "Moong dal, chana, paneer, curd/yogurt",
                        "Spinach, carrots, bell peppers, tomatoes",
                        "Oats, poha, besan, whole wheat atta"
                )
        );
    }

    @PostMapping("/hydration")
    @Transactional
    public NutritionOverview logHydration(Authentication authentication, @Valid @RequestBody HydrationRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        HydrationLog log = new HydrationLog();
        log.setUser(user);
        log.setLogDate(LocalDate.now());
        log.setGlasses(req.glasses());
        log.setMilliliters(req.glasses() * 250);
        log.setDrinkName(req.drinkName() != null && !req.drinkName().isBlank() ? req.drinkName().trim() : "Water");
        hydrationRepository.save(log);
        return getOverview(authentication);
    }
}
