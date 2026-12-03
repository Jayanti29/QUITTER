package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.CompleteCravingRequest;
import com.quitter.desktop.model.ApiModels.CravingResponse;
import com.quitter.desktop.model.ApiModels.StartCravingRequest;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

/**
 * Calming full-screen Emergency Craving Mode ("I WANT TO SMOKE"):
 * - Rate urge 1–10
 * - Identify trigger
 * - Customizable 5-minute Urge Surfing countdown timer
 * - Grounding/breathing guide + replacement suggestion
 * - SOS trusted contact & Get Professional Help shortcut
 * - Re-rate urge and repeat rounds without shame
 */
public final class EmergencyCravingDialog {

    private EmergencyCravingDialog() {}

    public static void show(
            QuitterApiClient apiClient,
            boolean darkMode,
            Runnable onOpenLumi,
            Runnable onSessionSaved) {

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Quitter · Emergency Craving Support");

        VBox root = new VBox(16);
        root.setPadding(new Insets(28));
        root.getStyleClass().add("welcome-root");
        root.setPrefSize(720, 660);

        Label title = new Label("Pause & Breathe · You're Safe Here 🌸");
        title.getStyleClass().add("hero-title");
        title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");

        Label sub = new Label("Cravings rise like waves and soften when we surf them. Let's ride the next few minutes together.");
        sub.setWrapText(true);
        sub.getStyleClass().add("muted-label");

        Slider initialSlider = new Slider(1, 10, 7);
        initialSlider.setShowTickLabels(true);
        initialSlider.setMajorTickUnit(1);
        initialSlider.setSnapToTicks(true);

        ComboBox<String> triggerBox = new ComboBox<>();
        triggerBox.getItems().addAll("Boredom", "Anxiety / Stress", "After meals", "Social pressure", "While studying", "Lonely", "Tea / Coffee");
        triggerBox.setValue("Anxiety / Stress");

        ComboBox<Integer> minutesBox = new ComboBox<>();
        minutesBox.getItems().addAll(3, 5, 10);
        minutesBox.setValue(5);

        TextField trustedContactField = new TextField();
        trustedContactField.setPromptText("Optional SOS contact name/phone (to remind yourself who you can call)");

        Label timerLabel = new Label("05:00");
        timerLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: bold; -fx-text-fill: #D88FB6;");

        Label breathGuide = new Label("Inhale slowly for 4s · Hold 4s · Exhale gently for 6s");
        breathGuide.getStyleClass().add("card-lavender");

        Label suggestionLabel = new Label("Click 'Start Urge Surfing Timer' to get a tailored replacement activity.");
        suggestionLabel.setWrapText(true);
        suggestionLabel.getStyleClass().add("muted-label");

        Slider postSlider = new Slider(1, 10, 3);
        postSlider.setShowTickLabels(true);
        postSlider.setMajorTickUnit(1);
        postSlider.setSnapToTicks(true);

        final Long[] activeSessionId = {null};
        final int[] roundCounter = {1};
        final int[] remainingSeconds = {300};
        final Timeline[] timerHolder = {null};

        Button startTimerBtn = new Button("Start Urge Surfing Timer");
        startTimerBtn.getStyleClass().add("primary-btn");

        Button passedBtn = new Button("Craving Passed 🌸");
        passedBtn.getStyleClass().add("success-btn");
        passedBtn.setDisable(true);

        Button repeatBtn = new Button("Still Strong · Start Another Round");
        repeatBtn.getStyleClass().add("secondary-btn");
        repeatBtn.setDisable(true);

        Button talkLumiBtn = new Button("Talk to Lumi ✨");
        talkLumiBtn.getStyleClass().add("secondary-btn");
        talkLumiBtn.setOnAction(e -> {
            stage.close();
            onOpenLumi.run();
        });

        Button quitlineBtn = new Button("Get Professional Help (1800-11-2356)");
        quitlineBtn.getStyleClass().add("secondary-btn");
        quitlineBtn.setOnAction(e -> SupportHelpDialog.show(apiClient, darkMode));

        startTimerBtn.setOnAction(e -> {
            int mins = minutesBox.getValue() != null ? minutesBox.getValue() : 5;
            remainingSeconds[0] = mins * 60;
            timerLabel.setText(String.format("%02d:00", mins));
            if (timerHolder[0] != null) timerHolder[0].stop();

            Thread.startVirtualThread(() -> {
                try {
                    CravingResponse res = apiClient.startCravingSession(new StartCravingRequest(
                            (int) Math.round(initialSlider.getValue()),
                            triggerBox.getValue(),
                            trustedContactField.getText().trim(),
                            mins * 60,
                            "4-4-6 Slow Breathing",
                            roundCounter[0]
                    ));
                    activeSessionId[0] = res.id();
                    Platform.runLater(() -> {
                        suggestionLabel.setText("Try this now: " + res.recommendedNextStep());
                        passedBtn.setDisable(false);
                        repeatBtn.setDisable(false);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> suggestionLabel.setText(ex.getMessage()));
                }
            });

            Timeline tl = new Timeline(new KeyFrame(Duration.seconds(1), ev -> {
                if (remainingSeconds[0] > 0) {
                    remainingSeconds[0]--;
                    int m = remainingSeconds[0] / 60;
                    int s = remainingSeconds[0] % 60;
                    timerLabel.setText(String.format("%02d:%02d", m, s));
                } else {
                    suggestionLabel.setText("Time's up! Re-rate your urge below — if it's still strong, you can repeat as many rounds as needed.");
                }
            }));
            tl.setCycleCount(Timeline.INDEFINITE);
            tl.play();
            timerHolder[0] = tl;
        });

        passedBtn.setOnAction(e -> {
            if (activeSessionId[0] == null) return;
            if (timerHolder[0] != null) timerHolder[0].stop();
            Thread.startVirtualThread(() -> {
                try {
                    CravingResponse done = apiClient.completeCravingSession(
                            activeSessionId[0],
                            new CompleteCravingRequest(
                                    (int) Math.round(postSlider.getValue()),
                                    true,
                                    suggestionLabel.getText(),
                                    trustedContactField.getText().trim()));
                    Platform.runLater(() -> {
                        suggestionLabel.setText(done.recommendedNextStep());
                        onSessionSaved.run();
                        passedBtn.setDisable(true);
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> suggestionLabel.setText(ex.getMessage()));
                }
            });
        });

        repeatBtn.setOnAction(e -> {
            if (activeSessionId[0] != null) {
                long prevId = activeSessionId[0];
                Thread.startVirtualThread(() -> apiClient.completeCravingSession(
                        prevId,
                        new CompleteCravingRequest((int) Math.round(postSlider.getValue()), false, "Continued another round", "")));
            }
            roundCounter[0]++;
            startTimerBtn.fire();
        });

        VBox timerCard = new VBox(10, timerLabel, breathGuide, suggestionLabel);
        timerCard.getStyleClass().add("card");
        timerCard.setAlignment(Pos.CENTER);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        form.addRow(0, new Label("How intense is the craving (1–10)?"), initialSlider);
        form.addRow(1, new Label("What triggered it?"), triggerBox);
        form.addRow(2, new Label("Timer length (minutes):"), minutesBox);
        form.addRow(3, new Label("SOS trusted contact:"), trustedContactField);
        form.addRow(4, new Label("Re-rate urge after timer (1–10):"), postSlider);

        FlowPane actionRow = new FlowPane(10, 8, startTimerBtn, passedBtn, repeatBtn);
        actionRow.setAlignment(Pos.CENTER);
        FlowPane supportRow = new FlowPane(10, 8, talkLumiBtn, quitlineBtn);
        supportRow.setAlignment(Pos.CENTER);

        root.getChildren().addAll(title, sub, form, timerCard, actionRow, supportRow);
        Scene scene = new Scene(new ScrollPane(root) {{ setFitToWidth(true); }}, 750, 700);
        QuitterTheme.apply(scene, darkMode);
        stage.setScene(scene);
        stage.setOnCloseRequest(ev -> {
            if (timerHolder[0] != null) timerHolder[0].stop();
        });
        stage.show();
    }
}
