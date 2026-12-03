package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * Main Dashboard displaying live database statistics, animated ProgressRing,
 * quick Smoke-Free and +Add Cigarette actions, live trend chart, Today's Timetable, and Lumi mood check-in.
 */
public class DashboardView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Runnable onAddCigarette;
    private final Runnable onNavigateToTimetable;
    private final Runnable onOpenHelp;

    private final VBox rootBox = new VBox(18);
    private final Label greetingLabel = new Label("GOOD MORNING ♡");
    private final Label dateLabel = new Label();
    private final Label statusPill = new Label("Waiting for today's check-in");
    private final Label lumiDailyLabel = new Label();
    private final Label lumiMoodReplyLabel = new Label();
    private final Label savingsNoteLabel = new Label();

    private final ProgressRing progressRing = new ProgressRing(54);
    private final Label smokedVal = new Label("0");
    private final Label savedVal = new Label("₹0");
    private final Label avoidedVal = new Label("0");
    private final Label cravingsResistedVal = new Label("0");
    private final Label movementVal = new Label("0 min");
    private final Label streakVal = new Label("0d");
    private final Label longestStreakSub = new Label("Longest: 0d");

    private final VBox recentDaysBox = new VBox(8);
    private final VBox todayActivitiesBox = new VBox(8);
    private final Label feedbackBanner = new Label();
    private final BarChart<String, Number> trendChart;

    public DashboardView(
            QuitterApiClient apiClient,
            Runnable onAddCigarette,
            Runnable onNavigateToTimetable,
            Runnable onOpenHelp) {
        this.apiClient = apiClient;
        this.onAddCigarette = onAddCigarette;
        this.onNavigateToTimetable = onNavigateToTimetable;
        this.onOpenHelp = onOpenHelp;

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Cigarettes");
        trendChart = new BarChart<>(xAxis, yAxis);
        trendChart.setPrefHeight(220);
        trendChart.setAnimated(false);

        setFitToWidth(true);
        rootBox.setPadding(new Insets(24));
        setContent(rootBox);

        buildLayout();
        refresh();
    }

    private void buildLayout() {
        greetingLabel.getStyleClass().add("hero-title");
        greetingLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        dateLabel.getStyleClass().add("muted-label");
        Label subtitle = new Label("Today is another chance to bloom. 🌷");
        subtitle.getStyleClass().add("accent-label");
        subtitle.setStyle("-fx-font-size: 14px;");

        VBox headerText = new VBox(4, greetingLabel, dateLabel, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button smokeFreeBtn = new Button("Check-in Smoke-Free 🌸");
        smokeFreeBtn.getStyleClass().add("success-btn");
        smokeFreeBtn.setMinWidth(Button.USE_PREF_SIZE);
        smokeFreeBtn.setOnAction(e -> quickSmokeFreeCheckIn());

        Button quickOneCigBtn = new Button("+1 Cigarette");
        quickOneCigBtn.getStyleClass().add("secondary-btn");
        quickOneCigBtn.setMinWidth(Button.USE_PREF_SIZE);
        quickOneCigBtn.setOnAction(e -> quickLogOneCigarette());

        Button logCigBtn = new Button("🚬 Add Cigarettes");
        logCigBtn.getStyleClass().add("primary-btn");
        logCigBtn.setMinWidth(Button.USE_PREF_SIZE);
        logCigBtn.setOnAction(e -> onAddCigarette.run());

        FlowPane headerActions = new FlowPane(8, 8, smokeFreeBtn, quickOneCigBtn, logCigBtn);
        headerActions.setAlignment(Pos.CENTER_RIGHT);

        HBox headerRow = new HBox(16, headerText, spacer, headerActions);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        feedbackBanner.setWrapText(true);
        feedbackBanner.setVisible(false);
        feedbackBanner.setManaged(false);
        feedbackBanner.getStyleClass().add("card-pink");

        VBox journeyText = new VBox(8);
        Label jTitle = new Label("Today's smoke-free journey");
        jTitle.getStyleClass().add("card-title");
        lumiDailyLabel.setWrapText(true);
        lumiDailyLabel.getStyleClass().add("muted-label");
        savingsNoteLabel.getStyleClass().add("muted-label");
        savingsNoteLabel.setWrapText(true);
        savingsNoteLabel.setStyle("-fx-font-size: 11px;");
        journeyText.getChildren().addAll(jTitle, statusPill, lumiDailyLabel, savingsNoteLabel);
        HBox.setHgrow(journeyText, Priority.ALWAYS);

        HBox journeyCard = new HBox(20, progressRing, journeyText);
        journeyCard.getStyleClass().add("card-lavender");
        journeyCard.setAlignment(Pos.CENTER_LEFT);

        FlowPane statsGrid = new FlowPane(12, 12,
                statCard("Smoked today", smokedVal, new Label("Baseline tracked")),
                statCard("Saved today", savedVal, new Label("Estimated vs. baseline")),
                statCard("Cigarettes avoided", avoidedVal, new Label("Today's reduction")),
                statCard("Cravings resisted", cravingsResistedVal, new Label("Emergency sessions")),
                statCard("Movement today", movementVal, new Label("Body & Mind")),
                statCard("Current streak", streakVal, longestStreakSub)
        );

        // Mood check-in + Today's Timetable side by side
        VBox moodCard = new VBox(12);
        moodCard.getStyleClass().add("card-pink");
        HBox.setHgrow(moodCard, Priority.ALWAYS);
        moodCard.setMinWidth(280);
        Label moodTitle = new Label("Lumi wants to talk ✨ · How are you feeling?");
        moodTitle.getStyleClass().add("card-title");
        moodTitle.setWrapText(true);
        FlowPane moodButtons = new FlowPane(10, 10);
        for (String mood : List.of("Happy 😊", "Anxious 🥺", "Bored 😶", "Stressed 😣")) {
            String key = mood.split(" ")[0];
            Button btn = new Button(mood);
            btn.getStyleClass().add("secondary-btn");
            btn.setOnAction(e -> sendMoodCheckIn(key));
            moodButtons.getChildren().add(btn);
        }
        lumiMoodReplyLabel.setText("Tap a mood above and Lumi will suggest a gentle next step.");
        lumiMoodReplyLabel.setWrapText(true);
        lumiMoodReplyLabel.getStyleClass().add("muted-label");
        moodCard.getChildren().addAll(moodTitle, moodButtons, lumiMoodReplyLabel);

        VBox todayScheduleCard = new VBox(10);
        todayScheduleCard.getStyleClass().add("card");
        todayScheduleCard.setPrefWidth(320);
        todayScheduleCard.setMinWidth(260);
        Label schedTitle = new Label("Today's activities");
        schedTitle.getStyleClass().add("card-title");
        Button openTimetableBtn = new Button("Manage Timetable");
        openTimetableBtn.getStyleClass().add("secondary-btn");
        openTimetableBtn.setOnAction(e -> onNavigateToTimetable.run());
        todayScheduleCard.getChildren().addAll(schedTitle, todayActivitiesBox, openTimetableBtn);

        HBox midRow = new HBox(14, moodCard, todayScheduleCard);

        // Trend chart card
        VBox chartCard = new VBox(8);
        chartCard.getStyleClass().add("card");
        Label cTitle = new Label("Recent Consumption vs. Avoided Trend");
        cTitle.getStyleClass().add("card-title");
        chartCard.getChildren().addAll(cTitle, trendChart);

        // Recent Days + Professional Support
        VBox recentCard = new VBox(10);
        recentCard.getStyleClass().add("card");
        Label recentTitle = new Label("Recent Days Status (missing days are never counted as 0)");
        recentTitle.getStyleClass().add("card-title");
        recentTitle.setWrapText(true);
        recentCard.getChildren().addAll(recentTitle, recentDaysBox);
        HBox.setHgrow(recentCard, Priority.ALWAYS);

        VBox supportCard = new VBox(10);
        supportCard.getStyleClass().add("card");
        supportCard.setPrefWidth(290);
        supportCard.setMinWidth(240);
        Label supTitle = new Label("Get Professional Help");
        supTitle.getStyleClass().add("card-title");
        Label supDesc = new Label("National Tobacco Quitline: 1800-11-2356\nNIMHANS Bengaluru: Tue–Sun, 8 AM–8 PM");
        supDesc.setWrapText(true);
        supDesc.getStyleClass().add("muted-label");
        Button supBtn = new Button("View Quitlines & WHO Guidance");
        supBtn.getStyleClass().add("primary-btn");
        supBtn.setWrapText(true);
        supBtn.setOnAction(e -> onOpenHelp.run());
        supportCard.getChildren().addAll(supTitle, supDesc, supBtn);

        HBox bottomRow = new HBox(14, recentCard, supportCard);

        rootBox.getChildren().addAll(headerRow, feedbackBanner, journeyCard, statsGrid, midRow, chartCard, bottomRow);
    }

    private VBox statCard(String title, Label valueLabel, Label subLabel) {
        VBox card = new VBox(6);
        card.getStyleClass().add("card");
        card.setPrefWidth(175);
        card.setMinWidth(155);
        Label t = new Label(title);
        t.getStyleClass().add("stat-label");
        valueLabel.getStyleClass().add("stat-value");
        subLabel.getStyleClass().add("muted-label");
        subLabel.setStyle("-fx-font-size: 11px;");
        card.getChildren().addAll(t, valueLabel, subLabel);
        return card;
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                DashboardResponse d = apiClient.getDashboard();
                List<TimetableEventResponse> todayEvents = apiClient.getTodayTimetable();
                Platform.runLater(() -> {
                    applyDashboard(d);
                    renderTodaySchedule(todayEvents);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showBanner("Could not load dashboard: " + ex.getMessage()));
            }
        });
    }

    private void renderTodaySchedule(List<TimetableEventResponse> events) {
        todayActivitiesBox.getChildren().clear();
        if (events == null || events.isEmpty()) {
            Label empty = new Label("No routine set yet — load your College template in My Timetable!");
            empty.setWrapText(true);
            empty.getStyleClass().add("muted-label");
            todayActivitiesBox.getChildren().add(empty);
            return;
        }
        for (TimetableEventResponse ev : events.stream().limit(4).toList()) {
            Label name = new Label(ev.title() + " · " + ev.startTime());
            name.setStyle("-fx-font-weight: 600;");
            Label st = new Label(ev.completed() ? "Done 🌸" : "Upcoming");
            st.getStyleClass().add(ev.completed() ? "status-pill-free" : "status-pill-reduced");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox row = new HBox(8, name, sp, st);
            row.setAlignment(Pos.CENTER_LEFT);
            todayActivitiesBox.getChildren().add(row);
        }
    }

    private void applyDashboard(DashboardResponse d) {
        greetingLabel.setText(d.greeting());
        dateLabel.setText(d.currentDate().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")));
        lumiDailyLabel.setText(d.dailyMotivationalMessage());
        savingsNoteLabel.setText(d.savingsEstimateLabel()
                + String.format(" · Total avoided: %d · Total saved: %s%.0f",
                d.totalCigarettesAvoided(), d.currencySymbol(), d.totalEstimatedMoneySaved()));

        smokedVal.setText(String.valueOf(d.smokedToday()));
        savedVal.setText(d.currencySymbol() + String.format("%.0f", d.savedToday()));
        avoidedVal.setText(String.valueOf(d.avoidedToday()));
        cravingsResistedVal.setText(String.valueOf(d.totalCravingsResisted()));
        movementVal.setText(d.movementMinutesToday() + " min");
        streakVal.setText(d.currentSmokeFreeStreak() + "d 🌸");
        longestStreakSub.setText("Longest preserved: " + d.longestSmokeFreeStreak() + "d");

        updateStatusPill(d.todayStatus(), d.todayReductionPercent());

        double ringFraction = switch (d.todayStatus()) {
            case "SMOKE_FREE" -> 1.0;
            case "REDUCED" -> Math.max(0.25, Math.min(0.95, d.todayReductionPercent() / 100.0));
            case "INCREASED" -> 0.15;
            default -> 0.05;
        };
        Color ringColor = switch (d.todayStatus()) {
            case "SMOKE_FREE" -> Color.web("#A9D7B5");
            case "REDUCED" -> Color.web("#CDBBEF");
            default -> Color.web("#D88FB6");
        };
        progressRing.animateTo(ringFraction, "Day " + Math.max(1, d.currentSmokeFreeStreak()), d.todayStatus().replace("_", " "), ringColor);

        trendChart.getData().clear();
        XYChart.Series<String, Number> smokedSeries = new XYChart.Series<>();
        smokedSeries.setName("Smoked");
        XYChart.Series<String, Number> avoidedSeries = new XYChart.Series<>();
        avoidedSeries.setName("Avoided");

        if (d.recentDays() != null) {
            List<DailySummary> chronological = new java.util.ArrayList<>(d.recentDays());
            Collections.reverse(chronological);
            for (DailySummary ds : chronological) {
                String lbl = ds.date().toString().substring(5);
                smokedSeries.getData().add(new XYChart.Data<>(lbl, ds.cigarettesSmoked()));
                avoidedSeries.getData().add(new XYChart.Data<>(lbl, ds.cigarettesAvoided()));
            }
        }
        trendChart.getData().add(smokedSeries);
        trendChart.getData().add(avoidedSeries);

        recentDaysBox.getChildren().clear();
        if (d.recentDays() == null || d.recentDays().isEmpty()) {
            Label empty = new Label("No recorded days yet. Use 'Check-in Smoke-Free' or '+1 Cigarette' above!");
            empty.getStyleClass().add("muted-label");
            empty.setWrapText(true);
            recentDaysBox.getChildren().add(empty);
        } else {
            for (DailySummary day : d.recentDays().stream().limit(7).toList()) {
                Label dDate = new Label(day.date().toString());
                dDate.setPrefWidth(105);
                Label dInfo = new Label(String.format("%d smoked · %d avoided · %s%.0f saved",
                        day.cigarettesSmoked(), day.cigarettesAvoided(), d.currencySymbol(), day.estimatedMoneySaved()));
                dInfo.getStyleClass().add("muted-label");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                Label pill = makeStatusBadge(day.status());
                HBox row = new HBox(10, dDate, dInfo, sp, pill);
                row.setAlignment(Pos.CENTER_LEFT);
                recentDaysBox.getChildren().add(row);
            }
        }
    }

    private void updateStatusPill(String status, double reductionPct) {
        statusPill.getStyleClass().removeAll("status-pill-free", "status-pill-reduced", "status-pill-increased", "status-pill-nodata");
        switch (status) {
            case "SMOKE_FREE" -> { statusPill.setText("Smoke-Free Today 🌸"); statusPill.getStyleClass().add("status-pill-free"); }
            case "REDUCED" -> { statusPill.setText(String.format("Reduced by %.0f%% today", reductionPct)); statusPill.getStyleClass().add("status-pill-reduced"); }
            case "INCREASED" -> { statusPill.setText("Gentle comeback mode ♡"); statusPill.getStyleClass().add("status-pill-increased"); }
            default -> { statusPill.setText("No check-in yet today"); statusPill.getStyleClass().add("status-pill-nodata"); }
        }
    }

    private Label makeStatusBadge(String status) {
        Label badge = new Label(status.replace("_", " "));
        switch (status) {
            case "SMOKE_FREE" -> badge.getStyleClass().add("status-pill-free");
            case "REDUCED" -> badge.getStyleClass().add("status-pill-reduced");
            case "INCREASED" -> badge.getStyleClass().add("status-pill-increased");
            default -> badge.getStyleClass().add("status-pill-nodata");
        }
        return badge;
    }

    private void quickSmokeFreeCheckIn() {
        Thread.startVirtualThread(() -> {
            try {
                LogMutationResponse res = apiClient.createLog(new LogSmokingRequest(
                        LocalDate.now(), LocalTime.now().withSecond(0).withNano(0),
                        ZoneId.systemDefault().getId(), false, 0,
                        "Smoke-free check-in", "Hopeful", "Logged from Dashboard"));
                Platform.runLater(() -> {
                    showBanner(res.supportiveMessage());
                    applyDashboard(res.dashboard());
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showBanner(ex.getMessage()));
            }
        });
    }

    private void quickLogOneCigarette() {
        Thread.startVirtualThread(() -> {
            try {
                LogMutationResponse res = apiClient.createLog(new LogSmokingRequest(
                        LocalDate.now(), LocalTime.now().withSecond(0).withNano(0),
                        ZoneId.systemDefault().getId(), true, 1,
                        "Other", "Neutral", "Quick logged from Dashboard"));
                Platform.runLater(() -> {
                    showBanner(res.supportiveMessage());
                    applyDashboard(res.dashboard());
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showBanner(ex.getMessage()));
            }
        });
    }

    private void sendMoodCheckIn(String mood) {
        lumiMoodReplyLabel.setText("Lumi is thinking gently...");
        Thread.startVirtualThread(() -> {
            try {
                LumiReply reply = apiClient.sendMoodCheckIn(mood);
                Platform.runLater(() -> lumiMoodReplyLabel.setText("Lumi: " + reply.message()));
            } catch (Exception ex) {
                Platform.runLater(() -> lumiMoodReplyLabel.setText("Lumi couldn't connect right now: " + ex.getMessage()));
            }
        });
    }

    private void showBanner(String message) {
        feedbackBanner.setText(message);
        feedbackBanner.setVisible(true);
        feedbackBanner.setManaged(true);
    }
}
