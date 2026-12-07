package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.NutritionItem;
import com.quitter.desktop.model.ApiModels.NutritionOverview;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/**
 * Nutrition & Hydration module (Balanced Indian meals, healthy hydration drinks, grocery list, evidence-based guidance).
 */
public class NutritionView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Runnable onHydrationLogged;
    private final VBox rootBox = new VBox(18);
    private final Label waterProgressLbl = new Label("0 / 8 glasses today");
    private final ProgressBar waterBar = new ProgressBar(0.0);
    private final Label noteLabel = new Label();
    private final FlowPane drinksPane = new FlowPane(12, 12);
    private final FlowPane mealsPane = new FlowPane(12, 12);
    private final VBox groceryBox = new VBox(4);

    public NutritionView(QuitterApiClient apiClient, Runnable onHydrationLogged) {
        this.apiClient = apiClient;
        this.onHydrationLogged = onHydrationLogged;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Nutrition & Hydration");
        title.getStyleClass().add("section-title");

        noteLabel.getStyleClass().add("card-lavender");
        noteLabel.setWrapText(true);

        VBox waterCard = new VBox(10);
        waterCard.getStyleClass().add("card-pink");
        Label wTitle = new Label("Daily Hydration Tracker");
        wTitle.getStyleClass().add("card-title");
        waterBar.setMaxWidth(Double.MAX_VALUE);

        FlowPane quickDrinks = new FlowPane(10, 8);
        for (String drink : java.util.List.of("Plain Water", "Lemon Mint Water", "Cucumber Water", "Watermelon Drink")) {
            Button btn = new Button("+1 Glass " + drink);
            btn.getStyleClass().add("secondary-btn");
            btn.setOnAction(e -> logDrink(drink));
            quickDrinks.getChildren().add(btn);
        }
        waterCard.getChildren().addAll(wTitle, waterProgressLbl, waterBar, quickDrinks);

        Label drinksTitle = new Label("Refreshing Hydrating Drinks");
        drinksTitle.getStyleClass().add("card-title");
        Label mealsTitle = new Label("Balanced Indian Meals & Fruit Options");
        mealsTitle.getStyleClass().add("card-title");

        TitledPane groceryPane = new TitledPane("Simple Grocery List", groceryBox);
        groceryPane.setExpanded(false);

        TitledPane ideasPane = new TitledPane("Hydrating Drinks & Balanced Indian Meals",
                new VBox(12, drinksTitle, drinksPane, mealsTitle, mealsPane));
        ideasPane.setExpanded(false);

        rootBox.getChildren().addAll(title, waterCard, ideasPane, groceryPane, noteLabel);
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                NutritionOverview n = apiClient.getNutritionOverview();
                Platform.runLater(() -> apply(n));
            } catch (Exception ignored) {}
        });
    }

    private void apply(NutritionOverview n) {
        noteLabel.setText(n.medicalClarification());
        waterProgressLbl.setText(String.format("%d / %d glasses today (%d ml)", n.glassesToday(), n.dailyTargetGlasses(), n.millilitersToday()));
        waterBar.setProgress(Math.min(1.0, (double) n.glassesToday() / Math.max(1, n.dailyTargetGlasses())));

        drinksPane.getChildren().clear();
        for (NutritionItem item : n.healthyDrinks()) drinksPane.getChildren().add(infoCard(item));
        mealsPane.getChildren().clear();
        for (NutritionItem item : n.balancedMeals()) mealsPane.getChildren().add(infoCard(item));

        groceryBox.getChildren().clear();
        for (String g : n.simpleGroceryList()) {
            groceryBox.getChildren().add(new Label("• " + g));
        }
    }

    private VBox infoCard(NutritionItem item) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        card.setPrefWidth(275);
        Label cat = new Label(item.category() + " · " + item.benefit());
        cat.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #D88FB6;");
        Label t = new Label(item.title());
        t.getStyleClass().add("card-title");
        Label d = new Label(item.details());
        d.setWrapText(true);
        d.getStyleClass().add("muted-label");
        card.getChildren().addAll(cat, t, d);
        return card;
    }

    private void logDrink(String drink) {
        Thread.startVirtualThread(() -> {
            try {
                NutritionOverview n = apiClient.logHydration(1, drink);
                Platform.runLater(() -> {
                    apply(n);
                    onHydrationLogged.run();
                });
            } catch (Exception ignored) {}
        });
    }
}
