package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import com.quitter.desktop.ui.QuitterTheme.ThemeMode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Consumer;

/**
 * Complete Settings, Profile Editor, Adaptive Theme Mode (System/Light/Dark),
 * Notifications & Quiet Hours, Google Calendar Sync, Private Mode PIN, Data Export, and Account Deletion.
 */
public class ProfileSettingsView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final Consumer<ThemeMode> onThemeModeChanged;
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
    private final ThemeSwitcherControl themeSwitcher;
    private final Label aiSummaryLabel = new Label();
    private final Label statusLabel = new Label();

    // Notifications & Quiet Hours
    private final CheckBox notifWater = new CheckBox("Water reminders");
    private final CheckBox notifJournal = new CheckBox("Journaling reminders");
    private final CheckBox notifExercise = new CheckBox("Exercise reminders");
    private final CheckBox notifMeditation = new CheckBox("Meditation reminders");
    private final CheckBox notifCraving = new CheckBox("Craving-risk reminders");
    private final CheckBox notifSleep = new CheckBox("Sleep reminders");
    private final TextField waterFreqField = new TextField("120");
    private final TextField quietStartField = new TextField("22:30");
    private final TextField quietEndField = new TextField("06:30");
    private final VBox remindersListBox = new VBox(4);

    // Calendar & Privacy
    private final Label calendarStatusLbl = new Label();
    private final CheckBox localOnlyCheck = new CheckBox("Local-only mode (disable external Groq/Gemini AI calls)");
    private final PasswordField pinField = new PasswordField();
    private final Label privacyStatusLbl = new Label();

    public ProfileSettingsView(
            QuitterApiClient apiClient,
            Consumer<ThemeMode> onThemeModeChanged,
            Runnable onSignedOut) {
        this.apiClient = apiClient;
        this.onThemeModeChanged = onThemeModeChanged;
        this.onSignedOut = onSignedOut;
        this.themeSwitcher = new ThemeSwitcherControl(onThemeModeChanged);

        setFitToWidth(true);
        rootBox.setPadding(new Insets(24));
        setContent(rootBox);
        buildLayout();
        loadProfile();
    }

    private void buildLayout() {
        Label title = new Label("Profile, Appearance & Privacy Settings");
        title.getStyleClass().add("section-title");

        VBox aiCard = new VBox(8);
        aiCard.getStyleClass().add("card-lavender");
        Label aiTitle = new Label("Your Personal Quitter Profile Summary");
        aiTitle.getStyleClass().add("card-title");
        aiSummaryLabel.setWrapText(true);
        aiSummaryLabel.getStyleClass().add("muted-label");
        aiCard.getChildren().addAll(aiTitle, aiSummaryLabel);

        // Profile editor
        VBox formCard = new VBox(12);
        formCard.getStyleClass().add("card");
        routineBox.getItems().addAll("College", "Work", "Both", "Other");
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints(120);
        ColumnConstraints c2 = new ColumnConstraints(200, 300, Double.MAX_VALUE);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        grid.addRow(0, new Label("Name:"), nameField);
        grid.addRow(1, new Label("Age:"), ageField);
        grid.addRow(2, new Label("Occupation:"), occupationField);
        grid.addRow(3, new Label("Daily routine:"), routineBox);
        grid.addRow(4, new Label("Triggers:"), triggersField);
        grid.addRow(5, new Label("Personality:"), traitsField);
        grid.addRow(6, new Label("Interests:"), interestsField);
        grid.addRow(7, new Label("Goals:"), goalsField);

        themeSwitcher.setMaxWidth(280);
        HBox themeRow = new HBox(12, new Label("Appearance theme:"), themeSwitcher);
        themeRow.setAlignment(Pos.CENTER_LEFT);

        Button saveBtn = new Button("Save Profile Changes");
        saveBtn.getStyleClass().add("primary-btn");
        saveBtn.setOnAction(e -> saveProfile());
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("muted-label");
        formCard.getChildren().addAll(grid, aiConsentCheck, themeRow, saveBtn, statusLabel);

        // Notifications card
        VBox notifCard = new VBox(10);
        notifCard.getStyleClass().add("card");
        Label nTitle = new Label("Configurable Reminders & Quiet Hours");
        nTitle.getStyleClass().add("card-title");
        GridPane qGrid = new GridPane();
        qGrid.setHgap(10);
        qGrid.setVgap(6);
        qGrid.addRow(0, new Label("Water frequency (min):"), waterFreqField);
        qGrid.addRow(1, new Label("Quiet hours start (HH:mm):"), quietStartField, new Label("End:"), quietEndField);
        Button saveNotifBtn = new Button("Save Notification Preferences");
        saveNotifBtn.getStyleClass().add("secondary-btn");
        saveNotifBtn.setOnAction(e -> saveNotifications());
        Button genSmartBtn = new Button("Generate Today's Smart Reminders");
        genSmartBtn.getStyleClass().add("secondary-btn");
        genSmartBtn.setOnAction(e -> generateSmartReminders());
        notifCard.getChildren().addAll(
                nTitle,
                new FlowPane(12, 8, notifWater, notifJournal, notifExercise, notifMeditation, notifCraving, notifSleep),
                qGrid,
                new FlowPane(10, 8, saveNotifBtn, genSmartBtn),
                remindersListBox
        );

        // Calendar & Privacy card
        VBox privCard = new VBox(10);
        privCard.getStyleClass().add("card-pink");
        Label pTitle = new Label("Google Calendar Sync, Security & Data Control");
        pTitle.getStyleClass().add("card-title");
        calendarStatusLbl.setWrapText(true);
        calendarStatusLbl.getStyleClass().add("muted-label");
        pinField.setPromptText("Set optional Private Mode PIN (4+ chars)");
        localOnlyCheck.setWrapText(true);
        Button savePrivBtn = new Button("Save Privacy & PIN");
        savePrivBtn.getStyleClass().add("secondary-btn");
        savePrivBtn.setOnAction(e -> savePrivacy());

        Button syncCalBtn = new Button("Sync Timetable to Google Calendar");
        syncCalBtn.getStyleClass().add("secondary-btn");
        syncCalBtn.setOnAction(e -> Thread.startVirtualThread(() -> {
            try {
                SyncResultResponse res = apiClient.syncCalendar();
                Platform.runLater(() -> calendarStatusLbl.setText(res.message()));
            } catch (Exception ex) {
                Platform.runLater(() -> calendarStatusLbl.setText(ex.getMessage()));
            }
        }));

        Button exportJsonBtn = new Button("Export Full Backup (JSON)");
        exportJsonBtn.getStyleClass().add("secondary-btn");
        exportJsonBtn.setOnAction(e -> exportJson());

        Button signOutBtn = new Button("Sign Out");
        signOutBtn.getStyleClass().add("secondary-btn");
        signOutBtn.setOnAction(e -> {
            apiClient.signOut();
            onSignedOut.run();
        });

        Button deleteAccBtn = new Button("Delete Account Permanently");
        deleteAccBtn.getStyleClass().add("danger-btn");
        deleteAccBtn.setOnAction(e -> confirmDeleteAccount());

        privacyStatusLbl.setWrapText(true);
        privacyStatusLbl.getStyleClass().add("muted-label");

        privCard.getChildren().addAll(
                pTitle, calendarStatusLbl, syncCalBtn,
                localOnlyCheck, pinField,
                new FlowPane(10, 8, savePrivBtn, exportJsonBtn),
                privacyStatusLbl,
                new FlowPane(10, 8, signOutBtn, deleteAccBtn)
        );

        rootBox.getChildren().addAll(title, aiCard, formCard, notifCard, privCard);
    }

    public final void loadProfile() {
        Thread.startVirtualThread(() -> {
            try {
                ProfileResponse profile = apiClient.getProfile();
                NotificationPrefDto np = apiClient.getNotificationPrefs();
                CalendarStatusResponse cs = apiClient.getCalendarStatus();
                PrivacySettingsResponse ps = apiClient.getPrivacySettings();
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
                    themeSwitcher.syncSelection(QuitterTheme.getMode());
                    aiSummaryLabel.setText(u.aiProfileSummary() != null ? u.aiProfileSummary() : "");

                    notifWater.setSelected(np.waterEnabled());
                    notifJournal.setSelected(np.journalingEnabled());
                    notifExercise.setSelected(np.exerciseEnabled());
                    notifMeditation.setSelected(np.meditationEnabled());
                    notifCraving.setSelected(np.cravingRiskEnabled());
                    notifSleep.setSelected(np.sleepEnabled());
                    waterFreqField.setText(String.valueOf(np.waterFrequencyMinutes()));
                    quietStartField.setText(np.quietHoursStart().toString());
                    quietEndField.setText(np.quietHoursEnd().toString());

                    calendarStatusLbl.setText(cs.connected()
                            ? "Google Calendar connected: " + cs.connectedEmail()
                            : (cs.oauthConfigured() ? "Google OAuth ready to connect." : "Google OAuth optional (use .ics export in Analytics anytime)."));
                    localOnlyCheck.setSelected(ps.localOnlyMode());
                    privacyStatusLbl.setText(ps.pinEnabled() ? "Private Mode PIN is active." : "No Private Mode PIN set.");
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
                        nameField.getText().trim(), age, occupationField.getText().trim(), routineBox.getValue(),
                        "English", null, null, triggersField.getText().trim(), traitsField.getText().trim(),
                        interestsField.getText().trim(), goalsField.getText().trim(),
                        aiConsentCheck.isSelected(), QuitterTheme.isEffectiveDark()));
                Platform.runLater(() -> statusLabel.setText("Profile saved to database!"));
            } catch (Exception ex) {
                Platform.runLater(() -> statusLabel.setText("Error: " + ex.getMessage()));
            }
        });
    }

    private void saveNotifications() {
        Thread.startVirtualThread(() -> {
            try {
                apiClient.updateNotificationPrefs(new NotificationPrefDto(
                        notifJournal.isSelected(), notifWater.isSelected(), notifExercise.isSelected(),
                        notifMeditation.isSelected(), true, notifSleep.isSelected(),
                        notifCraving.isSelected(), true,
                        Integer.parseInt(waterFreqField.getText().trim()),
                        LocalTime.parse(quietStartField.getText().trim()),
                        LocalTime.parse(quietEndField.getText().trim())
                ));
                Platform.runLater(() -> remindersListBox.getChildren().setAll(new Label("Notification preferences saved!")));
            } catch (Exception ex) {
                Platform.runLater(() -> remindersListBox.getChildren().setAll(new Label(ex.getMessage())));
            }
        });
    }

    private void generateSmartReminders() {
        Thread.startVirtualThread(() -> {
            try {
                List<ReminderDto> list = apiClient.generateSmartReminders();
                Platform.runLater(() -> {
                    remindersListBox.getChildren().clear();
                    for (ReminderDto r : list) {
                        Label lbl = new Label("• [" + r.scheduledTime() + "] " + r.message());
                        lbl.setWrapText(true);
                        remindersListBox.getChildren().add(lbl);
                    }
                });
            } catch (Exception ignored) {}
        });
    }

    private void savePrivacy() {
        Thread.startVirtualThread(() -> {
            try {
                PrivacySettingsResponse res = apiClient.updatePrivacySettings(new PrivacySettingsRequest(
                        localOnlyCheck.isSelected(),
                        pinField.getText(),
                        false
                ));
                Platform.runLater(() -> {
                    pinField.clear();
                    privacyStatusLbl.setText("Saved! Local-only: " + res.localOnlyMode() + " · PIN enabled: " + res.pinEnabled());
                });
            } catch (Exception ex) {
                Platform.runLater(() -> privacyStatusLbl.setText(ex.getMessage()));
            }
        });
    }

    private void exportJson() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export Quitter Full Backup (JSON)");
        fc.setInitialFileName("quitter-backup.json");
        File file = fc.showSaveDialog(getScene().getWindow());
        if (file == null) return;
        Thread.startVirtualThread(() -> {
            try {
                byte[] bytes = apiClient.downloadJsonBackup();
                Files.write(file.toPath(), bytes);
                Platform.runLater(() -> privacyStatusLbl.setText("Backup exported to " + file.getAbsolutePath()));
            } catch (Exception ex) {
                Platform.runLater(() -> privacyStatusLbl.setText(ex.getMessage()));
            }
        });
    }

    private void confirmDeleteAccount() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete your Quitter account and all stored logs permanently?",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                Thread.startVirtualThread(() -> {
                    apiClient.deleteAccount();
                    Platform.runLater(onSignedOut);
                });
            }
        });
    }
}
