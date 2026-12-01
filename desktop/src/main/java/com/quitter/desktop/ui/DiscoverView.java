package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.ActivityRecommendation;
import com.quitter.desktop.model.ApiModels.DailyDiscoverBundle;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;

/**
 * Discover Yourself: Personality-aware Boredom Buster & "I'm bored. Surprise me!" engine.
 */
public class DiscoverView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
    private final ComboBox<Integer> timeBox = new ComboBox<>();
    private final VBox surpriseBox = new VBox(6);
    private final FlowPane cardsPane = new FlowPane(14, 14);

    public DiscoverView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Discover Yourself · Boredom Buster");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Personalized hobbies, creative challenges, books, and fresh-air ideas based on your personality and available time.");
        sub.setWrapText(true);
        sub.getStyleClass().add("muted-label");

        timeBox.getItems().addAll(15, 20, 30, 45);
        timeBox.setValue(30);
        timeBox.setOnAction(e -> refresh());

        Button surpriseBtn = new Button("I'm bored. Surprise me! ✨");
        surpriseBtn.getStyleClass().add("primary-btn");
        surpriseBtn.setOnAction(e -> triggerSurprise());

        HBox controls = new HBox(12, new Label("Available time (mins):"), timeBox, surpriseBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        surpriseBox.getStyleClass().add("card-pink");
        surpriseBox.setVisible(false);
        surpriseBox.setManaged(false);

        rootBox.getChildren().addAll(title, sub, controls, surpriseBox, cardsPane);
    }

    public final void refresh() {
        int mins = timeBox.getValue() != null ? timeBox.getValue() : 30;
        Thread.startVirtualThread(() -> {
            try {
                DailyDiscoverBundle bundle = apiClient.getDailyDiscover(mins);
                Platform.runLater(() -> renderBundle(bundle));
            } catch (Exception ex) {
                Platform.runLater(() -> cardsPane.getChildren().setAll(new Label(ex.getMessage())));
            }
        });
    }

    private void triggerSurprise() {
        int mins = timeBox.getValue() != null ? timeBox.getValue() : 30;
        Thread.startVirtualThread(() -> {
            try {
                ActivityRecommendation rec = apiClient.surpriseMe(mins);
                Platform.runLater(() -> {
                    surpriseBox.getChildren().setAll(
                            new Label("Surprise Mini Mission · " + rec.title()) {{ getStyleClass().add("card-title"); }},
                            new Label(rec.description() + " (" + rec.timeMinutes() + " min · " + rec.approximateCost() + ")") {{ setWrapText(true); }},
                            new Label("Why it fits you: " + rec.whyRecommended()) {{ getStyleClass().add("muted-label"); setWrapText(true); }}
                    );
                    surpriseBox.setVisible(true);
                    surpriseBox.setManaged(true);
                });
            } catch (Exception ignored) {}
        });
    }

    private void renderBundle(DailyDiscoverBundle b) {
        cardsPane.getChildren().clear();
        List<ActivityRecommendation> items = List.of(
                b.newHobby(), b.bookRecommendation(), b.physicalActivity(),
                b.creativeChallenge(), b.learningChallenge(), b.socialOrOutdoor()
        );
        for (ActivityRecommendation r : items) {
            VBox card = new VBox(8);
            card.getStyleClass().add("card");
            card.setPrefWidth(310);

            Label cat = new Label(r.category().toUpperCase());
            cat.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #D88FB6;");
            Label t = new Label(r.title());
            t.getStyleClass().add("card-title");
            t.setWrapText(true);
            Label desc = new Label(r.description());
            desc.setWrapText(true);
            Label meta = new Label(String.format("%d min · Cost: %s · Difficulty: %s", r.timeMinutes(), r.approximateCost(), r.difficulty()));
            meta.getStyleClass().add("muted-label");
            Label why = new Label("Why: " + r.whyRecommended());
            why.setWrapText(true);
            why.getStyleClass().add("muted-label");

            card.getChildren().addAll(cat, t, desc, meta, why);
            if (r.externalResourceUrl() != null && !r.externalResourceUrl().isBlank()) {
                Hyperlink link = new Hyperlink("Official resource");
                link.setOnAction(e -> openUrl(r.externalResourceUrl()));
                card.getChildren().add(link);
            }
            cardsPane.getChildren().add(card);
        }
    }

    private void openUrl(String url) {
        try {
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI.create(url));
        } catch (Exception ignored) {}
    }
}
