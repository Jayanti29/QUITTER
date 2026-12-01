package com.quitter.api.smoking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndSmokingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPhase1FlowRegisterOnboardingLogEditDeleteDashboard() throws Exception {
        String registerPayload = """
                {
                  "name": "Jayanti",
                  "email": "jayanti.phase1@quitter.app",
                  "password": "bloomPassword123",
                  "age": 21,
                  "occupation": "Student",
                  "dailyRoutine": "College",
                  "baselineDailyCigarettes": 5,
                  "pricePerCigarette": 20.0,
                  "currencySymbol": "₹"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andExpect(jsonPath("$.user.name").value("Jayanti"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("token").asText();

        String onboardingPayload = """
                {
                  "name": "Jayanti",
                  "age": 21,
                  "occupation": "Student",
                  "dailyRoutine": "College",
                  "preferredLanguage": "English",
                  "dailyCigarettes": 5,
                  "cigarettesPerPack": 20,
                  "pricePerCigarette": 20.0,
                  "currencySymbol": "₹",
                  "triggers": "Bored,After meals,During anxiety",
                  "personalityTraits": "Creative,Curious,Ambitious",
                  "interests": "Coding,Reading,Photography",
                  "goals": "Quit smoking completely,Save money",
                  "aiConsentGranted": true,
                  "darkModeEnabled": false
                }
                """;

        mockMvc.perform(put("/api/profile/onboarding")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(onboardingPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.onboardingCompleted").value(true))
                .andExpect(jsonPath("$.user.aiProfileSummary", not(blankOrNullString())));

        String today = LocalDate.now().toString();
        String logPayload = """
                {
                  "logDate": "%s",
                  "eventTime": "13:10:00",
                  "timezone": "Asia/Kolkata",
                  "smoked": true,
                  "cigaretteCount": 2,
                  "triggerReason": "After meals",
                  "mood": "Stressed",
                  "notes": "Post lunch break"
                }
                """.formatted(today);

        MvcResult logResult = mockMvc.perform(post("/api/smoking/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(logPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dashboard.smokedToday").value(2))
                .andExpect(jsonPath("$.dashboard.avoidedToday").value(3))
                .andExpect(jsonPath("$.dashboard.savedToday").value(60.0))
                .andExpect(jsonPath("$.dashboard.todayStatus").value("REDUCED"))
                .andReturn();

        long logId = objectMapper.readTree(logResult.getResponse().getContentAsString())
                .get("log").get("id").asLong();

        // Edit log to smoke-free check-in
        String editPayload = """
                {
                  "logDate": "%s",
                  "eventTime": "13:10:00",
                  "timezone": "Asia/Kolkata",
                  "smoked": false,
                  "cigaretteCount": 0,
                  "triggerReason": "Corrected entry",
                  "mood": "Happy",
                  "notes": "Updated"
                }
                """.formatted(today);

        mockMvc.perform(put("/api/smoking/logs/" + logId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dashboard.smokedToday").value(0))
                .andExpect(jsonPath("$.dashboard.todayStatus").value("SMOKE_FREE"))
                .andExpect(jsonPath("$.dashboard.currentSmokeFreeStreak").value(1));

        // Mood check-in
        mockMvc.perform(post("/api/lumi/mood-checkin")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mood\":\"Bored\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", not(blankOrNullString())));

        // Delete log -> today becomes NO_DATA
        mockMvc.perform(delete("/api/smoking/logs/" + logId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todayStatus").value("NO_DATA"));

        // Permanent support resources accessible
        mockMvc.perform(get("/api/support/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resources", hasSize(greaterThanOrEqualTo(2))));
    }
}
