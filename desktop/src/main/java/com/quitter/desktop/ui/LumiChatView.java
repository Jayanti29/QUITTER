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
 * Talk to Lumi + Trigger Intelligence Engine + Social Trigger Refusal Planner + Weekly AI Report.
 */
public class LumiChatView extends ScrollPane {

    private final QuitterApiClient apiClient;
    private final VBox rootBox = new VBox(18);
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
        Label sub = new Label("Your gentle AI wellness companion — never judges relapses and never diagnoses medical conditions.");
        sub.setWrapText(true);
        sub.getStyleClass().add("muted-label");

        // Chat card
        VBox chatCard = new VBox(12);
        chatCard.getStyleClass().add("card");
        ScrollPane chatScroll = new ScrollPane(messagesBox);
        chatScroll.setFitToWidth(true);
        chatScroll.setPrefHeight(240);

        inputField.setPromptText("Tell Lumi how you feel (e.g. 'I feel bored after lunch' or 'I smoked today')...");
        inputField.setOnAction(e -> sendMessage());
        sendBtn.getStyleClass().add("primary-btn");
        sendBtn.setOnAction(e -> sendMessage());

        HBox quickPrompts = new HBox(8);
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

        // Trigger Intelligence card
        VBox triggerCard = new VBox(10);
        triggerCard.getStyleClass().add("card-lavender");
        Label tTitle = new Label("Trigger Intelligence Engine & Social Refusal Planner");
        tTitle.getStyleClass().add("card-title");
        triggerCard.getChildren().addAll(tTitle, triggersBox);

        // Weekly AI Report card
        VBox reportCard = new VBox(10);
        reportCard.getStyleClass().add("card-pink");
        Label rTitle = new Label("Weekly AI Insights & Next Week's Gentle Plan");
        rTitle.getStyleClass().add("card-title");
        reportCard.getChildren().addAll(rTitle, weeklyReportBox);

        rootBox.getChildren().addAll(title, sub, chatCard, triggerCard, reportCard);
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
            Label intro = new Label("Lumi: Hi there! 🌷 Tell me whenever you feel bored, stressed, or just want a calm check-in.");
            intro.setWrapText(true);
            intro.getStyleClass().add("card-lavender");
            messagesBox.getChildren().add(intro);
            return;
        }
        for (ChatMessageDto m : history) {
            boolean isUser = "USER".equalsIgnoreCase(m.role());
            Label bubble = new Label((isUser ? "You: " : "Lumi: ") + m.content());
            bubble.setWrapText(true);
            bubble.setStyle(isUser
                    ? "-fx-background-color: #F6DCEB; -fx-background-radius: 14; -fx-padding: 10;"
                    : "-fx-background-color: #E9E1F8; -fx-background-radius: 14; -fx-padding: 10;");
            HBox row = new HBox(bubble);
            row.setAlignment(isUser ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            messagesBox.getChildren().add(row);
        }
    }

    private void renderTriggers(TriggerAnalysisBundle bundle) {
        triggersBox.getChildren().clear();
        Label disc = new Label(bundle.disclaimer());
        disc.setWrapText(true);
        disc.getStyleClass().add("muted-label");
        triggersBox.getChildren().add(disc);

        for (TriggerInsightDto ins : bundle.insights()) {
            Label l = new Label(String.format("• %s (%d log(s)): %s → Try: %s",
                    ins.triggerName(), ins.occurrences(), ins.detectedPattern(), ins.suggestedResponse()));
            l.setWrapText(true);
            triggersBox.getChildren().add(l);
        }
        for (TimetableInterventionDto iv : bundle.timetableInterventions()) {
            Label l = new Label(String.format("⏰ Timetable Risk Window (%s · %s): %s",
                    iv.timeSlot(), iv.riskyActivity(), iv.suggestedRoutine()));
            l.setWrapText(true);
            l.setStyle("-fx-font-weight: bold;");
            triggersBox.getChildren().add(l);
        }
        Label socialHdr = new Label("Social Trigger Refusal Scripts:");
        socialHdr.setStyle("-fx-font-weight: bold; -fx-padding: 6 0 0 0;");
        triggersBox.getChildren().add(socialHdr);
        for (SocialRefusalScript s : bundle.socialScripts()) {
            Label l = new Label("— " + s.scenario() + ": " + s.script());
            l.setWrapText(true);
            triggersBox.getChildren().add(l);
        }
    }

    private void renderWeekly(WeeklyAiReportResponse w) {
        weeklyReportBox.getChildren().clear();
        Label stats = new Label(String.format(
                "Week %s to %s · Smoked: %d · Smoke-free days: %d · Cravings resisted: %d · Themes: %s",
                w.weekStart(), w.weekEnd(), w.weeklyCigarettes(), w.totalSmokeFreeDays(),
                w.cravingsResisted(), String.join(", ", w.commonEmotionalThemes())));
        stats.setWrapText(true);
        Label nar = new Label(w.narrativeSummary());
        nar.setWrapText(true);
        Label next = new Label("Next Week's Gentle Focus: " + w.nextWeekGentlePlan());
        next.setWrapText(true);
        next.setStyle("-fx-font-weight: bold;");
        Label disc = new Label(w.disclaimer());
        disc.setWrapText(true);
        disc.getStyleClass().add("muted-label");
        weeklyReportBox.getChildren().addAll(stats, nar, next, disc);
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
