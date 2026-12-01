package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Smoking Tracker module:
 * - Log whether user smoked or stayed smoke-free
 * - Record exact cigarette count, date, time, trigger, mood, notes
 * - Edit or delete incorrect entries
 * - Update baseline while preserving historical calculations
 * - Never shame the user on relapse
 */
public class SmokingTrackerView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Runnable onDataChanged;

    private final VBox rootBox = new VBox(18);
    private final Label summaryStatsLabel = new Label();
    private final Label feedbackLabel = new Label();

    // Form fields
    private final RadioButton smokeFreeRadio = new RadioButton("No — I stayed smoke-free 🌸");
    private final RadioButton smokedRadio = new RadioButton("Yes — I smoked");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final TextField timeField = new TextField(LocalTime.now().withSecond(0).withNano(0).toString());
    private final TextField countField = new TextField("1");
    private final ComboBox<String> triggerBox = new ComboBox<>();
    private final ComboBox<String> moodBox = new ComboBox<>();
    private final TextField notesField = new TextField();
    private final Button saveLogBtn = new Button("Save Entry");
    private final Button cancelEditBtn = new Button("Cancel Edit");
    private Long editingLogId = null;

    // Baseline fields
    private final TextField baselineDailyField = new TextField("5");
    private final TextField baselinePriceField = new TextField("20");
    private final Button updateBaselineBtn = new Button("Update Baseline");

    private final VBox logsListBox = new VBox(10);

    public SmokingTrackerView(QuitterApiClient apiClient, Runnable onDataChanged) {
        this.apiClient = apiClient;
        this.onDataChanged = onDataChanged;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);

        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Smoking Tracker");
        title.getStyleClass().add("section-title");
        summaryStatsLabel.getStyleClass().add("muted-label");

        feedbackLabel.setWrapText(true);
        feedbackLabel.getStyleClass().add("card-pink");
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false);

        // Log entry card
        VBox formCard = new VBox(12);
        formCard.getStyleClass().add("card");
        Label formTitle = new Label("Record Today or Past Entry");
        formTitle.getStyleClass().add("card-title");

        ToggleGroup smokedGroup = new ToggleGroup();
        smokeFreeRadio.setToggleGroup(smokedGroup);
        smokedRadio.setToggleGroup(smokedGroup);
        smokeFreeRadio.setSelected(true);
        countField.setDisable(true);
        countField.setText("0");

        smokeFreeRadio.setOnAction(e -> {
            countField.setDisable(true);
            countField.setText("0");
        });
        smokedRadio.setOnAction(e -> {
            countField.setDisable(false);
            if ("0".equals(countField.getText())) countField.setText("1");
        });

        HBox radioRow = new HBox(18, smokeFreeRadio, smokedRadio);

        triggerBox.getItems().addAll("After meals", "When bored", "During anxiety", "While studying",
                "With friends", "Tea/Coffee", "When alone", "Other", "Smoke-free check-in");
        triggerBox.setValue("When bored");

        moodBox.getItems().addAll("Hopeful", "Happy", "Anxious", "Bored", "Stressed", "Lonely", "Neutral");
        moodBox.setValue("Neutral");

        notesField.setPromptText("Optional notes (what happened before, or what helped?)");

        GridPane formGrid = new GridPane();
        formGrid.setHgap(12);
        formGrid.setVgap(10);
        formGrid.addRow(0, new Label("Date:"), datePicker, new Label("Time (HH:mm):"), timeField);
        formGrid.addRow(1, new Label("Cigarettes:"), countField, new Label("Trigger:"), triggerBox);
        formGrid.addRow(2, new Label("Mood:"), moodBox, new Label("Notes:"), notesField);

        saveLogBtn.getStyleClass().add("primary-btn");
        saveLogBtn.setOnAction(e -> saveEntry());

        cancelEditBtn.getStyleClass().add("secondary-btn");
        cancelEditBtn.setVisible(false);
        cancelEditBtn.setManaged(false);
        cancelEditBtn.setOnAction(e -> resetForm());

        HBox btnRow = new HBox(10, saveLogBtn, cancelEditBtn);
        formCard.getChildren().addAll(formTitle, radioRow, formGrid, btnRow);

        // Baseline card
        VBox baselineCard = new VBox(10);
        baselineCard.getStyleClass().add("card-lavender");
        Label bTitle = new Label("Your Smoking Baseline (editing preserves past snapshots)");
        bTitle.getStyleClass().add("card-title");
        HBox bRow = new HBox(12,
                new Label("Baseline daily cigarettes:"), baselineDailyField,
                new Label("Price per cigarette (₹):"), baselinePriceField,
                updateBaselineBtn
        );
        bRow.setAlignment(Pos.CENTER_LEFT);
        updateBaselineBtn.getStyleClass().add("secondary-btn");
        updateBaselineBtn.setOnAction(e -> saveBaseline());
        baselineCard.getChildren().addAll(bTitle, bRow);

        // History list card
        VBox historyCard = new VBox(12);
        historyCard.getStyleClass().add("card");
        Label hTitle = new Label("Recorded Entries (Edit or Delete anytime)");
        hTitle.getStyleClass().add("card-title");
        historyCard.getChildren().addAll(hTitle, logsListBox);

        rootBox.getChildren().addAll(title, summaryStatsLabel, feedbackLabel, formCard, baselineCard, historyCard);
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                DashboardResponse dash = apiClient.getDashboard();
                List<SmokingLogResponse> logs = apiClient.getLogs();
                Platform.runLater(() -> {
                    baselineDailyField.setText(String.valueOf(dash.baselineDailyCigarettes()));
                    baselinePriceField.setText(String.valueOf((int) Math.round(dash.pricePerCigarette())));
                    summaryStatsLabel.setText(String.format(
                            "Weekly smoked: %d · Monthly smoked: %d · Smoke-free days: %d · Total avoided: %d · Total estimated saved: %s%.0f",
                            dash.weeklyCigarettes(), dash.monthlyCigarettes(), dash.totalSmokeFreeDays(),
                            dash.totalCigarettesAvoided(), dash.currencySymbol(), dash.totalEstimatedMoneySaved()));
                    renderLogs(logs);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showFeedback(ex.getMessage()));
            }
        });
    }

    private void renderLogs(List<SmokingLogResponse> logs) {
        logsListBox.getChildren().clear();
        if (logs.isEmpty()) {
            Label empty = new Label("No smoking logs recorded yet.");
            empty.getStyleClass().add("muted-label");
            logsListBox.getChildren().add(empty);
            return;
        }
        for (SmokingLogResponse log : logs) {
            VBox rowCard = new VBox(6);
            rowCard.setStyle("-fx-background-color: rgba(233, 225, 248, 0.35); -fx-background-radius: 14; -fx-padding: 12;");

            String headline = log.smoked()
                    ? String.format("%s at %s · %d cigarette(s) · Trigger: %s",
                    log.logDate(), log.eventTime(), log.cigaretteCount(), safe(log.triggerReason()))
                    : String.format("%s at %s · Smoke-Free Check-In 🌸", log.logDate(), log.eventTime());

            Label title = new Label(headline);
            title.setStyle("-fx-font-weight: bold;");

            Label meta = new Label(String.format("Mood: %s · Notes: %s", safe(log.mood()), safe(log.notes())));
            meta.getStyleClass().add("muted-label");

            Button editBtn = new Button("Edit");
            editBtn.getStyleClass().add("secondary-btn");
            editBtn.setOnAction(e -> startEdit(log));

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("secondary-btn");
            delBtn.setOnAction(e -> deleteEntry(log.id()));

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox top = new HBox(10, new VBox(3, title, meta), sp, editBtn, delBtn);
            top.setAlignment(Pos.CENTER_LEFT);
            rowCard.getChildren().add(top);
            logsListBox.getChildren().add(rowCard);
        }
    }

    private void saveEntry() {
        boolean smoked = smokedRadio.isSelected();
        int count = smoked ? parseInt(countField.getText(), 1) : 0;
        LocalDate date = datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now();
        LocalTime time = parseTime(timeField.getText(), LocalTime.now().withSecond(0).withNano(0));

        LogSmokingRequest req = new LogSmokingRequest(
                date,
                time,
                ZoneId.systemDefault().getId(),
                smoked,
                count,
                triggerBox.getValue(),
                moodBox.getValue(),
                notesField.getText().trim()
        );

        saveLogBtn.setDisable(true);
        Thread.startVirtualThread(() -> {
            try {
                LogMutationResponse res = editingLogId == null
                        ? apiClient.createLog(req)
                        : apiClient.updateLog(editingLogId, req);
                Platform.runLater(() -> {
                    saveLogBtn.setDisable(false);
                    showFeedback(res.supportiveMessage());
                    resetForm();
                    refresh();
                    onDataChanged.run();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    saveLogBtn.setDisable(false);
                    showFeedback(ex.getMessage());
                });
            }
        });
    }

    private void startEdit(SmokingLogResponse log) {
        editingLogId = log.id();
        datePicker.setValue(log.logDate());
        timeField.setText(log.eventTime().toString());
        if (log.smoked()) {
            smokedRadio.setSelected(true);
            countField.setDisable(false);
            countField.setText(String.valueOf(log.cigaretteCount()));
        } else {
            smokeFreeRadio.setSelected(true);
            countField.setDisable(true);
            countField.setText("0");
        }
        if (log.triggerReason() != null) triggerBox.setValue(log.triggerReason());
        if (log.mood() != null) moodBox.setValue(log.mood());
        notesField.setText(log.notes() != null ? log.notes() : "");
        saveLogBtn.setText("Update Entry");
        cancelEditBtn.setVisible(true);
        cancelEditBtn.setManaged(true);
    }

    private void resetForm() {
        editingLogId = null;
        smokeFreeRadio.setSelected(true);
        countField.setDisable(true);
        countField.setText("0");
        datePicker.setValue(LocalDate.now());
        timeField.setText(LocalTime.now().withSecond(0).withNano(0).toString());
        notesField.clear();
        saveLogBtn.setText("Save Entry");
        cancelEditBtn.setVisible(false);
        cancelEditBtn.setManaged(false);
    }

    private void deleteEntry(Long id) {
        Thread.startVirtualThread(() -> {
            try {
                apiClient.deleteLog(id);
                Platform.runLater(() -> {
                    showFeedback("Entry deleted.");
                    refresh();
                    onDataChanged.run();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showFeedback(ex.getMessage()));
            }
        });
    }

    private void saveBaseline() {
        int daily = parseInt(baselineDailyField.getText(), 5);
        double price = parseDouble(baselinePriceField.getText(), 20.0);
        Thread.startVirtualThread(() -> {
            try {
                apiClient.updateBaseline(new UpdateBaselineRequest(
                        daily, 20, price, "₹", null, null, null, null, "Gradual & Mindful", null));
                Platform.runLater(() -> {
                    showFeedback("Baseline updated! Past log calculations remain preserved.");
                    refresh();
                    onDataChanged.run();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> showFeedback(ex.getMessage()));
            }
        });
    }

    private void showFeedback(String msg) {
        feedbackLabel.setText(msg);
        feedbackLabel.setVisible(true);
        feedbackLabel.setManaged(true);
    }

    private String safe(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    private int parseInt(String val, int fallback) {
        try { return Math.max(1, Integer.parseInt(val.trim())); } catch (Exception e) { return fallback; }
    }

    private double parseDouble(String val, double fallback) {
        try { return Math.max(0.5, Double.parseDouble(val.trim())); } catch (Exception e) { return fallback; }
    }

    private LocalTime parseTime(String val, LocalTime fallback) {
        try { return LocalTime.parse(val.trim()); } catch (Exception e) { return fallback; }
    }
}
