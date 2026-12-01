package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.JournalRequest;
import com.quitter.desktop.model.ApiModels.JournalResponse;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Emotional Journal with all 8 daily guided prompts, anxiety slider, free-text reflection,
 * and private AI-exclusion toggle.
 */
public class JournalView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
    private final VBox entriesListBox = new VBox(10);
    private final Label statusLabel = new Label();

    private final ComboBox<String> moodBox = new ComboBox<>();
    private final Slider anxietySlider = new Slider(1, 10, 3);
    private final CheckBox cravingCheck = new CheckBox("I experienced a smoking craving today");
    private final CheckBox smokedCheck = new CheckBox("I smoked today");
    private final TextField anxiousAboutField = new TextField();
    private final TextField beforeCravingField = new TextField();
    private final TextField helpedResistField = new TextField();
    private final TextField gratefulForField = new TextField();
    private final TextField improveTomorrowField = new TextField();
    private final TextArea freeTextArea = new TextArea();
    private final CheckBox excludeAiCheck = new CheckBox("Private entry: exclude from Lumi AI pattern analysis");

    public JournalView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("My Emotional Journal");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("A gentle space to notice your feelings, triggers, and gratitude without judgment.");
        subtitle.getStyleClass().add("muted-label");

        VBox formCard = new VBox(12);
        formCard.getStyleClass().add("card");

        moodBox.getItems().addAll("Hopeful", "Happy", "Calm", "Anxious", "Bored", "Stressed", "Lonely", "Overwhelmed");
        moodBox.setValue("Hopeful");

        anxietySlider.setShowTickLabels(true);
        anxietySlider.setShowTickMarks(true);
        anxietySlider.setMajorTickUnit(1);
        anxietySlider.setSnapToTicks(true);

        freeTextArea.setPromptText("Write anything freely here...");
        freeTextArea.setPrefRowCount(3);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("How are you feeling today?"), moodBox);
        grid.addRow(1, new Label("Anxiety level (1–10):"), anxietySlider);
        grid.addRow(2, new Label("What made you anxious?"), anxiousAboutField);
        grid.addRow(3, new Label("What happened before the craving?"), beforeCravingField);
        grid.addRow(4, new Label("What helped you resist?"), helpedResistField);
        grid.addRow(5, new Label("What are you grateful for?"), gratefulForField);
        grid.addRow(6, new Label("What to improve tomorrow?"), improveTomorrowField);

        ColumnConstraints c1 = new ColumnConstraints(230);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        Button saveBtn = new Button("Save Journal Entry ♡");
        saveBtn.getStyleClass().add("primary-btn");
        saveBtn.setOnAction(e -> saveEntry());

        formCard.getChildren().addAll(
                grid,
                new HBox(16, cravingCheck, smokedCheck),
                new Label("Free-text reflection:"),
                freeTextArea,
                excludeAiCheck,
                saveBtn,
                statusLabel
        );

        VBox historyCard = new VBox(10);
        historyCard.getStyleClass().add("card-lavender");
        Label hTitle = new Label("Past Reflections");
        hTitle.getStyleClass().add("card-title");
        historyCard.getChildren().addAll(hTitle, entriesListBox);

        rootBox.getChildren().addAll(title, subtitle, formCard, historyCard);
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                List<JournalResponse> list = apiClient.getJournalEntries();
                Platform.runLater(() -> renderEntries(list));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void renderEntries(List<JournalResponse> entries) {
        entriesListBox.getChildren().clear();
        if (entries.isEmpty()) {
            Label empty = new Label("No journal entries yet. Your thoughts are safe here.");
            empty.getStyleClass().add("muted-label");
            entriesListBox.getChildren().add(empty);
            return;
        }
        for (JournalResponse e : entries) {
            VBox item = new VBox(4);
            item.setStyle("-fx-background-color: rgba(255,255,255,0.75); -fx-background-radius: 14; -fx-padding: 12;");

            String header = String.format("%s · Mood: %s · Anxiety: %d/10%s",
                    e.entryDate(), e.mood(), e.anxietyLevel(), e.excludeFromAi() ? " 🔒 (AI Excluded)" : "");
            Label hLbl = new Label(header);
            hLbl.setStyle("-fx-font-weight: bold;");

            Button delBtn = new Button("Delete");
            delBtn.getStyleClass().add("secondary-btn");
            delBtn.setOnAction(ev -> Thread.startVirtualThread(() -> {
                apiClient.deleteJournalEntry(e.id());
                Platform.runLater(this::refresh);
            }));

            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox top = new HBox(10, hLbl, sp, delBtn);
            top.setAlignment(Pos.CENTER_LEFT);

            item.getChildren().add(top);
            if (e.beforeCraving() != null && !e.beforeCraving().isBlank()) {
                item.getChildren().add(new Label("Before craving: " + e.beforeCraving()));
            }
            if (e.gratefulFor() != null && !e.gratefulFor().isBlank()) {
                item.getChildren().add(new Label("Grateful for: " + e.gratefulFor()));
            }
            if (e.freeText() != null && !e.freeText().isBlank()) {
                Label ft = new Label(e.freeText());
                ft.setWrapText(true);
                ft.getStyleClass().add("muted-label");
                item.getChildren().add(ft);
            }
            entriesListBox.getChildren().add(item);
        }
    }

    private void saveEntry() {
        Thread.startVirtualThread(() -> {
            try {
                apiClient.createJournalEntry(new JournalRequest(
                        LocalDate.now(),
                        moodBox.getValue(),
                        (int) Math.round(anxietySlider.getValue()),
                        cravingCheck.isSelected(),
                        smokedCheck.isSelected(),
                        anxiousAboutField.getText().trim(),
                        beforeCravingField.getText().trim(),
                        helpedResistField.getText().trim(),
                        gratefulForField.getText().trim(),
                        improveTomorrowField.getText().trim(),
                        freeTextArea.getText().trim(),
                        excludeAiCheck.isSelected()
                ));
                Platform.runLater(() -> {
                    anxiousAboutField.clear();
                    beforeCravingField.clear();
                    helpedResistField.clear();
                    gratefulForField.clear();
                    improveTomorrowField.clear();
                    freeTextArea.clear();
                    statusLabel.setText("Journal entry saved ♡");
                    refresh();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }
}
