package com.quitter.desktop.ui;

import com.quitter.desktop.service.QuitterApiClient;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;

/**
 * Complete 12-item Sidebar Application Shell (Phases 1–5).
 */
public class MainShellView extends BorderPane {

    private final StackPane contentPane = new StackPane();

    private final DashboardView dashboardView;
    private final SmokingTrackerView trackerView;
    private final LumiChatView lumiView;
    private final TimetableView timetableView;
    private final JournalView journalView;
    private final DiscoverView discoverView;
    private final FitnessYogaView fitnessView;
    private final NutritionView nutritionView;
    private final SavingsView savingsView;
    private final AchievementsView achievementsView;
    private final AnalyticsView analyticsView;
    private final ProfileSettingsView settingsView;

    private final Button homeBtn = navButton("🏠  Home");
    private final Button trackerBtn = navButton("🌿  Smoking Tracker");
    private final Button lumiBtn = navButton("✨  Talk to Lumi");
    private final Button timetableBtn = navButton("📅  My Timetable");
    private final Button journalBtn = navButton("📓  My Journal");
    private final Button discoverBtn = navButton("🎨  Discover Yourself");
    private final Button fitnessBtn = navButton("🧘  Fitness & Yoga");
    private final Button nutritionBtn = navButton("🍋  Nutrition");
    private final Button savingsBtn = navButton("💰  My Savings");
    private final Button achievementsBtn = navButton("🏆  Achievements");
    private final Button analyticsBtn = navButton("📊  Analytics");
    private final Button settingsBtn = navButton("⚙️  Settings");

    public MainShellView(
            QuitterApiClient apiClient,
            String userName,
            boolean darkMode,
            Consumer<Boolean> onDarkModeChanged,
            Runnable onSignedOut) {

        VBox sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(245);

        Label brand = new Label("quitter 🌸");
        brand.getStyleClass().add("brand-title");
        Label subtitle = new Label("Hi, " + userName);
        subtitle.getStyleClass().add("brand-subtitle");

        Button emergencyBtn = new Button("🆘  I WANT TO SMOKE");
        emergencyBtn.getStyleClass().add("primary-btn");
        emergencyBtn.setMaxWidth(Double.MAX_VALUE);

        Button helpBtn = new Button("💛  Get Professional Help");
        helpBtn.getStyleClass().add("secondary-btn");
        helpBtn.setMaxWidth(Double.MAX_VALUE);
        helpBtn.setOnAction(e -> SupportHelpDialog.show(apiClient, darkMode));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(
                brand, subtitle,
                new Region() {{ setPrefHeight(4); }},
                emergencyBtn,
                new Region() {{ setPrefHeight(6); }},
                homeBtn, trackerBtn, lumiBtn, timetableBtn, journalBtn,
                discoverBtn, fitnessBtn, nutritionBtn, savingsBtn, achievementsBtn, analyticsBtn, settingsBtn,
                spacer, helpBtn
        );

        dashboardView = new DashboardView(apiClient, this::showTracker, this::showTimetable, () -> SupportHelpDialog.show(apiClient, darkMode));
        emergencyBtn.setOnAction(e -> EmergencyCravingDialog.show(
                apiClient, darkMode, this::showLumi, () -> dashboardView.refresh()));
        lumiView = new LumiChatView(apiClient);
        timetableView = new TimetableView(apiClient);
        journalView = new JournalView(apiClient);
        discoverView = new DiscoverView(apiClient);
        fitnessView = new FitnessYogaView(apiClient, () -> dashboardView.refresh());
        nutritionView = new NutritionView(apiClient, () -> dashboardView.refresh());
        savingsView = new SavingsView(apiClient);
        achievementsView = new AchievementsView(apiClient);
        analyticsView = new AnalyticsView(apiClient);
        trackerView = new SmokingTrackerView(apiClient, () -> {
            dashboardView.refresh();
            savingsView.refresh();
            achievementsView.refresh();
            analyticsView.refresh();
        });
        settingsView = new ProfileSettingsView(apiClient, onDarkModeChanged, onSignedOut);

        homeBtn.setOnAction(e -> showHome());
        trackerBtn.setOnAction(e -> showTracker());
        lumiBtn.setOnAction(e -> showLumi());
        timetableBtn.setOnAction(e -> showTimetable());
        journalBtn.setOnAction(e -> showJournal());
        discoverBtn.setOnAction(e -> showDiscover());
        fitnessBtn.setOnAction(e -> showFitness());
        nutritionBtn.setOnAction(e -> showNutrition());
        savingsBtn.setOnAction(e -> showSavings());
        achievementsBtn.setOnAction(e -> showAchievements());
        analyticsBtn.setOnAction(e -> showAnalytics());
        settingsBtn.setOnAction(e -> showSettings());

        setLeft(sidebar);
        setCenter(contentPane);
        showHome();
    }

    private Button navButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-btn");
        btn.setMaxWidth(Double.MAX_VALUE);
        return btn;
    }

    private void setActive(Button active) {
        for (Button b : List.of(homeBtn, trackerBtn, lumiBtn, timetableBtn, journalBtn,
                discoverBtn, fitnessBtn, nutritionBtn, savingsBtn, achievementsBtn, analyticsBtn, settingsBtn)) {
            b.getStyleClass().remove("nav-btn-active");
            if (!b.getStyleClass().contains("nav-btn")) b.getStyleClass().add("nav-btn");
        }
        active.getStyleClass().add("nav-btn-active");
    }

    private void showHome() { setActive(homeBtn); dashboardView.refresh(); contentPane.getChildren().setAll(dashboardView); }
    private void showTracker() { setActive(trackerBtn); trackerView.refresh(); contentPane.getChildren().setAll(trackerView); }
    private void showLumi() { setActive(lumiBtn); lumiView.refresh(); contentPane.getChildren().setAll(lumiView); }
    private void showTimetable() { setActive(timetableBtn); timetableView.refresh(); contentPane.getChildren().setAll(timetableView); }
    private void showJournal() { setActive(journalBtn); journalView.refresh(); contentPane.getChildren().setAll(journalView); }
    private void showDiscover() { setActive(discoverBtn); discoverView.refresh(); contentPane.getChildren().setAll(discoverView); }
    private void showFitness() { setActive(fitnessBtn); fitnessView.refresh(); contentPane.getChildren().setAll(fitnessView); }
    private void showNutrition() { setActive(nutritionBtn); nutritionView.refresh(); contentPane.getChildren().setAll(nutritionView); }
    private void showSavings() { setActive(savingsBtn); savingsView.refresh(); contentPane.getChildren().setAll(savingsView); }
    private void showAchievements() { setActive(achievementsBtn); achievementsView.refresh(); contentPane.getChildren().setAll(achievementsView); }
    private void showAnalytics() { setActive(analyticsBtn); analyticsView.refresh(); contentPane.getChildren().setAll(analyticsView); }
    private void showSettings() { setActive(settingsBtn); settingsView.loadProfile(); contentPane.getChildren().setAll(settingsView); }
}
