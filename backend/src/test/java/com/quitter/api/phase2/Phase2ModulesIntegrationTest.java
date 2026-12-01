package com.quitter.api.phase2;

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
class Phase2ModulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void timetableJournalAndSavingsWorkEndToEnd() throws Exception {
        String reg = """
                {
                  "name": "Jayanti",
                  "email": "phase2.user@quitter.app",
                  "password": "bloomPassword123",
                  "baselineDailyCigarettes": 5,
                  "pricePerCigarette": 20.0,
                  "currencySymbol": "₹"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reg))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // Seed college routine
        MvcResult seedRes = mockMvc.perform(post("/api/timetable/seed-college")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andReturn();
        long firstEventId = objectMapper.readTree(seedRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        // Reschedule first event
        mockMvc.perform(post("/api/timetable/" + firstEventId + "/reschedule")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newStartTime\":\"06:45:00\",\"newEndTime\":\"07:15:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startTime").value("06:45:00"));

        // Habits
        MvcResult habitRes = mockMvc.perform(post("/api/habits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Drink lemon mint water\",\"category\":\"HYDRATION\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long habitId = objectMapper.readTree(habitRes.getResponse().getContentAsString()).get("id").asLong();
        mockMvc.perform(post("/api/habits/" + habitId + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedToday").value(true))
                .andExpect(jsonPath("$.currentStreak").value(1));

        // Journal entry with privacy excludeFromAi = true
        mockMvc.perform(post("/api/journal")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mood": "Calm",
                                  "anxietyLevel": 3,
                                  "experiencedCraving": true,
                                  "smoked": false,
                                  "beforeCraving": "Lunch break",
                                  "whatHelpedResist": "5-minute walk",
                                  "gratefulFor": "Supportive friends",
                                  "improveTomorrow": "Drink water earlier",
                                  "freeText": "Private reflection",
                                  "excludeFromAi": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.excludeFromAi").value(true));

        // Log smoke-free today -> ₹100 saved
        mockMvc.perform(post("/api/smoking/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"" + LocalDate.now() + "\",\"smoked\":false,\"cigaretteCount\":0}"))
                .andExpect(status().isCreated());

        // Savings summary & goal redemption
        MvcResult goalRes = mockMvc.perform(post("/api/savings/goals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Iced Matcha Treat\",\"targetAmount\":80.0,\"rewardDescription\":\"Celebrate Day 1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(true))
                .andReturn();
        long goalId = objectMapper.readTree(goalRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/savings/goals/" + goalId + "/redeem")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redeemed").value(true));

        mockMvc.perform(get("/api/savings/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEstimatedSavings").value(100.0))
                .andExpect(jsonPath("$.availableRewardBalance").value(20.0));
    }
}
