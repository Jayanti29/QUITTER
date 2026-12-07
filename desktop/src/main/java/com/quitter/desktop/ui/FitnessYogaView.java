package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;

/**
 * Body & Mind: Fitness (Beginner / Intermediate / Advanced), Yoga, Breathing, Meditation & Stamina tracking.
 */
public class FitnessYogaView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Runnable onActivityLogged;
    private final VBox rootBox = new VBox(18);
    private final Label statsLabel = new Label();
    private final Label tipLabel = new Label();
    private final ComboBox<String> levelFilter = new ComboBox<>();
    private final FlowPane catalogPane = new FlowPane(12, 12);
    private final VBox historyBox = new VBox(8);

    private final ComboBox<String> catBox = new ComboBox<>();
    private final ComboBox<String> logLevelBox = new ComboBox<>();
    private final TextField titleField = new TextField();
    private final TextField durationField = new TextField();
    private final TextField stepsField = new TextField();
    private final Slider energySlider = new Slider(1, 10, 7);
    private final Slider staminaSlider = new Slider(1, 10, 7);
    private final Label statusLabel = new Label();

    public FitnessYogaView(QuitterApiClient apiClient, Runnable onActivityLogged) {
        this.apiClient = apiClient;
        this.onActivityLogged = onActivityLogged;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Fitness, Yoga & Mindful Recovery");
        title.getStyleClass().add("section-title");
        statsLabel.getStyleClass().add("muted-label");
        tipLabel.getStyleClass().add("card-lavender");
        tipLabel.setWrapText(true);

        levelFilter.getItems().addAll("ALL", "BEGINNER", "INTERMEDIATE", "ADVANCED");
        levelFilter.setValue("ALL");
        levelFilter.setOnAction(e -> refresh());

        VBox logCard = new VBox(10);
        logCard.getStyleClass().add("card");
        Label lTitle = new Label("Log Movement, Yoga, or Breathing Session");
        lTitle.getStyleClass().add("card-title");

        catBox.getItems().addAll("WALKING", "YOGA", "STRETCHING", "BODYWEIGHT", "CARDIO", "BREATHING", "MEDITATION", "MINDFULNESS");
        catBox.setValue("YOGA");
        logLevelBox.getItems().addAll("BEGINNER", "INTERMEDIATE", "ADVANCED");
        logLevelBox.setValue("BEGINNER");
        titleField.setPromptText("Session name");
        durationField.setPromptText("Minutes");
        stepsField.setPromptText("Steps (optional)");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        ColumnConstraints lc1 = new ColumnConstraints(145);
        ColumnConstraints vc1 = new ColumnConstraints(160, 220, Double.MAX_VALUE);
        vc1.setHgrow(Priority.ALWAYS);
        ColumnConstraints lc2 = new ColumnConstraints(120);
        ColumnConstraints vc2 = new ColumnConstraints(150, 200, Double.MAX_VALUE);
        vc2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(lc1, vc1, lc2, vc2);
        grid.addRow(0, new Label("Session title:"), titleField, new Label("Category:"), catBox);
        grid.addRow(1, new Label("Level:"), logLevelBox, new Label("Duration (min):"), durationField);
        grid.addRow(2, new Label("Steps (optional):"), stepsField, new Label("Energy (1–10):"), energySlider);
        grid.addRow(3, new Label("Perceived stamina (1–10):"), staminaSlider);

        Button saveBtn = new Button("Log Session 🌸");
        saveBtn.getStyleClass().add("primary-btn");
        saveBtn.setOnAction(e -> saveSession());

        logCard.getChildren().addAll(lTitle, grid, saveBtn, statusLabel);

        FlowPane filterRow = new FlowPane(10, 8, new Label("Filter level:"), levelFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        VBox catalogWrap = new VBox(10, filterRow, catalogPane);
        TitledPane catalogAccordion = new TitledPane("Guided Routines by Level", catalogWrap);
        catalogAccordion.setExpanded(false);

        VBox histCard = new VBox(8);
        histCard.getStyleClass().add("card");
        Label hTitle = new Label("Recent Sessions");
        hTitle.getStyleClass().add("card-title");
        histCard.getChildren().addAll(hTitle, historyBox);

        rootBox.getChildren().addAll(title, statsLabel, logCard, catalogAccordion, histCard, tipLabel);
    }

    public final void refresh() {
        String level = levelFilter.getValue() != null ? levelFilter.getValue() : "ALL";
        Thread.startVirtualThread(() -> {
            try {
                WellnessSummary s = apiClient.getWellnessSummary(level);
                Platform.runLater(() -> {
                    statsLabel.setText(String.format("Today: %d min · Total sessions: %d · Total minutes: %d · Avg stamina: %.1f/10",
                            s.minutesToday(), s.totalSessions(), s.totalMinutes(), s.averageStamina()));
                    tipLabel.setText(s.gradualProgressionTip() + "\n" + s.medicalDisclaimer());
                    renderCatalog(s);
                    renderHistory(s);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void renderCatalog(WellnessSummary s) {
        catalogPane.getChildren().clear();
        for (WorkoutPlan w : s.catalog()) {
            VBox card = new VBox(6);
            card.getStyleClass().add("card");
            card.setPrefWidth(275);
            Label lvl = new Label(w.level() + " · " + w.durationRange());
            lvl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #D88FB6;");
            Label t = new Label(w.title());
            t.getStyleClass().add("card-title");
            t.setWrapText(true);
            Label g = new Label(w.guide());
            g.setWrapText(true);
            g.getStyleClass().add("muted-label");
            Button useBtn = new Button("Quick Log This");
            useBtn.getStyleClass().add("secondary-btn");
            useBtn.setOnAction(e -> {
                titleField.setText(w.title());
                catBox.setValue(w.category());
                logLevelBox.setValue(w.level());
                durationField.setText(w.level().equals("BEGINNER") ? "10" : (w.level().equals("INTERMEDIATE") ? "20" : "35"));
                saveSession();
            });
            card.getChildren().addAll(lvl, t, g, useBtn);
            catalogPane.getChildren().add(card);
        }
    }

    private void renderHistory(WellnessSummary s) {
        historyBox.getChildren().clear();
        if (s.recentLogs().isEmpty()) {
            historyBox.getChildren().add(new Label("No movement sessions logged yet."));
            return;
        }
        for (ActivityResponse a : s.recentLogs()) {
            historyBox.getChildren().add(new Label(String.format(
                    "%s · %s (%s, %s) · %d min · Stamina %d/10",
                    a.activityDate(), a.title(), a.category(), a.fitnessLevel(), a.durationMinutes(), a.perceivedStamina())));
        }
    }

    private void saveSession() {
        String sessionTitle = titleField.getText().trim();
        if (sessionTitle.isEmpty()) {
            statusLabel.setText("Please enter a session name or pick a routine below.");
            return;
        }
        int mins;
        int steps = 0;
        try {
            mins = Math.max(1, Integer.parseInt(durationField.getText().trim()));
            if (!stepsField.getText().isBlank()) {
                steps = Math.max(0, Integer.parseInt(stepsField.getText().trim()));
            }
        } catch (NumberFormatException ex) {
            statusLabel.setText("Please enter valid numbers for minutes and steps.");
            return;
        }
        int finalSteps = steps;
        Thread.startVirtualThread(() -> {
            try {
                apiClient.logActivity(new LogActivityRequest(
                        LocalDate.now(), catBox.getValue(), logLevelBox.getValue(),
                        sessionTitle, mins, finalSteps,
                        (int) Math.round(energySlider.getValue()),
                        (int) Math.round(staminaSlider.getValue())));
                Platform.runLater(() -> {
                    titleField.clear();
                    durationField.clear();
                    stepsField.clear();
                    statusLabel.setText("Session logged! Your consistency is growing 🌸");
                    refresh();
                    onActivityLogged.run();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }
}
