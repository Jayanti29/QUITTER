package com.quitter.api.phase3;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Phase3AiAndCravingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void emergencyCravingLumiChatTriggersAndDiscoverWorkEndToEnd() throws Exception {
        String reg = """
                {
                  "name": "Jayanti",
                  "email": "phase3.user@quitter.app",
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

        // Start & complete emergency craving session
        MvcResult startRes = mockMvc.perform(post("/api/cravings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"initialIntensity\":8,\"triggerType\":\"After meals\",\"timerDurationSeconds\":300,\"roundNumber\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendedNextStep", not(blankOrNullString())))
                .andReturn();
        long cravingId = objectMapper.readTree(startRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/cravings/" + cravingId + "/complete")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"postTimerIntensity\":2,\"cravingPassed\":true,\"replacementActivity\":\"5-min walk\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cravingPassed").value(true));

        mockMvc.perform(get("/api/smoking/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCravingsResisted").value(1));

        // Lumi chat
        mockMvc.perform(post("/api/lumi/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"I feel bored right now\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LUMI"))
                .andExpect(jsonPath("$.content", not(blankOrNullString())));

        mockMvc.perform(get("/api/lumi/chat")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Trigger Intelligence & Weekly AI report
        mockMvc.perform(get("/api/lumi/triggers")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insights", not(empty())))
                .andExpect(jsonPath("$.socialScripts", hasSize(greaterThanOrEqualTo(3))));

        mockMvc.perform(get("/api/lumi/weekly-report")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cravingsResisted").value(1));

        // Discover Yourself
        mockMvc.perform(get("/api/discover/daily?maxMinutes=20")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newHobby.title", not(blankOrNullString())))
                .andExpect(jsonPath("$.bookRecommendation.title", not(blankOrNullString())));

        mockMvc.perform(get("/api/discover/surprise")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", not(blankOrNullString())));
    }
}
