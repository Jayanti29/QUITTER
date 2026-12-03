package com.quitter.desktop;

import com.quitter.desktop.model.ApiModels.AuthResponse;
import com.quitter.desktop.model.ApiModels.ProfileResponse;
import com.quitter.desktop.service.QuitterApiClient;
import com.quitter.desktop.ui.MainShellView;
import com.quitter.desktop.ui.OnboardingWizardView;
import com.quitter.desktop.ui.QuitterTheme;
import com.quitter.desktop.ui.QuitterTheme.ThemeMode;
import com.quitter.desktop.ui.WelcomeView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class QuitterDesktopApp extends Application {

    private Stage primaryStage;
    private Scene scene;
    private QuitterApiClient apiClient;
    private String currentUserName = "Friend";

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        String baseUrl = System.getProperty("quitter.api.url", "http://localhost:8080");
        this.apiClient = new QuitterApiClient(baseUrl);

        stage.setTitle("Quitter · A little better, every single day");
        stage.setMinWidth(860);
        stage.setMinHeight(600);

        showWelcome();
        stage.show();
    }

    private void showWelcome() {
        WelcomeView welcome = new WelcomeView(
                apiClient,
                this::showOnboarding,
                this::handleAuthSuccess,
                this::onThemeModeChanged
        );
        setRoot(welcome);
    }

    private void showOnboarding() {
        OnboardingWizardView wizard = new OnboardingWizardView(
                apiClient,
                QuitterTheme.isEffectiveDark(),
                this::showWelcome,
                this::handleOnboardingComplete
        );
        setRoot(wizard);
    }

    private void handleAuthSuccess(AuthResponse auth) {
        this.currentUserName = auth.user().name();
        if (QuitterTheme.getMode() != ThemeMode.SYSTEM && auth.user().darkModeEnabled() != QuitterTheme.isEffectiveDark()) {
            QuitterTheme.setMode(auth.user().darkModeEnabled() ? ThemeMode.DARK : ThemeMode.LIGHT);
        }
        showMainShell();
    }

    private void handleOnboardingComplete(ProfileResponse profile) {
        this.currentUserName = profile.user().name();
        showMainShell();
    }

    private void showMainShell() {
        MainShellView shell = new MainShellView(
                apiClient,
                currentUserName,
                this::onThemeModeChanged,
                this::showWelcome
        );
        setRoot(shell);
    }

    private void onThemeModeChanged(ThemeMode mode) {
        QuitterTheme.apply(scene, mode);
    }

    private void setRoot(Parent root) {
        if (scene == null) {
            scene = new Scene(root, 1140, 740);
            primaryStage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
        QuitterTheme.apply(scene);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
