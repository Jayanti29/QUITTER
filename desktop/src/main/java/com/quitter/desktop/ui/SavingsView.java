package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/**
 * Savings Tracker, Cigarette Expense Calculator, and Personal Reward Shop.
 */
public class SavingsView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);

    private final Label dailyLbl = new Label("₹0");
    private final Label weeklyLbl = new Label("₹0");
    private final Label monthlyLbl = new Label("₹0");
    private final Label totalLbl = new Label("₹0");
    private final Label balanceNoteLbl = new Label();

    private final TextField calcCigsField = new TextField();
    private final TextField calcPriceField = new TextField();
    private final Label calcResultLbl = new Label();

    private final TextField goalTitleField = new TextField();
    private final TextField goalAmountField = new TextField();
    private final TextField goalDescField = new TextField();
    private final VBox goalsBox = new VBox(10);
    private final Label statusLabel = new Label();

    public SavingsView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("My Savings & Reward Shop");
        title.getStyleClass().add("section-title");
        balanceNoteLbl.getStyleClass().add("muted-label");
        balanceNoteLbl.setWrapText(true);

        FlowPane cardsRow = new FlowPane(12, 12,
                metricCard("Today", dailyLbl),
                metricCard("This Week", weeklyLbl),
                metricCard("This Month", monthlyLbl),
                metricCard("Total Estimated", totalLbl)
        );

        // Cigarette Expense Calculator
        VBox calcCard = new VBox(10);
        calcCard.getStyleClass().add("card-lavender");
        Label cTitle = new Label("Cigarette Expense Calculator");
        cTitle.getStyleClass().add("card-title");
        Button calcBtn = new Button("Calculate Cost");
        calcBtn.getStyleClass().add("secondary-btn");
        calcBtn.setOnAction(e -> runCalculator());
        calcCigsField.setPrefWidth(80);
        calcCigsField.setPromptText("Cigs");
        calcPriceField.setPrefWidth(80);
        calcPriceField.setPromptText("₹");
        FlowPane calcRow = new FlowPane(10, 8,
                new Label("Cigs/day:"), calcCigsField,
                new Label("Price/cig (₹):"), calcPriceField,
                calcBtn);
        calcRow.setAlignment(Pos.CENTER_LEFT);
        calcResultLbl.getStyleClass().add("muted-label");
        calcResultLbl.setWrapText(true);
        calcCard.getChildren().addAll(cTitle, calcRow, calcResultLbl);

        // Reward Shop / Goals
        VBox goalForm = new VBox(10);
        goalForm.getStyleClass().add("card");
        Label gTitle = new Label("Personal Savings Goals & Rewards");
        gTitle.getStyleClass().add("card-title");
        goalTitleField.setPromptText("Reward title (e.g. Skincare set, Books, Coffee treat)");
        goalTitleField.setPrefWidth(230);
        goalAmountField.setPromptText("Target ₹");
        goalAmountField.setPrefWidth(110);
        goalDescField.setPromptText("Why this reward excites you");
        goalDescField.setPrefWidth(220);
        Button addGoalBtn = new Button("Add Goal");
        addGoalBtn.getStyleClass().add("primary-btn");
        addGoalBtn.setOnAction(e -> addGoal());
        FlowPane gRow = new FlowPane(10, 8, goalTitleField, goalAmountField, goalDescField, addGoalBtn);
        gRow.setAlignment(Pos.CENTER_LEFT);

        goalForm.getChildren().addAll(gTitle, gRow, statusLabel, goalsBox);

        rootBox.getChildren().addAll(title, balanceNoteLbl, cardsRow, calcCard, goalForm);
    }

    private VBox metricCard(String label, Label valueLabel) {
        VBox card = new VBox(4);
        card.getStyleClass().add("card");
        card.setPrefWidth(190);
        card.setMinWidth(160);
        Label t = new Label(label);
        t.getStyleClass().add("stat-label");
        valueLabel.getStyleClass().add("stat-value");
        card.getChildren().addAll(t, valueLabel);
        return card;
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                SavingsSummaryResponse s = apiClient.getSavingsSummary();
                Platform.runLater(() -> {
                    String cur = s.currencySymbol();
                    dailyLbl.setText(cur + fmt(s.dailySavings()));
                    weeklyLbl.setText(cur + fmt(s.weeklySavings()));
                    monthlyLbl.setText(cur + fmt(s.monthlySavings()));
                    totalLbl.setText(cur + fmt(s.totalEstimatedSavings()));
                    balanceNoteLbl.setText(String.format(
                            "Estimated from baseline consumption · Available reward balance: %s%s · Projected annual baseline spend: %s%s",
                            cur, fmt(s.availableRewardBalance()), cur, fmt(s.projectedAnnualSpendAtBaseline())));
                    renderGoals(s);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void renderGoals(SavingsSummaryResponse s) {
        goalsBox.getChildren().clear();
        if (s.goals().isEmpty()) {
            Label empty = new Label("Add a personal reward goal to turn avoided cigarettes into treats!");
            empty.getStyleClass().add("muted-label");
            goalsBox.getChildren().add(empty);
            return;
        }
        for (GoalResponse g : s.goals()) {
            VBox card = new VBox(6);
            card.getStyleClass().add("list-item-card-pink");

            Label name = new Label(String.format("%s · Target %s%.0f (%.0f%%)", g.title(), s.currencySymbol(), g.targetAmount(), g.progressPercent()));
            name.setStyle("-fx-font-weight: bold;");

            ProgressBar pb = new ProgressBar(g.progressPercent() / 100.0);
            pb.setMaxWidth(Double.MAX_VALUE);

            Button redeemBtn = new Button(g.redeemed() ? "Redeemed 🌸" : (g.unlocked() ? "Redeem Reward!" : "Locked"));
            redeemBtn.getStyleClass().add(g.redeemed() ? "success-btn" : "primary-btn");
            redeemBtn.setDisable(!g.unlocked() || g.redeemed());
            redeemBtn.setOnAction(e -> Thread.startVirtualThread(() -> {
                try {
                    apiClient.redeemSavingsGoal(g.id());
                    Platform.runLater(this::refresh);
                } catch (Exception ex) {
                    Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
                }
            }));

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("secondary-btn");
            delBtn.setOnAction(e -> Thread.startVirtualThread(() -> {
                apiClient.deleteSavingsGoal(g.id());
                Platform.runLater(this::refresh);
            }));

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox row = new HBox(10, name, sp, redeemBtn, delBtn);
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().addAll(row, pb);
            goalsBox.getChildren().add(card);
        }
    }

    private void runCalculator() {
        int cigs = Integer.parseInt(calcCigsField.getText().trim());
        double price = Double.parseDouble(calcPriceField.getText().trim());
        Thread.startVirtualThread(() -> {
            try {
                ExpenseCalculationResponse res = apiClient.calculateExpense(cigs, price);
                Platform.runLater(() -> calcResultLbl.setText(String.format(
                        "At %d/day × ₹%.0f: Daily ₹%.0f · Weekly ₹%.0f · Monthly ₹%.0f · Yearly ₹%.0f",
                        res.dailyCigarettes(), res.pricePerCigarette(),
                        res.dailyCost(), res.weeklyCost(), res.monthlyCost(), res.yearlyCost())));
            } catch (Exception ex) {
                Platform.runLater(() -> calcResultLbl.setText(ex.getMessage()));
            }
        });
    }

    private void addGoal() {
        if (goalTitleField.getText().isBlank() || goalAmountField.getText().isBlank()) return;
        String title = goalTitleField.getText().trim();
        double amount = Double.parseDouble(goalAmountField.getText().trim());
        String desc = goalDescField.getText().trim();
        Thread.startVirtualThread(() -> {
            try {
                apiClient.createSavingsGoal(new GoalRequest(title, amount, desc));
                Platform.runLater(() -> {
                    goalTitleField.clear();
                    goalAmountField.clear();
                    goalDescField.clear();
                    statusLabel.setText("Goal added!");
                    refresh();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private String fmt(double val) {
        return String.format("%.0f", val);
    }
}
