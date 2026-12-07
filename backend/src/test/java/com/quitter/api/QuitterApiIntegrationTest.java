package com.quitter.api;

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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class QuitterApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void coreWorkflowAcrossAllModulesAndAccountDeletion() throws Exception {
        String regPayload = """
                {
                  "name": "TestUser",
                  "email": "integration@quitter.app",
                  "password": "bloomPassword123",
                  "baselineDailyCigarettes": 5,
                  "pricePerCigarette": 20.0,
                  "currencySymbol": "₹"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regPayload))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // Onboarding
        mockMvc.perform(put("/api/profile/onboarding")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "TestUser",
                                  "dailyRoutine": "College",
                                  "dailyCigarettes": 5,
                                  "cigarettesPerPack": 20,
                                  "pricePerCigarette": 20.0,
                                  "currencySymbol": "₹",
                                  "triggers": "When bored,After meals",
                                  "personalityTraits": "Creative,Curious",
                                  "interests": "Reading,Coding",
                                  "goals": "Quit smoking completely",
                                  "aiConsentGranted": true,
                                  "darkModeEnabled": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.onboardingCompleted").value(true));

        // Smoking log CRUD + savings calculation
        String today = LocalDate.now().toString();
        MvcResult logRes = mockMvc.perform(post("/api/smoking/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"" + today + "\",\"smoked\":true,\"cigaretteCount\":2,\"triggerReason\":\"After meals\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dashboard.avoidedToday").value(3))
                .andExpect(jsonPath("$.dashboard.savedToday").value(60.0))
                .andReturn();
        long logId = objectMapper.readTree(logRes.getResponse().getContentAsString()).get("log").get("id").asLong();

        mockMvc.perform(put("/api/smoking/logs/" + logId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"" + today + "\",\"smoked\":false,\"cigaretteCount\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dashboard.todayStatus").value("SMOKE_FREE"));

        // Timetable + Journal + Savings goal
        mockMvc.perform(post("/api/timetable/seed-college").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)));

        mockMvc.perform(post("/api/journal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mood\":\"Calm\",\"anxietyLevel\":3,\"excludeFromAi\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.excludeFromAi").value(true));

        mockMvc.perform(get("/api/savings/summary").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEstimatedSavings").value(100.0));

        // Craving Mode + Lumi + Triggers + Discover + Wellness + Nutrition + Books + Achievements
        MvcResult crRes = mockMvc.perform(post("/api/cravings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"initialIntensity\":7,\"triggerType\":\"When bored\",\"timerDurationSeconds\":300,\"roundNumber\":1}"))
                .andExpect(status().isOk())
                .andReturn();
        long crId = objectMapper.readTree(crRes.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(put("/api/cravings/" + crId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postTimerIntensity\":2,\"cravingPassed\":true}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/lumi/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"I feel bored\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", not(blankOrNullString())));

        mockMvc.perform(get("/api/lumi/triggers").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.socialScripts", hasSize(3)));

        mockMvc.perform(get("/api/discover/daily").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/wellness/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"YOGA\",\"fitnessLevel\":\"BEGINNER\",\"title\":\"Stretch\",\"durationMinutes\":10,\"steps\":0,\"energyLevel\":7,\"perceivedStamina\":7}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/nutrition/hydration")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"glasses\":1,\"drinkName\":\"Water\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.glassesToday").value(1));

        mockMvc.perform(get("/api/books").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));

        mockMvc.perform(get("/api/achievements").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlockedCount", greaterThanOrEqualTo(3)));

        // Analytics PDF + ICS + Privacy + Account Deletion
        MvcResult pdfRes = mockMvc.perform(get("/api/reports/export/pdf").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("%PDF-", new String(pdfRes.getResponse().getContentAsByteArray(), 0, 5));

        mockMvc.perform(get("/api/support/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resources", hasSize(2)));

        mockMvc.perform(delete("/api/privacy/account").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
