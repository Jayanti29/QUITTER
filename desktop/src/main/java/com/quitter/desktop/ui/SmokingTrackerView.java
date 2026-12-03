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
 * - Prominent toggle between Smoke-Free Check-In and Adding Cigarettes
 * - Stepper (- / +) & quick-add (+1, +2, +5) buttons for cigarette count
 * - Full CRUD (edit/delete), baseline updates, and non-shaming support
 */
public class SmokingTrackerView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Runnable onDataChanged;

    private final VBox rootBox = new VBox(18);
    private final Label summaryStatsLabel = new Label();
    private final Label feedbackLabel = new Label();

    // Form fields
    private final ToggleButton smokeFreeToggle = new ToggleButton("🌸  I Stayed Smoke-Free");
    private final ToggleButton smokedToggle = new ToggleButton("🚬  Add / Log Cigarettes");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final TextField timeField = new TextField(LocalTime.now().withSecond(0).withNano(0).toString());
    private final TextField countField = new TextField("1");
    private final Button minusBtn = new Button("−");
    private final Button plusBtn = new Button("+");
    private final HBox cigaretteStepperBox = new HBox(10);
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
        rootBox.setPadding(new Insets(24));
        setContent(rootBox);

        buildLayout();
        refresh();
    }

    /**
     * Switches directly to "Add / Log Cigarettes" mode when launched from "+ Add Cigarettes".
     */
    public void openForAddCigarette() {
        resetForm();
        selectSmokedMode(1);
        refresh();
        Platform.runLater(() -> countField.requestFocus());
    }

    private void buildLayout() {
        Label title = new Label("Smoking Tracker");
        title.getStyleClass().add("section-title");
        summaryStatsLabel.getStyleClass().add("muted-label");
        summaryStatsLabel.setWrapText(true);

        feedbackLabel.setWrapText(true);
        feedbackLabel.getStyleClass().add("card-pink");
        feedbackLabel.setVisible(false);
        feedbackLabel.setManaged(false);

        // Log entry card
        VBox formCard = new VBox(14);
        formCard.getStyleClass().add("card");
        Label formTitle = new Label("Record Smoke-Free Check-In or Add Cigarettes");
        formTitle.getStyleClass().add("card-title");

        ToggleGroup smokedGroup = new ToggleGroup();
        smokeFreeToggle.setToggleGroup(smokedGroup);
        smokedToggle.setToggleGroup(smokedGroup);
        smokeFreeToggle.getStyleClass().add("chip-toggle");
        smokedToggle.getStyleClass().add("chip-toggle");
        smokeFreeToggle.setSelected(true);

        smokeFreeToggle.setOnAction(e -> {
            if (!smokeFreeToggle.isSelected()) smokeFreeToggle.setSelected(true);
            selectSmokeFreeMode();
        });
        smokedToggle.setOnAction(e -> {
            if (!smokedToggle.isSelected()) smokedToggle.setSelected(true);
            int current = parseIntOrZero(countField.getText());
            selectSmokedMode(Math.max(1, current));
        });

        FlowPane toggleRow = new FlowPane(10, 8, smokeFreeToggle, smokedToggle);

        // Prominent cigarette count stepper box (always visible so adding cigarettes is effortless)
        cigaretteStepperBox.getStyleClass().add("cigarette-count-box");
        cigaretteStepperBox.setAlignment(Pos.CENTER_LEFT);
        Label cigCountLabel = new Label("Cigarettes smoked:");
        cigCountLabel.setStyle("-fx-font-weight: bold;");

        minusBtn.getStyleClass().add("stepper-btn");
        plusBtn.getStyleClass().add("stepper-btn");
        countField.setPrefWidth(72);
        countField.setAlignment(Pos.CENTER);

        minusBtn.setOnAction(e -> adjustCigaretteCount(-1));
        plusBtn.setOnAction(e -> adjustCigaretteCount(1));

        Button add1Btn = quickChip("+1", 1);
        Button add2Btn = quickChip("+2", 2);
        Button add5Btn = quickChip("+5", 5);

        FlowPane stepperFlow = new FlowPane(8, 8, cigCountLabel, minusBtn, countField, plusBtn, add1Btn, add2Btn, add5Btn);
        stepperFlow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(stepperFlow, Priority.ALWAYS);
        cigaretteStepperBox.getChildren().add(stepperFlow);

        selectSmokeFreeMode();

        triggerBox.getItems().addAll("After meals", "When bored", "During anxiety", "While studying",
                "With friends", "Tea/Coffee", "When alone", "Other", "Smoke-free check-in");
        triggerBox.setValue("When bored");
        triggerBox.setMaxWidth(Double.MAX_VALUE);

        moodBox.getItems().addAll("Hopeful", "Happy", "Anxious", "Bored", "Stressed", "Lonely", "Neutral");
        moodBox.setValue("Neutral");
        moodBox.setMaxWidth(Double.MAX_VALUE);

        notesField.setPromptText("Optional notes (what happened before, or what helped?)");

        GridPane formGrid = new GridPane();
        formGrid.setHgap(12);
        formGrid.setVgap(10);
        ColumnConstraints lblCol1 = new ColumnConstraints(105);
        ColumnConstraints valCol1 = new ColumnConstraints(170, 200, Double.MAX_VALUE);
        valCol1.setHgrow(Priority.ALWAYS);
        ColumnConstraints lblCol2 = new ColumnConstraints(105);
        ColumnConstraints valCol2 = new ColumnConstraints(170, 200, Double.MAX_VALUE);
        valCol2.setHgrow(Priority.ALWAYS);
        formGrid.getColumnConstraints().addAll(lblCol1, valCol1, lblCol2, valCol2);

        formGrid.addRow(0, new Label("Date:"), datePicker, new Label("Time (HH:mm):"), timeField);
        formGrid.addRow(1, new Label("Trigger:"), triggerBox, new Label("Mood:"), moodBox);
        formGrid.add(new Label("Notes:"), 0, 2);
        formGrid.add(notesField, 1, 2, 3, 1);

        saveLogBtn.getStyleClass().add("primary-btn");
        saveLogBtn.setOnAction(e -> saveEntry());

        cancelEditBtn.getStyleClass().add("secondary-btn");
        cancelEditBtn.setVisible(false);
        cancelEditBtn.setManaged(false);
        cancelEditBtn.setOnAction(e -> resetForm());

        HBox btnRow = new HBox(10, saveLogBtn, cancelEditBtn);
        formCard.getChildren().addAll(formTitle, toggleRow, cigaretteStepperBox, formGrid, btnRow);

        // Baseline card
        VBox baselineCard = new VBox(10);
        baselineCard.getStyleClass().add("card-lavender");
        Label bTitle = new Label("Your Smoking Baseline (editing preserves past snapshots)");
        bTitle.getStyleClass().add("card-title");
        bTitle.setWrapText(true);
        baselineDailyField.setPrefWidth(80);
        baselinePriceField.setPrefWidth(80);
        updateBaselineBtn.getStyleClass().add("secondary-btn");
        updateBaselineBtn.setOnAction(e -> saveBaseline());

        FlowPane bRow = new FlowPane(12, 10,
                new Label("Baseline daily cigarettes:"), baselineDailyField,
                new Label("Price per cigarette (₹):"), baselinePriceField,
                updateBaselineBtn
        );
        bRow.setAlignment(Pos.CENTER_LEFT);
        baselineCard.getChildren().addAll(bTitle, bRow);

        // History list card
        VBox historyCard = new VBox(12);
        historyCard.getStyleClass().add("card");
        Label hTitle = new Label("Recorded Entries (Edit or Delete anytime)");
        hTitle.getStyleClass().add("card-title");
        historyCard.getChildren().addAll(hTitle, logsListBox);

        rootBox.getChildren().addAll(title, summaryStatsLabel, feedbackLabel, formCard, baselineCard, historyCard);
    }

    private Button quickChip(String label, int delta) {
        Button btn = new Button(label);
        btn.getStyleClass().add("secondary-btn");
        btn.setOnAction(e -> addCigarettesPreset(delta));
        return btn;
    }

    private void addCigarettesPreset(int delta) {
        int current = smokedToggle.isSelected() ? parseIntOrZero(countField.getText()) : 0;
        selectSmokedMode(Math.max(1, current + delta));
    }

    private void adjustCigaretteCount(int delta) {
        int current = smokedToggle.isSelected() ? parseIntOrZero(countField.getText()) : 0;
        int next = current + delta;
        if (next <= 0) {
            selectSmokeFreeMode();
        } else {
            selectSmokedMode(next);
        }
    }

    private void selectSmokeFreeMode() {
        smokeFreeToggle.setSelected(true);
        countField.setText("0");
        countField.setDisable(true);
        if (editingLogId == null) {
            saveLogBtn.setText("Save Smoke-Free Check-in 🌸");
        }
    }

    private void selectSmokedMode(int count) {
        smokedToggle.setSelected(true);
        countField.setDisable(false);
        countField.setText(String.valueOf(Math.max(1, count)));
        if (editingLogId == null) {
            saveLogBtn.setText("Save Cigarette Entry");
        }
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
            rowCard.getStyleClass().add("list-item-card");

            String headline = log.smoked()
                    ? String.format("%s at %s · %d cigarette(s) · Trigger: %s",
                    log.logDate(), log.eventTime(), log.cigaretteCount(), safe(log.triggerReason()))
                    : String.format("%s at %s · Smoke-Free Check-In 🌸", log.logDate(), log.eventTime());

            Label title = new Label(headline);
            title.setStyle("-fx-font-weight: bold;");
            title.setWrapText(true);

            Label meta = new Label(String.format("Mood: %s · Notes: %s", safe(log.mood()), safe(log.notes())));
            meta.getStyleClass().add("muted-label");
            meta.setWrapText(true);

            Button editBtn = new Button("Edit");
            editBtn.getStyleClass().add("secondary-btn");
            editBtn.setMinWidth(Button.USE_PREF_SIZE);
            editBtn.setOnAction(e -> startEdit(log));

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("secondary-btn");
            delBtn.setMinWidth(Button.USE_PREF_SIZE);
            delBtn.setOnAction(e -> deleteEntry(log.id()));

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            VBox textCol = new VBox(3, title, meta);
            HBox.setHgrow(textCol, Priority.ALWAYS);
            HBox top = new HBox(10, textCol, sp, editBtn, delBtn);
            top.setAlignment(Pos.CENTER_LEFT);
            rowCard.getChildren().add(top);
            logsListBox.getChildren().add(rowCard);
        }
    }

    private void saveEntry() {
        boolean smoked = smokedToggle.isSelected();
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
            selectSmokedMode(log.cigaretteCount());
        } else {
            selectSmokeFreeMode();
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
        selectSmokeFreeMode();
        datePicker.setValue(LocalDate.now());
        timeField.setText(LocalTime.now().withSecond(0).withNano(0).toString());
        notesField.clear();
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

    private int parseIntOrZero(String val) {
        try { return Math.max(0, Integer.parseInt(val.trim())); } catch (Exception e) { return 0; }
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
