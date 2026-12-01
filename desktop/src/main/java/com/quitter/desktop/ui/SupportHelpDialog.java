package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.QuitlineResource;
import com.quitter.desktop.model.ApiModels.SupportBundle;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.net.URI;

/**
 * Permanent "Get Professional Help" modal displaying verified India quitlines & WHO guidance.
 */
public final class SupportHelpDialog {

    private SupportHelpDialog() {}

    public static void show(QuitterApiClient apiClient, boolean darkMode) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Quitter · Get Professional Help");

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.getStyleClass().add("welcome-root");
        root.setPrefWidth(540);

        Label title = new Label("Get Professional Help");
        title.getStyleClass().add("section-title");

        Label subtitle = new Label(
                "You never have to rely on willpower alone. Confidential, free cessation counselling is available:");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("muted-label");

        VBox cardsBox = new VBox(12);
        Label loading = new Label("Loading verified support resources...");
        cardsBox.getChildren().add(loading);

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("primary-btn");
        closeBtn.setOnAction(e -> stage.close());

        root.getChildren().addAll(title, subtitle, cardsBox, closeBtn);

        Scene scene = new Scene(root);
        QuitterTheme.apply(scene, darkMode);
        stage.setScene(scene);

        Thread.startVirtualThread(() -> {
            SupportBundle bundle;
            try {
                bundle = apiClient.getSupportResources();
            } catch (Exception ex) {
                bundle = fallbackBundle();
            }
            SupportBundle finalBundle = bundle;
            Platform.runLater(() -> {
                cardsBox.getChildren().clear();
                Label whoNote = new Label(finalBundle.guidanceNote());
                whoNote.setWrapText(true);
                whoNote.getStyleClass().add("card-lavender");
                cardsBox.getChildren().add(whoNote);

                for (QuitlineResource r : finalBundle.resources()) {
                    VBox card = new VBox(6);
                    card.getStyleClass().add("card");
                    Label rTitle = new Label(r.title());
                    rTitle.getStyleClass().add("card-title");
                    Label rPhone = new Label(r.phoneOrTiming());
                    rPhone.setStyle("-fx-font-weight: bold; -fx-text-fill: #D88FB6;");
                    Label rDesc = new Label(r.description());
                    rDesc.setWrapText(true);
                    rDesc.getStyleClass().add("muted-label");
                    Hyperlink link = new Hyperlink(r.officialUrl());
                    link.setOnAction(ev -> openUrl(r.officialUrl()));
                    card.getChildren().addAll(rTitle, rPhone, rDesc, link);
                    cardsBox.getChildren().add(card);
                }
                stage.sizeToScene();
            });
        });

        stage.showAndWait();
    }

    private static SupportBundle fallbackBundle() {
        return new SupportBundle(
                "Get Professional Help",
                "The WHO recommends behavioural support and appropriate evidence-based cessation treatment (such as nicotine replacement therapy discussed with a healthcare professional) rather than relying on willpower alone.",
                java.util.List.of(
                        new QuitlineResource(
                                "National Tobacco Quitline (India)",
                                "1800-11-2356 (Toll-Free)",
                                "Free telephone counselling through the Government of India's tobacco cessation programme.",
                                "https://ntcp.mohfw.gov.in/national_tobacco_quit_line_services"),
                        new QuitlineResource(
                                "NIMHANS Bengaluru Tobacco Quitline",
                                "Tuesday–Sunday, 8:00 AM–8:00 PM",
                                "Free, confidential counselling in English, Hindi, Kannada, and regional languages.",
                                "https://cam.nimhans.ac.in/quittobacco/")
                ));
    }

    private static void openUrl(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Exception ignored) {}
    }
}
