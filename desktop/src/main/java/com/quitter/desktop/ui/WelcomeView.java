package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.AuthResponse;
import com.quitter.desktop.model.ApiModels.LoginRequest;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * Screen 01 · Welcome ("Ready to bloom again?") + clean Sign In card.
 */
public class WelcomeView extends StackPane {

    private final QuitterApiClient apiClient;
    private final boolean darkMode;
    private final Consumer<AuthResponse> onAuthenticated;
    private final Runnable onStartOnboarding;
    private final Consumer<Boolean> onToggleDarkMode;

    private final VBox signInBox = new VBox(12);
    private final Label statusLabel = new Label();

    public WelcomeView(
            QuitterApiClient apiClient,
            boolean darkMode,
            Runnable onStartOnboarding,
            Consumer<AuthResponse> onAuthenticated,
            Consumer<Boolean> onToggleDarkMode) {
        this.apiClient = apiClient;
        this.darkMode = darkMode;
        this.onStartOnboarding = onStartOnboarding;
        this.onAuthenticated = onAuthenticated;
        this.onToggleDarkMode = onToggleDarkMode;

        getStyleClass().add("welcome-root");
        setPadding(new Insets(32));

        Pane decorations = createFloatingDecorations();

        VBox heroCard = new VBox(18);
        heroCard.getStyleClass().add("card");
        heroCard.setMaxWidth(560);
        heroCard.setAlignment(Pos.CENTER);
        heroCard.setPadding(new Insets(36));

        Label badge = new Label("YOUR PERSONAL WELLNESS COMPANION");
        badge.setStyle("-fx-background-color: #F6DCEB; -fx-text-fill: #51465B; -fx-padding: 6 14 6 14; -fx-background-radius: 999; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label appName = new Label("quitter");
        appName.getStyleClass().add("hero-title");

        Label motto = new Label("Ready to bloom again? 🌷");
        motto.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #D88FB6;");

        Label subtext = new Label("You don't have to change your whole life today. Just take the first step.\nYour journey. Your pace. Your comeback.");
        subtext.setWrapText(true);
        subtext.setStyle("-fx-text-alignment: center; -fx-font-size: 14px;");
        subtext.getStyleClass().add("muted-label");

        Button getStartedBtn = new Button("Get Started ♡");
        getStartedBtn.getStyleClass().add("primary-btn");
        getStartedBtn.setOnAction(e -> onStartOnboarding.run());

        Button signInToggleBtn = new Button("Sign In");
        signInToggleBtn.getStyleClass().add("secondary-btn");
        signInToggleBtn.setOnAction(e -> {
            signInBox.setVisible(!signInBox.isVisible());
            signInBox.setManaged(!signInBox.isManaged());
        });

        HBox actions = new HBox(12, getStartedBtn, signInToggleBtn);
        actions.setAlignment(Pos.CENTER);

        buildSignInBox();
        signInBox.setVisible(false);
        signInBox.setManaged(false);

        Hyperlink helpLink = new Hyperlink("Need immediate support? Get Professional Help (India Quitline 1800-11-2356)");
        helpLink.setOnAction(e -> SupportHelpDialog.show(apiClient, this.darkMode));

        ToggleButton themeBtn = new ToggleButton(darkMode ? "☀ Light Mode" : "🌙 Dark Mode");
        themeBtn.setSelected(darkMode);
        themeBtn.getStyleClass().add("chip-toggle");
        themeBtn.setOnAction(e -> onToggleDarkMode.accept(themeBtn.isSelected()));

        heroCard.getChildren().addAll(badge, appName, motto, subtext, actions, signInBox, helpLink, themeBtn);
        getChildren().addAll(decorations, heroCard);
    }

    private void buildSignInBox() {
        signInBox.getStyleClass().add("card-lavender");
        signInBox.setMaxWidth(420);

        Label title = new Label("Welcome back 🌸");
        title.getStyleClass().add("card-title");

        TextField emailField = new TextField();
        emailField.setPromptText("Email address");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        Button submitBtn = new Button("Sign In to Quitter");
        submitBtn.getStyleClass().add("primary-btn");
        submitBtn.setMaxWidth(Double.MAX_VALUE);

        statusLabel.setWrapText(true);
        statusLabel.setStyle("-fx-text-fill: #9B3B6B; -fx-font-size: 12px;");

        submitBtn.setOnAction(e -> {
            String email = emailField.getText().trim();
            String password = passwordField.getText();
            if (email.isEmpty() || password.isEmpty()) {
                statusLabel.setText("Please enter both your email and password.");
                return;
            }
            submitBtn.setDisable(true);
            statusLabel.setText("Signing in gently...");
            Thread.startVirtualThread(() -> {
                try {
                    AuthResponse res = apiClient.login(new LoginRequest(email, password));
                    Platform.runLater(() -> onAuthenticated.accept(res));
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        submitBtn.setDisable(false);
                        statusLabel.setText(ex.getMessage());
                    });
                }
            });
        });

        signInBox.getChildren().addAll(title, emailField, passwordField, submitBtn, statusLabel);
    }

    private Pane createFloatingDecorations() {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);
        Circle c1 = floatingCircle(110, 120, 75, "#F6DCEB", 0.55, 14);
        Circle c2 = floatingCircle(820, 160, 95, "#CDBBEF", 0.35, -18);
        Circle c3 = floatingCircle(180, 560, 60, "#A9D7B5", 0.30, 12);
        Circle c4 = floatingCircle(760, 540, 80, "#F6DCEB", 0.45, -14);
        pane.getChildren().addAll(c1, c2, c3, c4);
        return pane;
    }

    private Circle floatingCircle(double x, double y, double r, String hex, double opacity, double dy) {
        Circle circle = new Circle(x, y, r, Color.web(hex, opacity));
        TranslateTransition tt = new TranslateTransition(Duration.seconds(4), circle);
        tt.setByY(dy);
        tt.setAutoReverse(true);
        tt.setCycleCount(TranslateTransition.INDEFINITE);
        tt.play();
        return circle;
    }
}
