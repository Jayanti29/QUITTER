package com.quitter.desktop.ui;

import com.quitter.desktop.service.QuitterApiClient;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;

/**
 * Main authenticated application shell with sidebar navigation.
 */
public class MainShellView extends BorderPane {

    private final QuitterApiClient apiClient;
    private final boolean darkMode;
    private final StackPane contentPane = new StackPane();

    private DashboardView dashboardView;
    private SmokingTrackerView trackerView;
    private ProfileSettingsView settingsView;

    private Button homeBtn;
    private Button trackerBtn;
    private Button settingsBtn;

    public MainShellView(
            QuitterApiClient apiClient,
            String userName,
            boolean darkMode,
            Consumer<Boolean> onDarkModeChanged,
            Runnable onSignedOut) {
        this.apiClient = apiClient;
        this.darkMode = darkMode;

        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(235);

        Label brand = new Label("quitter 🌸");
        brand.getStyleClass().add("brand-title");
        Label subtitle = new Label("Hi, " + userName + " · Phase 1");
        subtitle.getStyleClass().add("brand-subtitle");

        homeBtn = navButton("🏠  Home");
        trackerBtn = navButton("🌿  Smoking Tracker");
        settingsBtn = navButton("⚙️  Profile & Settings");

        Button helpBtn = new Button("💛  Get Professional Help");
        helpBtn.getStyleClass().add("primary-btn");
        helpBtn.setMaxWidth(Double.MAX_VALUE);
        helpBtn.setOnAction(e -> SupportHelpDialog.show(apiClient, this.darkMode));

        Label upcomingLabel = new Label("Coming in Phases 2–5:\nTimetable · Talk to Lumi · Journal · Discover Yourself · Fitness · Nutrition · Savings · Analytics");
        upcomingLabel.setWrapText(true);
        upcomingLabel.getStyleClass().add("muted-label");
        upcomingLabel.setStyle("-fx-font-size: 11px; -fx-padding: 12 6 0 6;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(
                brand, subtitle, new Region() {{ setPrefHeight(12); }},
                homeBtn, trackerBtn, settingsBtn,
                spacer, upcomingLabel, helpBtn
        );

        dashboardView = new DashboardView(apiClient, this::showTracker, () -> SupportHelpDialog.show(apiClient, this.darkMode));
        trackerView = new SmokingTrackerView(apiClient, () -> dashboardView.refresh());
        settingsView = new ProfileSettingsView(apiClient, onDarkModeChanged, onSignedOut);

        homeBtn.setOnAction(e -> showHome());
        trackerBtn.setOnAction(e -> showTracker());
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
        for (Button b : List.of(homeBtn, trackerBtn, settingsBtn)) {
            b.getStyleClass().remove("nav-btn-active");
            if (!b.getStyleClass().contains("nav-btn")) b.getStyleClass().add("nav-btn");
        }
        active.getStyleClass().add("nav-btn-active");
    }

    private void showHome() {
        setActive(homeBtn);
        dashboardView.refresh();
        contentPane.getChildren().setAll(dashboardView);
    }

    private void showTracker() {
        setActive(trackerBtn);
        trackerView.refresh();
        contentPane.getChildren().setAll(trackerView);
    }

    private void showSettings() {
        setActive(settingsBtn);
        settingsView.loadProfile();
        contentPane.getChildren().setAll(settingsView);
    }
}
