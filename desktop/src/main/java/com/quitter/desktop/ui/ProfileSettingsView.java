package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Editable User Profile & Settings screen (all onboarding fields remain editable anytime).
 */
public class ProfileSettingsView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Consumer<Boolean> onDarkModeChanged;
    private final Runnable onSignedOut;

    private final VBox rootBox = new VBox(16);
    private final TextField nameField = new TextField();
    private final TextField ageField = new TextField();
    private final TextField occupationField = new TextField();
    private final ComboBox<String> routineBox = new ComboBox<>();
    private final TextField triggersField = new TextField();
    private final TextField traitsField = new TextField();
    private final TextField interestsField = new TextField();
    private final TextField goalsField = new TextField();
    private final CheckBox aiConsentCheck = new CheckBox("Enable Lumi AI personalization");
    private final CheckBox darkModeCheck = new CheckBox("Enable Dark Mode");
    private final Label aiSummaryLabel = new Label();
    private final Label statusLabel = new Label();

    public ProfileSettingsView(
            QuitterApiClient apiClient,
            Consumer<Boolean> onDarkModeChanged,
            Runnable onSignedOut) {
        this.apiClient = apiClient;
        this.onDarkModeChanged = onDarkModeChanged;
        this.onSignedOut = onSignedOut;

        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        loadProfile();
    }

    private void buildLayout() {
        Label title = new Label("Profile & Settings");
        title.getStyleClass().add("section-title");

        VBox aiCard = new VBox(8);
        aiCard.getStyleClass().add("card-lavender");
        Label aiTitle = new Label("Your Personal Quitter Profile Summary");
        aiTitle.getStyleClass().add("card-title");
        aiSummaryLabel.setWrapText(true);
        aiSummaryLabel.getStyleClass().add("muted-label");
        aiCard.getChildren().addAll(aiTitle, aiSummaryLabel);

        VBox formCard = new VBox(12);
        formCard.getStyleClass().add("card");
        routineBox.getItems().addAll("College", "Work", "Both", "Other");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Age:"), ageField);
        grid.addRow(2, new Label("Occupation:"), occupationField);
        grid.addRow(3, new Label("Daily routine:"), routineBox);
        grid.addRow(4, new Label("Triggers:"), triggersField);
        grid.addRow(5, new Label("Personality:"), traitsField);
        grid.addRow(6, new Label("Interests:"), interestsField);
        grid.addRow(7, new Label("Goals:"), goalsField);

        Button saveBtn = new Button("Save Profile Changes");
        saveBtn.getStyleClass().add("primary-btn");
        saveBtn.setOnAction(e -> saveProfile());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("secondary-btn");
        signOutBtn.setOnAction(e -> {
            apiClient.signOut();
            onSignedOut.run();
        });

        darkModeCheck.setOnAction(e -> onDarkModeChanged.accept(darkModeCheck.isSelected()));

        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("muted-label");

        formCard.getChildren().addAll(grid, aiConsentCheck, darkModeCheck, saveBtn, statusLabel, signOutBtn);
        rootBox.getChildren().addAll(title, aiCard, formCard);
    }

    public final void loadProfile() {
        Thread.startVirtualThread(() -> {
            try {
                ProfileResponse profile = apiClient.getProfile();
                Platform.runLater(() -> {
                    UserSummary u = profile.user();
                    nameField.setText(u.name());
                    ageField.setText(u.age() != null ? String.valueOf(u.age()) : "");
                    occupationField.setText(u.occupation() != null ? u.occupation() : "");
                    routineBox.setValue(u.dailyRoutine() != null ? u.dailyRoutine() : "College");
                    triggersField.setText(u.triggers() != null ? u.triggers() : "");
                    traitsField.setText(u.personalityTraits() != null ? u.personalityTraits() : "");
                    interestsField.setText(u.interests() != null ? u.interests() : "");
                    goalsField.setText(u.goals() != null ? u.goals() : "");
                    aiConsentCheck.setSelected(u.aiConsentGranted());
                    darkModeCheck.setSelected(u.darkModeEnabled());
                    aiSummaryLabel.setText(u.aiProfileSummary() != null && !u.aiProfileSummary().isBlank()
                            ? u.aiProfileSummary()
                            : "Complete or save your profile to see your personalized summary.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText(ex.getMessage()));
            }
        });
    }

    private void saveProfile() {
        Integer age = ageField.getText().isBlank() ? null : Integer.parseInt(ageField.getText().trim());
        Thread.startVirtualThread(() -> {
            try {
                apiClient.updateProfile(new ProfileUpdateRequest(
                        nameField.getText().trim(),
                        age,
                        occupationField.getText().trim(),
                        routineBox.getValue(),
                        "English",
                        null,
                        null,
                        triggersField.getText().trim(),
                        traitsField.getText().trim(),
                        interestsField.getText().trim(),
                        goalsField.getText().trim(),
                        aiConsentCheck.isSelected(),
                        darkModeCheck.isSelected()
                ));
                Platform.runLater(() -> statusLabel.setText("Profile saved to database!"));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText("Error: " + ex.getMessage()));
            }
        });
    }
}
