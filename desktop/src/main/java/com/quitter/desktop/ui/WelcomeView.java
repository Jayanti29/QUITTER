package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.AuthResponse;
import com.quitter.desktop.model.ApiModels.LoginRequest;
import com.quitter.desktop.service.QuitterApiClient;
import com.quitter.desktop.ui.QuitterTheme.ThemeMode;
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
 * Welcome screen ("Ready to bloom again?") + Sign In card + System/Light/Dark theme switcher.
 */
public class WelcomeView extends StackPane {

    private final QuitterApiClient apiClient;
    private final Consumer<AuthResponse> onAuthenticated;
    private final Runnable onStartOnboarding;

    private final VBox signInBox = new VBox(12);
    private final Label statusLabel = new Label();

    public WelcomeView(
            QuitterApiClient apiClient,
            Runnable onStartOnboarding,
            Consumer<AuthResponse> onAuthenticated,
            Consumer<ThemeMode> onThemeModeChanged) {
        this.apiClient = apiClient;
        this.onStartOnboarding = onStartOnboarding;
        this.onAuthenticated = onAuthenticated;

        getStyleClass().add("welcome-root");

        Pane decorations = createFloatingDecorations();

        VBox heroCard = new VBox(16);
        heroCard.getStyleClass().add("card");
        heroCard.setMaxWidth(560);
        heroCard.setAlignment(Pos.CENTER);
        heroCard.setPadding(new Insets(32));

        Label badge = new Label("YOUR PERSONAL WELLNESS COMPANION");
        badge.getStyleClass().add("pill-badge");

        Label appName = new Label("quitter");
        appName.getStyleClass().add("hero-title");

        Label motto = new Label("Ready to bloom again? 🌷");
        motto.getStyleClass().add("accent-label");
        motto.setStyle("-fx-font-size: 22px;");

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

        FlowPane actions = new FlowPane(12, 10, getStartedBtn, signInToggleBtn);
        actions.setAlignment(Pos.CENTER);

        buildSignInBox();
        signInBox.setVisible(false);
        signInBox.setManaged(false);

        Hyperlink helpLink = new Hyperlink("Need immediate support? Get Professional Help (India Quitline 1800-11-2356)");
        helpLink.setWrapText(true);
        helpLink.setOnAction(e -> SupportHelpDialog.show(apiClient, QuitterTheme.isEffectiveDark()));

        ThemeSwitcherControl themeSwitcher = new ThemeSwitcherControl(onThemeModeChanged);
        themeSwitcher.setMaxWidth(260);

        heroCard.getChildren().addAll(badge, appName, motto, subtext, actions, signInBox, helpLink, themeSwitcher);

        StackPane centerHolder = new StackPane(heroCard);
        centerHolder.setPadding(new Insets(28));
        centerHolder.setAlignment(Pos.CENTER);

        ScrollPane scroll = new ScrollPane(centerHolder);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);

        getChildren().addAll(decorations, scroll);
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
        statusLabel.getStyleClass().add("error-label");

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
        Circle c1 = floatingCircle(110, 120, 75, "#F6DCEB", 0.38, 14);
        Circle c2 = floatingCircle(820, 160, 95, "#CDBBEF", 0.25, -18);
        Circle c3 = floatingCircle(180, 560, 60, "#A9D7B5", 0.22, 12);
        Circle c4 = floatingCircle(760, 540, 80, "#F6DCEB", 0.30, -14);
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
