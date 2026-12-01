package com.quitter.desktop.ui;

import com.quitter.desktop.service.QuitterApiClient;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.List;
import java.util.function.Consumer;

/**
 * Main authenticated application shell with sidebar navigation (Phase 2).
 */
public class MainShellView extends BorderPane {

    private final StackPane contentPane = new StackPane();

    private final DashboardView dashboardView;
    private final SmokingTrackerView trackerView;
    private final TimetableView timetableView;
    private final JournalView journalView;
    private final SavingsView savingsView;
    private final ProfileSettingsView settingsView;

    private final Button homeBtn = navButton("🏠  Home");
    private final Button trackerBtn = navButton("🌿  Smoking Tracker");
    private final Button timetableBtn = navButton("📅  My Timetable");
    private final Button journalBtn = navButton("📓  My Journal");
    private final Button savingsBtn = navButton("💰  My Savings");
    private final Button settingsBtn = navButton("⚙️  Settings");

    public MainShellView(
            QuitterApiClient apiClient,
            String userName,
            boolean darkMode,
            Consumer<Boolean> onDarkModeChanged,
            Runnable onSignedOut) {

        VBox sidebar = new VBox(8);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(235);

        Label brand = new Label("quitter 🌸");
        brand.getStyleClass().add("brand-title");
        Label subtitle = new Label("Hi, " + userName + " · Phase 2");
        subtitle.getStyleClass().add("brand-subtitle");

        Button helpBtn = new Button("💛  Get Professional Help");
        helpBtn.getStyleClass().add("primary-btn");
        helpBtn.setMaxWidth(Double.MAX_VALUE);
        helpBtn.setOnAction(e -> SupportHelpDialog.show(apiClient, darkMode));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(
                brand, subtitle, new Region() {{ setPrefHeight(10); }},
                homeBtn, trackerBtn, timetableBtn, journalBtn, savingsBtn, settingsBtn,
                spacer, helpBtn
        );

        dashboardView = new DashboardView(apiClient, this::showTracker, this::showTimetable, () -> SupportHelpDialog.show(apiClient, darkMode));
        timetableView = new TimetableView(apiClient);
        journalView = new JournalView(apiClient);
        savingsView = new SavingsView(apiClient);
        trackerView = new SmokingTrackerView(apiClient, () -> {
            dashboardView.refresh();
            savingsView.refresh();
        });
        settingsView = new ProfileSettingsView(apiClient, onDarkModeChanged, onSignedOut);

        homeBtn.setOnAction(e -> showHome());
        trackerBtn.setOnAction(e -> showTracker());
        timetableBtn.setOnAction(e -> showTimetable());
        journalBtn.setOnAction(e -> showJournal());
        savingsBtn.setOnAction(e -> showSavings());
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
        for (Button b : List.of(homeBtn, trackerBtn, timetableBtn, journalBtn, savingsBtn, settingsBtn)) {
            b.getStyleClass().remove("nav-btn-active");
            if (!b.getStyleClass().contains("nav-btn")) b.getStyleClass().add("nav-btn");
        }
        active.getStyleClass().add("nav-btn-active");
    }

    private void showHome() { setActive(homeBtn); dashboardView.refresh(); contentPane.getChildren().setAll(dashboardView); }
    private void showTracker() { setActive(trackerBtn); trackerView.refresh(); contentPane.getChildren().setAll(trackerView); }
    private void showTimetable() { setActive(timetableBtn); timetableView.refresh(); contentPane.getChildren().setAll(timetableView); }
    private void showJournal() { setActive(journalBtn); journalView.refresh(); contentPane.getChildren().setAll(journalView); }
    private void showSavings() { setActive(savingsBtn); savingsView.refresh(); contentPane.getChildren().setAll(savingsView); }
    private void showSettings() { setActive(settingsBtn); settingsView.loadProfile(); contentPane.getChildren().setAll(settingsView); }
}
