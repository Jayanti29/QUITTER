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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Interactive 5-Screen Onboarding Flow:
 * 1. Welcome & Account
 * 2. Your Profile
 * 3. Understand Your Habits
 * 4. Personality & Interests
 * 5. Your Goals & AI Consent
 */
public class OnboardingWizardView extends StackPane {

    private final QuitterApiClient apiClient;
    private final boolean darkMode;
    private final Runnable onBackToWelcome;
    private final Consumer<ProfileResponse> onCompleted;

    private int step = 1;
    private final VBox card = new VBox(16);
    private final Label stepBadge = new Label("STEP 1 OF 5");
    private final ProgressBar progressBar = new ProgressBar(0.2);
    private final StackPane stepContainer = new StackPane();
    private final Label errorLabel = new Label();
    private final Button backBtn = new Button("Back");
    private final Button nextBtn = new Button("Continue ♡");

    // Step 1 fields
    private final TextField nameField = new TextField();
    private final TextField emailField = new TextField();
    private final PasswordField passwordField = new PasswordField();

    // Step 2 fields
    private final TextField ageField = new TextField();
    private final TextField occupationField = new TextField();
    private final ComboBox<String> routineBox = new ComboBox<>();
    private final TextField wakeTimeField = new TextField("06:30");
    private final TextField sleepTimeField = new TextField("22:30");

    // Step 3 fields
    private final ToggleGroup cigBracketGroup = new ToggleGroup();
    private final TextField exactDailyField = new TextField();
    private final TextField pricePerCigField = new TextField();
    private final TextField yearsSmokingField = new TextField();
    private final TextField approachField = new TextField();
    private final DatePicker quitDatePicker = new DatePicker(LocalDate.now());
    private final List<ToggleButton> triggerChips = new ArrayList<>();

    // Step 4 fields
    private final List<ToggleButton> personalityChips = new ArrayList<>();
    private final List<ToggleButton> interestChips = new ArrayList<>();

    // Step 5 fields
    private final List<ToggleButton> goalChips = new ArrayList<>();
    private final CheckBox aiConsentCheck = new CheckBox("Allow Lumi AI to personalize support using my profile and logs (never diagnoses medical conditions).");

    public OnboardingWizardView(
            QuitterApiClient apiClient,
            boolean darkMode,
            Runnable onBackToWelcome,
            Consumer<ProfileResponse> onCompleted) {
        this.apiClient = apiClient;
        this.darkMode = darkMode;
        this.onBackToWelcome = onBackToWelcome;
        this.onCompleted = onCompleted;

        getStyleClass().add("welcome-root");
        setPadding(new Insets(28));

        card.getStyleClass().add("card");
        card.setMaxWidth(680);
        card.setPadding(new Insets(28));

        stepBadge.getStyleClass().add("pill-badge-lavender");
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(8);

        errorLabel.setWrapText(true);
        errorLabel.getStyleClass().add("error-label");

        backBtn.getStyleClass().add("secondary-btn");
        nextBtn.getStyleClass().add("primary-btn");
        backBtn.setOnAction(e -> handleBack());
        nextBtn.setOnAction(e -> handleNext());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox navRow = new HBox(12, backBtn, spacer, nextBtn);
        navRow.setAlignment(Pos.CENTER_LEFT);

        ScrollPane scroll = new ScrollPane(stepContainer);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(420);

        card.getChildren().addAll(stepBadge, progressBar, scroll, errorLabel, navRow);
        getChildren().add(card);

        initControls();
        renderStep();
    }

    private void initControls() {
        nameField.setPromptText("What should we call you?");
        emailField.setPromptText("Email address");
        passwordField.setPromptText("Create a password (min 6 characters)");

        ageField.setPromptText("Enter your age");
        occupationField.setPromptText("Student / Work / Other");
        exactDailyField.setPromptText("Cigarettes per day");
        pricePerCigField.setPromptText("Price per cigarette (₹)");
        yearsSmokingField.setPromptText("Years smoking (optional)");
        approachField.setPromptText("e.g. Gradual & Mindful");
        routineBox.getItems().addAll("College", "Work", "Both", "Other");
        routineBox.setValue("College");

        for (String trigger : List.of("After meals", "When bored", "During anxiety", "While studying", "With friends", "When drinking tea/coffee", "When alone")) {
            triggerChips.add(createChip(trigger));
        }

        for (String trait : List.of("Creative and imaginative", "Ambitious and career-focused", "Introverted and independent",
                "Social and adventurous", "Emotional and sensitive", "Curious and love learning", "Overthinker", "Love aesthetics and organisation")) {
            personalityChips.add(createChip(trait));
        }

        for (String interest : List.of("Reading", "Coding", "Photography", "Fitness", "Music", "Art", "Writing", "Cooking", "Learning new skills")) {
            interestChips.add(createChip(interest));
        }

        for (String goal : List.of("Quit smoking completely", "Reduce anxiety and overthinking",
                "Improve stamina and fitness", "Learn new things", "Save money", "Improve sleep", "Build discipline")) {
            goalChips.add(createChip(goal));
        }

        aiConsentCheck.setSelected(true);
        aiConsentCheck.setWrapText(true);
    }

    private ToggleButton createChip(String text) {
        ToggleButton tb = new ToggleButton(text);
        tb.getStyleClass().add("chip-toggle");
        return tb;
    }

    private void renderStep() {
        errorLabel.setText("");
        stepBadge.setText("STEP " + step + " OF 5");
        progressBar.setProgress(step / 5.0);
        backBtn.setText(step == 1 ? "Welcome Screen" : "Back");
        nextBtn.setText(step == 5 ? "Complete & Bloom ♡" : "Continue ♡");

        VBox content = switch (step) {
            case 1 -> buildStep1();
            case 2 -> buildStep2();
            case 3 -> buildStep3();
            case 4 -> buildStep4();
            default -> buildStep5();
        };
        stepContainer.getChildren().setAll(content);
    }

    private VBox buildStep1() {
        Label title = new Label("SCREEN 01 · READY TO BLOOM AGAIN? 🌷");
        title.getStyleClass().add("section-title");
        Label sub = new Label("You don't have to change your whole life today. Let's create your private Quitter space.");
        sub.setWrapText(true);
        sub.getStyleClass().add("muted-label");

        VBox box = new VBox(12,
                title, sub,
                new Label("What should we call you?"), nameField,
                new Label("Email"), emailField,
                new Label("Password"), passwordField
        );
        box.setPadding(new Insets(6));
        return box;
    }

    private VBox buildStep2() {
        Label title = new Label("SCREEN 02 · LET'S GET TO KNOW YOU!");
        title.getStyleClass().add("section-title");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("Your age"), ageField);
        grid.addRow(1, new Label("Occupation"), occupationField);
        grid.addRow(2, new Label("Daily routine"), routineBox);
        grid.addRow(3, new Label("Wake-up time (HH:mm)"), wakeTimeField);
        grid.addRow(4, new Label("Sleep time (HH:mm)"), sleepTimeField);

        ColumnConstraints c1 = new ColumnConstraints(170);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        VBox box = new VBox(12, title, grid);
        box.setPadding(new Insets(6));
        return box;
    }

    private VBox buildStep3() {
        Label title = new Label("SCREEN 03 · UNDERSTAND YOUR HABITS");
        title.getStyleClass().add("section-title");

        Label q1 = new Label("How many cigarettes do you usually smoke each day?");
        FlowPane brackets = new FlowPane(8, 8);
        for (String label : List.of("1–2", "3–5", "6–10", "11–15", "15+")) {
            RadioButton rb = new RadioButton(label);
            rb.setToggleGroup(cigBracketGroup);
            rb.setOnAction(e -> exactDailyField.setText(switch (label) {
                case "1–2" -> "2";
                case "3–5" -> "5";
                case "6–10" -> "8";
                case "11–15" -> "12";
                default -> "16";
            }));
            if (label.equals("3–5")) rb.setSelected(true);
            brackets.getChildren().add(rb);
        }

        GridPane baselineGrid = new GridPane();
        baselineGrid.setHgap(12);
        baselineGrid.setVgap(8);
        baselineGrid.addRow(0, new Label("Exact daily baseline:"), exactDailyField);
        baselineGrid.addRow(1, new Label("Price per cigarette (₹):"), pricePerCigField);
        baselineGrid.addRow(2, new Label("Years smoking:"), yearsSmokingField);
        baselineGrid.addRow(3, new Label("Quitting approach:"), approachField);
        baselineGrid.addRow(4, new Label("Desired quit date:"), quitDatePicker);

        Label q2 = new Label("When do you usually feel like smoking?");
        FlowPane triggerFlow = new FlowPane(8, 8);
        triggerFlow.getChildren().addAll(triggerChips);

        VBox box = new VBox(12, title, q1, brackets, baselineGrid, q2, triggerFlow);
        box.setPadding(new Insets(6));
        return box;
    }

    private VBox buildStep4() {
        Label title = new Label("SCREEN 04 · WHAT MAKES YOU, YOU?");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Choose what describes you so Lumi can suggest activities you actually enjoy.");
        sub.setWrapText(true);
        sub.getStyleClass().add("muted-label");

        FlowPane traitsFlow = new FlowPane(8, 8);
        traitsFlow.getChildren().addAll(personalityChips);

        Label interestsTitle = new Label("Your interests");
        interestsTitle.getStyleClass().add("card-title");
        FlowPane interestsFlow = new FlowPane(8, 8);
        interestsFlow.getChildren().addAll(interestChips);

        VBox box = new VBox(12, title, sub, traitsFlow, interestsTitle, interestsFlow);
        box.setPadding(new Insets(6));
        return box;
    }

    private VBox buildStep5() {
        Label title = new Label("SCREEN 05 · YOUR GOALS");
        title.getStyleClass().add("section-title");
        Label sub = new Label("What are we working towards together?");
        sub.getStyleClass().add("muted-label");

        FlowPane goalsFlow = new FlowPane(8, 8);
        goalsFlow.getChildren().addAll(goalChips);

        VBox consentCard = new VBox(8, new Label("Privacy & Lumi AI Consent"), aiConsentCheck);
        consentCard.getStyleClass().add("card-lavender");

        VBox box = new VBox(14, title, sub, goalsFlow, consentCard);
        box.setPadding(new Insets(6));
        return box;
    }

    private void handleBack() {
        if (step <= 1) {
            onBackToWelcome.run();
        } else {
            step--;
            renderStep();
        }
    }

    private void handleNext() {
        if (step == 1) {
            if (nameField.getText().trim().isEmpty() || emailField.getText().trim().isEmpty() || passwordField.getText().length() < 6) {
                errorLabel.setText("Please enter your name, a valid email, and a password of at least 6 characters.");
                return;
            }
        }
        if (step < 5) {
            step++;
            renderStep();
            return;
        }
        submitOnboarding();
    }

    private void submitOnboarding() {
        int dailyCigs = parseInt(exactDailyField.getText(), 5);
        double pricePerCig = parseDouble(pricePerCigField.getText(), 20.0);
        Integer age = ageField.getText().isBlank() ? null : parseInt(ageField.getText(), 21);
        Integer years = yearsSmokingField.getText().isBlank() ? null : parseInt(yearsSmokingField.getText(), 1);
        LocalTime wake = parseTime(wakeTimeField.getText(), LocalTime.of(6, 30));
        LocalTime sleep = parseTime(sleepTimeField.getText(), LocalTime.of(22, 30));

        String triggers = collectSelected(triggerChips);
        String traits = collectSelected(personalityChips);
        String interests = collectSelected(interestChips);
        String goals = collectSelected(goalChips);

        nextBtn.setDisable(true);
        errorLabel.setText("Creating your profile and personalizing Lumi...");

        Thread.startVirtualThread(() -> {
            try {
                apiClient.register(new RegisterRequest(
                        nameField.getText().trim(),
                        emailField.getText().trim(),
                        passwordField.getText(),
                        age,
                        occupationField.getText().trim(),
                        routineBox.getValue(),
                        dailyCigs,
                        pricePerCig,
                        "₹",
                        quitDatePicker.getValue(),
                        wake,
                        sleep
                ));

                ProfileResponse profile = apiClient.completeOnboarding(new OnboardingRequest(
                        nameField.getText().trim(),
                        age,
                        occupationField.getText().trim(),
                        routineBox.getValue(),
                        "English",
                        wake,
                        sleep,
                        dailyCigs,
                        20,
                        pricePerCig,
                        "₹",
                        years,
                        triggers,
                        0,
                        triggers,
                        approachField.getText().trim(),
                        quitDatePicker.getValue(),
                        triggers,
                        traits,
                        interests,
                        goals,
                        aiConsentCheck.isSelected(),
                        darkMode
                ));

                Platform.runLater(() -> onCompleted.accept(profile));
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    nextBtn.setDisable(false);
                    errorLabel.setText(ex.getMessage());
                });
            }
        });
    }

    private String collectSelected(List<ToggleButton> buttons) {
        return buttons.stream()
                .filter(ToggleButton::isSelected)
                .map(ToggleButton::getText)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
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
