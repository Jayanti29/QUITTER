package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.AchievementBundle;
import com.quitter.desktop.model.ApiModels.BadgeStatus;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

/**
 * Achievements & Milestones gallery (relapses never revoke earned badges).
 */
public class AchievementsView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
    private final Label summaryLabel = new Label();
    private final Label supportiveNote = new Label();
    private final FlowPane badgesPane = new FlowPane(14, 14);

    public AchievementsView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);

        Label title = new Label("Achievements & Milestones");
        title.getStyleClass().add("section-title");
        summaryLabel.getStyleClass().add("card-title");
        supportiveNote.getStyleClass().add("card-lavender");
        supportiveNote.setWrapText(true);

        rootBox.getChildren().addAll(title, summaryLabel, supportiveNote, badgesPane);
        refresh();
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                AchievementBundle b = apiClient.getAchievements();
                Platform.runLater(() -> {
                    summaryLabel.setText(String.format("Unlocked %d of %d milestones", b.unlockedCount(), b.totalCount()));
                    supportiveNote.setText(b.supportiveNote());
                    badgesPane.getChildren().clear();
                    for (BadgeStatus badge : b.badges()) {
                        VBox card = new VBox(6);
                        card.getStyleClass().add(badge.unlocked() ? "card-pink" : "card");
                        card.setPrefWidth(260);
                        Label t = new Label(badge.title());
                        t.getStyleClass().add("card-title");
                        Label d = new Label(badge.description());
                        d.setWrapText(true);
                        d.getStyleClass().add("muted-label");
                        Label st = new Label(badge.unlocked() ? "Unlocked 🌸" : "In Progress");
                        st.getStyleClass().add(badge.unlocked() ? "status-pill-free" : "status-pill-nodata");
                        card.getChildren().addAll(t, d, st);
                        badgesPane.getChildren().add(card);
                    }
                });
            } catch (Exception ignored) {}
        });
    }
}
