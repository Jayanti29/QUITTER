package com.quitter.api.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quitter.api.smoking.DaySmokingStatus;
import com.quitter.api.user.AppUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Lumi AI Companion service.
 * Priority: Groq API -> Gemini API fallback -> Warm predefined supportive fallback.
 * Never diagnoses medical or mental health conditions, never shames the user on relapse.
 */
@Service
public class LumiAiService {

    private static final Logger log = LoggerFactory.getLogger(LumiAiService.class);

    private static final String SYSTEM_INSTRUCTIONS = """
            You are Lumi, the warm, gentle, non-judgmental wellness companion inside the Quitter app.
            Philosophy:
            - Never shame or scold the user for smoking or relapsing.
            - A relapse never erases previous progress.
            - Encourage gradual improvement and celebrate small wins.
            - Suggest practical, gentle, non-medical alternatives (lemon water, 5-minute walk, breathing, journaling, hobbies).
            - Never diagnose anxiety disorders or medical conditions, and never claim foods/drinks detoxify lungs.
            - Keep responses concise (2-4 warm sentences).
            """;

    private final String groqApiKey;
    private final String groqModel;
    private final String geminiApiKey;
    private final String geminiModel;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public LumiAiService(
            @Value("${quitter.ai.groq-api-key:}") String groqApiKey,
            @Value("${quitter.ai.groq-model:llama-3.3-70b-versatile}") String groqModel,
            @Value("${quitter.ai.gemini-api-key:}") String geminiApiKey,
            @Value("${quitter.ai.gemini-model:gemini-flash-latest}") String geminiModel,
            ObjectMapper objectMapper) {
        this.groqApiKey = groqApiKey != null ? groqApiKey.trim() : "";
        this.groqModel = groqModel;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.geminiModel = geminiModel;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public String generateOnboardingProfile(AppUser user, int baselineDaily) {
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return buildOfflineProfileSummary(user, baselineDaily);
        }
        String prompt = String.format(
                "Create a warm 3-sentence personal welcome profile for %s (routine: %s, baseline: %d/day, triggers: %s, personality: %s, goals: %s). "
                        + "Focus on their strengths and a gentle starting approach.",
                user.getName(),
                safe(user.getDailyRoutine(), "Daily routine"),
                baselineDaily,
                safe(user.getTriggers(), "everyday stress"),
                safe(user.getPersonalityTraits(), "thoughtful"),
                safe(user.getGoals(), "becoming smoke-free"));
        return callWithFallback(prompt, buildOfflineProfileSummary(user, baselineDaily));
    }

    public String generateDailyMessage(AppUser user, DaySmokingStatus todayStatus, int streakDays) {
        String offline = switch (todayStatus) {
            case SMOKE_FREE -> String.format(
                    "Beautiful work today, %s! %d smoke-free day(s) in your journey — every gentle pause counts.",
                    user.getName(), Math.max(1, streakDays));
            case REDUCED -> String.format(
                    "You smoked fewer cigarettes than your baseline today, %s. Every reduction is meaningful progress!",
                    user.getName());
            case INCREASED -> String.format(
                    "Today felt heavier, %s, and that's okay. Your past progress is still yours — let's reset softly tomorrow.",
                    user.getName());
            case NO_DATA -> String.format(
                    "Hello %s! Today is another gentle chance to bloom. Check in whenever you're ready.",
                    user.getName());
        };
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return offline;
        }
        String prompt = String.format(
                "Write a short 2-sentence encouraging note for %s. Today's status: %s, current smoke-free streak: %d days, goals: %s.",
                user.getName(), todayStatus.name(), streakDays, safe(user.getGoals(), "stay healthy"));
        return callWithFallback(prompt, offline);
    }

    public String generateMoodCheckInReply(AppUser user, String mood) {
        String normalized = mood == null ? "" : mood.trim().toLowerCase();
        String offline = switch (normalized) {
            case "anxious" -> "I hear you — anxiety can make cravings feel louder. Try 4 slow breaths and a sip of cool water; we can take the next 5 minutes one step at a time.";
            case "bored" -> "Boredom is a super common smoking cue! Try a 10-minute mini mission: make lemon mint water, read 5 pages, or step outside for fresh air.";
            case "stressed" -> "It sounds like a lot is on your mind right now. Let's pause for a 5-minute stretch or short walk before deciding anything else.";
            case "happy" -> "I love seeing you in good spirits! Protect this good energy with a glass of water and a quick celebration of how far you've come.";
            default -> "Thank you for checking in with yourself. Noticing how you feel is already a calm, strong step forward.";
        };
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return offline;
        }
        String prompt = String.format(
                "%s just checked in feeling '%s'. Their known triggers are %s and personality traits are %s. Give a warm 2-3 sentence supportive suggestion.",
                user.getName(), mood, safe(user.getTriggers(), "general triggers"), safe(user.getPersonalityTraits(), "kind"));
        return callWithFallback(prompt, offline);
    }

    public String generateRelapseSupportMessage(AppUser user, String triggerReason) {
        String offline = "You smoked today, and that doesn't erase the progress you've made. "
                + "Let's understand what happened"
                + (triggerReason != null && !triggerReason.isBlank() ? " around '" + triggerReason + "'" : "")
                + " so we can gently adjust tomorrow's plan. You are still moving forward.";
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return offline;
        }
        String prompt = String.format(
                "%s just logged smoking with trigger '%s'. Reassure them warmly without any shame, remind them past progress isn't erased, and suggest one gentle next step.",
                user.getName(), safe(triggerReason, "a tough moment"));
        return callWithFallback(prompt, offline);
    }

    public String chatWithLumi(AppUser user, String userMessage, String contextSnapshot) {
        String lower = userMessage == null ? "" : userMessage.toLowerCase();
        String offline;
        if (lower.contains("bored")) {
            offline = "I'm sensing that you're bored right now! Here's a 15-minute mini mission: make a cup of refreshing lemon water, read 5 pages of a book, or take a short walk, then tell me how you feel.";
        } else if (lower.contains("anxi") || lower.contains("stress") || lower.contains("overwhelm")) {
            offline = "I hear you. Let's pause together: how intense is the craving from 1–10 right now, and are you feeling anxious, angry, lonely, or overwhelmed? Try 4 slow breaths while we pick a gentle next activity.";
        } else if (lower.contains("smoked") || lower.contains("relaps") || lower.contains("slip")) {
            offline = "You smoked, and that doesn't erase a single day of progress you've already built. Was it boredom, stress, social pressure, or something else? We'll learn from it softly and adjust tomorrow's plan.";
        } else {
            offline = String.format(
                    "I'm right here with you, %s. Based on your goals (%s), try a small grounding break: drink cool water, stretch for 3 minutes, or check Discover Yourself for something fun!",
                    user.getName(), safe(user.getGoals(), "staying steady"));
        }
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return offline;
        }
        String prompt = String.format(
                "User %s says: \"%s\"\n\nConsented context:\n%s\n\nRespond warmly in 2-4 sentences. Never diagnose mental health conditions.",
                user.getName(), userMessage, contextSnapshot);
        return callWithFallback(prompt, offline);
    }

    public String generateWeeklyInsightNarrative(AppUser user, String statsSummary) {
        String offline = String.format(
                "Weekly Reflection for %s: You are building awareness around your routines and triggers. "
                        + "Keep celebrating smoke-free moments, schedule 5-minute walks right after meals, and use Urge Surfing whenever a wave hits.",
                user.getName());
        if (!user.isAiConsentGranted() || user.isLocalOnlyMode()) {
            return offline;
        }
        String prompt = "Summarize this weekly progress warmly in 3-4 sentences and suggest one gentle focus for next week (no medical diagnoses):\n"
                + statsSummary;
        return callWithFallback(prompt, offline);
    }

    private String callWithFallback(String userPrompt, String offlineFallback) {
        if (!groqApiKey.isEmpty()) {
            String groqReply = tryGroq(userPrompt);
            if (groqReply != null && !groqReply.isBlank()) {
                return groqReply;
            }
        }
        if (!geminiApiKey.isEmpty()) {
            String geminiReply = tryGemini(userPrompt);
            if (geminiReply != null && !geminiReply.isBlank()) {
                return geminiReply;
            }
        }
        return offlineFallback;
    }

    private String tryGroq(String userPrompt) {
        try {
            Map<String, Object> body = Map.of(
                    "model", groqModel,
                    "temperature", 0.7,
                    "max_tokens", 200,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_INSTRUCTIONS),
                            Map.of("role", "user", "content", userPrompt)
                    )
            );
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.groq.com/openai/v1/chat/completions"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + groqApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode content = root.path("choices").path(0).path("message").path("content");
                if (!content.isMissingNode() && !content.asText().isBlank()) {
                    return content.asText().trim();
                }
            } else {
                log.debug("Groq returned status {}, falling back to Gemini.", response.statusCode());
            }
        } catch (Exception ex) {
            log.debug("Groq call failed, falling back to Gemini: {}", ex.getMessage());
        }
        return null;
    }

    private String tryGemini(String userPrompt) {
        try {
            String fullPrompt = SYSTEM_INSTRUCTIONS + "\n\nUser request:\n" + userPrompt;
            Map<String, Object> body = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", fullPrompt)))
                    )
            );
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("X-goog-api-key", geminiApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
                if (!text.isMissingNode() && !text.asText().isBlank()) {
                    return text.asText().trim();
                }
            } else {
                log.debug("Gemini returned status {}, using offline fallback.", response.statusCode());
            }
        } catch (Exception ex) {
            log.debug("Gemini call failed, using offline fallback: {}", ex.getMessage());
        }
        return null;
    }

    private String buildOfflineProfileSummary(AppUser user, int baselineDaily) {
        return String.format(
                "Welcome, %s! Your Quitter journey is tailored around your %s routine and a baseline of %d cigarette(s)/day. "
                        + "We'll focus on gentle, shame-free habits around your triggers (%s) so you can move at your own pace.",
                user.getName(),
                safe(user.getDailyRoutine(), "daily"),
                baselineDaily,
                safe(user.getTriggers(), "everyday cues"));
    }

    private String safe(String val, String fallback) {
        return (val == null || val.isBlank()) ? fallback : val;
    }
}
