package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.AnalyticsBundle;
import com.quitter.desktop.model.ApiModels.DailySummary;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Analytics & Reports view with consumption/savings charts, trigger/mood frequencies, and PDF export.
 */
public class AnalyticsView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
    private final ComboBox<Integer> daysBox = new ComboBox<>();
    private final Label summaryLbl = new Label();
    private final Label statusLbl = new Label();
    private final LineChart<String, Number> savingsChart;
    private final BarChart<String, Number> consumptionChart;
    private final VBox breakdownBox = new VBox(6);

    public AnalyticsView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;

        CategoryAxis cx1 = new CategoryAxis();
        NumberAxis cy1 = new NumberAxis();
        cy1.setLabel("Cigarettes");
        consumptionChart = new BarChart<>(cx1, cy1);
        consumptionChart.setPrefHeight(220);
        consumptionChart.setAnimated(false);

        CategoryAxis cx2 = new CategoryAxis();
        NumberAxis cy2 = new NumberAxis();
        cy2.setLabel("Estimated Saved");
        savingsChart = new LineChart<>(cx2, cy2);
        savingsChart.setPrefHeight(220);
        savingsChart.setAnimated(false);

        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Analytics & Reports");
        title.getStyleClass().add("section-title");

        daysBox.getItems().addAll(7, 14, 30, 90);
        daysBox.setValue(30);
        daysBox.setOnAction(e -> refresh());

        Button pdfBtn = new Button("Export PDF Report 📄");
        pdfBtn.getStyleClass().add("primary-btn");
        pdfBtn.setOnAction(e -> exportPdf());

        Button icsBtn = new Button("Export Timetable (.ics) 📅");
        icsBtn.getStyleClass().add("secondary-btn");
        icsBtn.setOnAction(e -> exportIcs());

        FlowPane controls = new FlowPane(12, 8, new Label("Period (days):"), daysBox, pdfBtn, icsBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        summaryLbl.getStyleClass().add("card-lavender");
        summaryLbl.setWrapText(true);
        statusLbl.getStyleClass().add("muted-label");

        VBox chart1Card = new VBox(8, new Label("Cigarettes Smoked vs. Avoided") {{ getStyleClass().add("card-title"); }}, consumptionChart);
        chart1Card.getStyleClass().add("card");

        VBox chart2Card = new VBox(8, new Label("Money Saved Trend") {{ getStyleClass().add("card-title"); }}, savingsChart);
        chart2Card.getStyleClass().add("card");

        VBox breakdownCard = new VBox(8, new Label("Trigger & Mood Frequency Breakdown") {{ getStyleClass().add("card-title"); }}, breakdownBox);
        breakdownCard.getStyleClass().add("card-pink");

        rootBox.getChildren().addAll(title, controls, summaryLbl, statusLbl, chart1Card, chart2Card, breakdownCard);
    }

    public final void refresh() {
        int days = daysBox.getValue() != null ? daysBox.getValue() : 30;
        Thread.startVirtualThread(() -> {
            try {
                AnalyticsBundle a = apiClient.getAnalytics(days);
                Platform.runLater(() -> apply(a));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLbl.setText(ex.getMessage()));
            }
        });
    }

    private void apply(AnalyticsBundle a) {
        summaryLbl.setText(String.format(
                "Period %s to %s · Smoke-free days: %d · Smoked: %d · Avoided: %d · Estimated saved: %s%.0f · Cravings resisted: %d/%d · Exercise: %d sessions (%d min) · Badges: %d",
                a.startDate(), a.endDate(), a.smokeFreeDays(), a.totalCigarettesSmoked(),
                a.totalCigarettesAvoided(), a.currencySymbol(), a.totalEstimatedMoneySaved(),
                a.cravingsResisted(), a.cravingsLogged(), a.exerciseSessions(), a.exerciseMinutes(),
                a.unlockedAchievements()));

        consumptionChart.getData().clear();
        savingsChart.getData().clear();

        XYChart.Series<String, Number> smokedS = new XYChart.Series<>();
        smokedS.setName("Smoked");
        XYChart.Series<String, Number> avoidedS = new XYChart.Series<>();
        avoidedS.setName("Avoided");
        XYChart.Series<String, Number> savedS = new XYChart.Series<>();
        savedS.setName("Saved (" + a.currencySymbol() + ")");

        List<DailySummary> chrono = new ArrayList<>(a.dailySeries());
        Collections.reverse(chrono);
        for (DailySummary d : chrono) {
            String lbl = d.date().toString().substring(5);
            smokedS.getData().add(new XYChart.Data<>(lbl, d.cigarettesSmoked()));
            avoidedS.getData().add(new XYChart.Data<>(lbl, d.cigarettesAvoided()));
            savedS.getData().add(new XYChart.Data<>(lbl, d.estimatedMoneySaved()));
        }
        consumptionChart.getData().add(smokedS);
        consumptionChart.getData().add(avoidedS);
        savingsChart.getData().add(savedS);

        breakdownBox.getChildren().clear();
        if (a.triggerFrequency().isEmpty() && a.moodFrequency().isEmpty()) {
            breakdownBox.getChildren().add(new Label("No triggers or mood logs recorded in this window yet."));
        } else {
            a.triggerFrequency().forEach((k, v) -> breakdownBox.getChildren().add(new Label("Trigger · " + k + ": " + v + " time(s)")));
            a.moodFrequency().forEach((k, v) -> breakdownBox.getChildren().add(new Label("Mood · " + k + ": " + v + " entry(s)")));
        }
    }

    private void exportPdf() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save Quitter PDF Progress Report");
        fc.setInitialFileName("quitter-progress-report.pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        File file = fc.showSaveDialog(getScene().getWindow());
        if (file == null) return;
        int days = daysBox.getValue() != null ? daysBox.getValue() : 30;
        Thread.startVirtualThread(() -> {
            try {
                byte[] bytes = apiClient.downloadPdfReport(days);
                Files.write(file.toPath(), bytes);
                Platform.runLater(() -> statusLbl.setText("Saved PDF report to " + file.getAbsolutePath()));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLbl.setText("PDF export failed: " + ex.getMessage()));
            }
        });
    }

    private void exportIcs() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save Quitter Timetable (.ics)");
        fc.setInitialFileName("quitter-timetable.ics");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Calendar ICS", "*.ics"));
        File file = fc.showSaveDialog(getScene().getWindow());
        if (file == null) return;
        Thread.startVirtualThread(() -> {
            try {
                byte[] bytes = apiClient.downloadIcsCalendar();
                Files.write(file.toPath(), bytes);
                Platform.runLater(() -> statusLbl.setText("Saved .ics calendar to " + file.getAbsolutePath()));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLbl.setText("ICS export failed: " + ex.getMessage()));
            }
        });
    }
}
