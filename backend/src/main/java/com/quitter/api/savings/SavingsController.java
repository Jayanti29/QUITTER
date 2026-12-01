package com.quitter.api.savings;

import com.quitter.api.common.ResourceNotFoundException;
import com.quitter.api.smoking.*;
import com.quitter.api.user.AppUser;
import com.quitter.api.user.CurrentUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/savings")
public class SavingsController {

    public record GoalRequest(@NotBlank String title, @Positive double targetAmount, String rewardDescription) {}

    public record GoalResponse(
            Long id,
            String title,
            double targetAmount,
            String rewardDescription,
            boolean unlocked,
            boolean redeemed,
            double progressPercent
    ) {}

    public record SavingsSummaryResponse(
            String currencySymbol,
            double dailySavings,
            double weeklySavings,
            double monthlySavings,
            double totalEstimatedSavings,
            double redeemedAmount,
            double availableRewardBalance,
            int totalCigarettesAvoided,
            double projectedAnnualSpendAtBaseline,
            List<GoalResponse> goals
    ) {}

    public record ExpenseCalculationResponse(
            int dailyCigarettes,
            double pricePerCigarette,
            double dailyCost,
            double weeklyCost,
            double monthlyCost,
            double yearlyCost
    ) {}

    private final CurrentUserService currentUserService;
    private final SmokingBaselineRepository baselineRepository;
    private final SmokingLogRepository logRepository;
    private final SmokingCalculationService calculationService;
    private final SavingsGoalRepository goalRepository;

    public SavingsController(
            CurrentUserService currentUserService,
            SmokingBaselineRepository baselineRepository,
            SmokingLogRepository logRepository,
            SmokingCalculationService calculationService,
            SavingsGoalRepository goalRepository) {
        this.currentUserService = currentUserService;
        this.baselineRepository = baselineRepository;
        this.logRepository = logRepository;
        this.calculationService = calculationService;
        this.goalRepository = goalRepository;
    }

    @GetMapping("/summary")
    public SavingsSummaryResponse getSummary(Authentication authentication) {
        AppUser user = currentUserService.requireUser(authentication);
        SmokingBaseline baseline = baselineRepository.findFirstByUserAndActiveTrueOrderByEffectiveFromDesc(user)
                .orElseGet(() -> {
                    SmokingBaseline b = new SmokingBaseline();
                    b.setUser(user);
                    return b;
                });

        List<SmokingLog> logs = logRepository.findByUserOrderByLogDateDescEventTimeDesc(user);
        List<SmokingCalculationService.DailySummary> daily = calculationService.summarizeByDate(logs, baseline);

        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(6);
        LocalDate monthAgo = today.minusDays(29);

        double todaySaved = 0;
        double weekSaved = 0;
        double monthSaved = 0;
        double totalSaved = 0;
        int totalAvoided = 0;

        for (SmokingCalculationService.DailySummary ds : daily) {
            totalSaved += ds.estimatedMoneySaved();
            totalAvoided += ds.cigarettesAvoided();
            if (ds.date().equals(today)) {
                todaySaved = ds.estimatedMoneySaved();
            }
            if (!ds.date().isBefore(weekAgo) && !ds.date().isAfter(today)) {
                weekSaved += ds.estimatedMoneySaved();
            }
            if (!ds.date().isBefore(monthAgo) && !ds.date().isAfter(today)) {
                monthSaved += ds.estimatedMoneySaved();
            }
        }

        List<SavingsGoal> goals = goalRepository.findByUserOrderByCreatedAtDesc(user);
        double redeemedAmount = goals.stream().filter(SavingsGoal::isRedeemed).mapToDouble(SavingsGoal::getTargetAmount).sum();
        double availableBalance = Math.max(0.0, totalSaved - redeemedAmount);

        double finalTotalSaved = round(totalSaved);
        List<GoalResponse> goalResponses = goals.stream()
                .map(g -> toGoalResponse(g, finalTotalSaved))
                .toList();

        double projectedAnnual = round(baseline.getDailyCigarettes() * baseline.getPricePerCigarette() * 365.0);

        return new SavingsSummaryResponse(
                baseline.getCurrencySymbol(),
                round(todaySaved),
                round(weekSaved),
                round(monthSaved),
                finalTotalSaved,
                round(redeemedAmount),
                round(availableBalance),
                totalAvoided,
                projectedAnnual,
                goalResponses
        );
    }

    @PostMapping("/goals")
    @Transactional
    public GoalResponse createGoal(Authentication authentication, @Valid @RequestBody GoalRequest req) {
        AppUser user = currentUserService.requireUser(authentication);
        SavingsGoal goal = new SavingsGoal();
        goal.setUser(user);
        goal.setTitle(req.title().trim());
        goal.setTargetAmount(req.targetAmount());
        goal.setRewardDescription(req.rewardDescription());
        goal = goalRepository.save(goal);
        double totalSaved = getSummary(authentication).totalEstimatedSavings();
        return toGoalResponse(goal, totalSaved);
    }

    @PostMapping("/goals/{id}/redeem")
    @Transactional
    public GoalResponse redeemGoal(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        SavingsGoal goal = goalRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
        double totalSaved = getSummary(authentication).totalEstimatedSavings();
        if (totalSaved < goal.getTargetAmount()) {
            throw new IllegalArgumentException("Keep going! You need a bit more saved before redeeming this reward.");
        }
        goal.setRedeemed(true);
        goal.setRedeemedAt(Instant.now());
        goal = goalRepository.save(goal);
        return toGoalResponse(goal, totalSaved);
    }

    @DeleteMapping("/goals/{id}")
    @Transactional
    public void deleteGoal(Authentication authentication, @PathVariable Long id) {
        AppUser user = currentUserService.requireUser(authentication);
        SavingsGoal goal = goalRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found."));
        goalRepository.delete(goal);
    }

    @GetMapping("/calculator")
    public ExpenseCalculationResponse calculateExpense(
            @RequestParam int dailyCigarettes,
            @RequestParam double pricePerCigarette) {
        int safeCigs = Math.max(0, dailyCigarettes);
        double safePrice = Math.max(0.0, pricePerCigarette);
        double daily = round(safeCigs * safePrice);
        return new ExpenseCalculationResponse(
                safeCigs,
                safePrice,
                daily,
                round(daily * 7.0),
                round(daily * 30.0),
                round(daily * 365.0)
        );
    }

    private GoalResponse toGoalResponse(SavingsGoal g, double totalSaved) {
        double pct = g.getTargetAmount() > 0 ? Math.min(100.0, round((totalSaved / g.getTargetAmount()) * 100.0)) : 100.0;
        return new GoalResponse(
                g.getId(),
                g.getTitle(),
                g.getTargetAmount(),
                g.getRewardDescription(),
                totalSaved >= g.getTargetAmount(),
                g.isRedeemed(),
                pct
        );
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
