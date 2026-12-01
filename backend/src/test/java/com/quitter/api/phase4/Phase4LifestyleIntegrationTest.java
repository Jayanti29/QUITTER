package com.quitter.api.phase4;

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
class Phase4LifestyleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fitnessNutritionBooksAndAchievementsWorkAndPreserveBadgesOnRelapse() throws Exception {
        String reg = """
                {
                  "name": "Jayanti",
                  "email": "phase4.user@quitter.app",
                  "password": "bloomPassword123",
                  "baselineDailyCigarettes": 5,
                  "pricePerCigarette": 20.0
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reg))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // Wellness log
        mockMvc.perform(post("/api/wellness/activities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category": "YOGA",
                                  "fitnessLevel": "BEGINNER",
                                  "title": "Morning Stretch",
                                  "durationMinutes": 15,
                                  "steps": 1200,
                                  "energyLevel": 7,
                                  "perceivedStamina": 7
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(15));

        // Hydration log
        mockMvc.perform(post("/api/nutrition/hydration")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"glasses\":2,\"drinkName\":\"Lemon Mint Water\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.glassesToday").value(2));

        // Dashboard reflects live movement & water
        mockMvc.perform(get("/api/smoking/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movementMinutesToday").value(15))
                .andExpect(jsonPath("$.waterGlassesToday").value(2));

        // Books search & progress
        mockMvc.perform(get("/api/books?query=Atomic")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].officialUrl").value("https://jamesclear.com/atomic-habits"));

        mockMvc.perform(put("/api/books/atomic-habits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"progressPercent\":45,\"personalNotes\":\"Chapter 3 habit stacking\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(45));

        // Unlock FIRST_DAY & MINDFUL_MOVER, then log a relapse and ensure badges stay unlocked
        mockMvc.perform(post("/api/smoking/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"" + LocalDate.now().minusDays(1) + "\",\"smoked\":false,\"cigaretteCount\":0}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/achievements")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlockedCount", greaterThanOrEqualTo(2)));

        mockMvc.perform(post("/api/smoking/logs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"logDate\":\"" + LocalDate.now() + "\",\"smoked\":true,\"cigaretteCount\":2}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/achievements")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlockedCount", greaterThanOrEqualTo(2)));
    }
}
