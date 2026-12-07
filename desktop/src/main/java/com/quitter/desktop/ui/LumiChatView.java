package com.quitter.desktop.ui;

import com.quitter.desktop.model.ApiModels.*;
import com.quitter.desktop.service.QuitterApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Clean, uncluttered Talk to Lumi view with expandable Trigger Patterns & Weekly Insights.
 */
public class LumiChatView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(16);
    private final VBox messagesBox = new VBox(10);
    private final TextField inputField = new TextField();
    private final Button sendBtn = new Button("Send ♡");

    private final VBox triggersBox = new VBox(8);
    private final VBox weeklyReportBox = new VBox(8);

    public LumiChatView(QuitterApiClient apiClient) {
        this.apiClient = apiClient;
        setFitToWidth(true);
        rootBox.setPadding(new Insets(26));
        setContent(rootBox);
        buildLayout();
        refresh();
    }

    private void buildLayout() {
        Label title = new Label("Talk to Lumi ✨");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Your calm, judgment-free companion.");
        sub.getStyleClass().add("muted-label");

        VBox chatCard = new VBox(12);
        chatCard.getStyleClass().add("card");
        ScrollPane chatScroll = new ScrollPane(messagesBox);
        chatScroll.setFitToWidth(true);
        chatScroll.setPrefHeight(280);

        inputField.setPromptText("Tell Lumi how you feel...");
        inputField.setOnAction(e -> sendMessage());
        sendBtn.getStyleClass().add("primary-btn");
        sendBtn.setOnAction(e -> sendMessage());

        FlowPane quickPrompts = new FlowPane(8, 8);
        for (String q : List.of("I'm feeling bored", "I'm anxious right now", "I slipped and smoked")) {
            Button qb = new Button(q);
            qb.getStyleClass().add("secondary-btn");
            qb.setOnAction(e -> {
                inputField.setText(q);
                sendMessage();
            });
            quickPrompts.getChildren().add(qb);
        }

        HBox inputRow = new HBox(10, inputField, sendBtn);
        HBox.setHgrow(inputField, Priority.ALWAYS);
        chatCard.getChildren().addAll(chatScroll, quickPrompts, inputRow);

        TitledPane triggerPane = new TitledPane("Trigger Patterns & Social Refusal Scripts", triggersBox);
        triggerPane.setExpanded(false);
        triggerPane.getStyleClass().add("card-lavender");

        TitledPane weeklyPane = new TitledPane("Weekly AI Summary", weeklyReportBox);
        weeklyPane.setExpanded(false);
        weeklyPane.getStyleClass().add("card-pink");

        rootBox.getChildren().addAll(title, sub, chatCard, triggerPane, weeklyPane);
    }

    public final void refresh() {
        Thread.startVirtualThread(() -> {
            try {
                List<ChatMessageDto> history = apiClient.getLumiChatHistory();
                TriggerAnalysisBundle triggers = apiClient.getTriggerAnalysis();
                WeeklyAiReportResponse weekly = apiClient.getWeeklyAiReport();
                Platform.runLater(() -> {
                    renderMessages(history);
                    renderTriggers(triggers);
                    renderWeekly(weekly);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> messagesBox.getChildren().setAll(new Label("Could not load Lumi: " + ex.getMessage())));
            }
        });
    }

    private void renderMessages(List<ChatMessageDto> history) {
        messagesBox.getChildren().clear();
        if (history.isEmpty()) {
            Label intro = new Label("Lumi: Hi! 🌷 Tell me whenever you feel bored, stressed, or just want a calm check-in.");
            intro.setWrapText(true);
            intro.getStyleClass().add("card-lavender");
            messagesBox.getChildren().add(intro);
            return;
        }
        for (ChatMessageDto m : history) {
            boolean isUser = "USER".equalsIgnoreCase(m.role());
            Label bubble = new Label((isUser ? "You: " : "Lumi: ") + m.content());
            bubble.setWrapText(true);
            bubble.getStyleClass().add(isUser ? "chat-bubble-user" : "chat-bubble-lumi");
            HBox row = new HBox(bubble);
            row.setAlignment(isUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            messagesBox.getChildren().add(row);
        }
    }

    private void renderTriggers(TriggerAnalysisBundle bundle) {
        triggersBox.getChildren().clear();
        if (bundle.insights().isEmpty()) {
            Label empty = new Label("Log a few entries to unlock personalized trigger patterns.");
            empty.getStyleClass().add("muted-label");
            triggersBox.getChildren().add(empty);
        } else {
            for (TriggerInsightDto ins : bundle.insights()) {
                Label l = new Label(String.format("• %s (%d): %s", ins.triggerName(), ins.occurrences(), ins.suggestedResponse()));
                l.setWrapText(true);
                triggersBox.getChildren().add(l);
            }
        }
        if (!bundle.timetableInterventions().isEmpty()) {
            TimetableInterventionDto iv = bundle.timetableInterventions().getFirst();
            Label l = new Label("⏰ " + iv.timeSlot() + ": " + iv.suggestedRoutine());
            l.setWrapText(true);
            l.setStyle("-fx-font-weight: bold;");
            triggersBox.getChildren().add(l);
        }
        Label socialHdr = new Label("Refusal Scripts");
        socialHdr.setStyle("-fx-font-weight: bold; -fx-padding: 4 0 0 0;");
        triggersBox.getChildren().add(socialHdr);
        for (SocialRefusalScript s : bundle.socialScripts()) {
            Label l = new Label("— " + s.scenario() + ": " + s.script());
            l.setWrapText(true);
            triggersBox.getChildren().add(l);
        }
        Label disc = new Label(bundle.disclaimer());
        disc.setWrapText(true);
        disc.getStyleClass().add("muted-label");
        disc.setStyle("-fx-font-size: 11px;");
        triggersBox.getChildren().add(disc);
    }

    private void renderWeekly(WeeklyAiReportResponse w) {
        weeklyReportBox.getChildren().clear();
        Label stats = new Label(String.format(
                "%s – %s · Smoked: %d · Smoke-free days: %d · Resisted: %d",
                w.weekStart(), w.weekEnd(), w.weeklyCigarettes(), w.totalSmokeFreeDays(), w.cravingsResisted()));
        stats.setWrapText(true);
        stats.setStyle("-fx-font-weight: bold;");
        Label nar = new Label(w.narrativeSummary());
        nar.setWrapText(true);
        Label next = new Label("Next focus: " + w.nextWeekGentlePlan());
        next.setWrapText(true);
        next.getStyleClass().add("muted-label");
        weeklyReportBox.getChildren().addAll(stats, nar, next);
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        inputField.clear();
        sendBtn.setDisable(true);
        Thread.startVirtualThread(() -> {
            try {
                apiClient.sendLumiChat(text);
                List<ChatMessageDto> history = apiClient.getLumiChatHistory();
                Platform.runLater(() -> {
                    sendBtn.setDisable(false);
                    renderMessages(history);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> sendBtn.setDisable(false));
            }
        });
    }
}
