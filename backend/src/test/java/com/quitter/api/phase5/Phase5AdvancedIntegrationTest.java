package com.quitter.api.phase5;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Phase5AdvancedIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void analyticsPdfCalendarNotificationsPrivacyAndAccountDeletionWork() throws Exception {
        String reg = """
                {
                  "name": "Jayanti",
                  "email": "phase5.user@quitter.app",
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

        // Seed timetable & export ICS
        mockMvc.perform(post("/api/timetable/seed-college")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult icsRes = mockMvc.perform(get("/api/calendar/export-ics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(icsRes.getResponse().getContentAsString().contains("BEGIN:VCALENDAR"));

        // Notifications & quiet hours
        mockMvc.perform(put("/api/notifications/preferences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "journalingEnabled": true,
                                  "waterEnabled": true,
                                  "exerciseEnabled": true,
                                  "meditationEnabled": true,
                                  "timetableEnabled": true,
                                  "sleepEnabled": true,
                                  "cravingRiskEnabled": true,
                                  "dailyCheckInEnabled": true,
                                  "waterFrequencyMinutes": 90,
                                  "quietHoursStart": "22:30:00",
                                  "quietHoursEnd": "06:30:00"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waterFrequencyMinutes").value(90));

        mockMvc.perform(post("/api/notifications/generate-smart")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())));

        // Analytics & real PDF export
        mockMvc.perform(get("/api/reports/analytics?days=30")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currencySymbol").value("₹"));

        MvcResult pdfRes = mockMvc.perform(get("/api/reports/export/pdf?days=30")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertTrue(pdfBytes.length > 100);
        assertEquals("%PDF-", new String(pdfBytes, 0, 5));

        // Privacy PIN + local-only mode + export
        mockMvc.perform(put("/api/privacy/settings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"localOnlyMode\":true,\"newPin\":\"2468\",\"clearPin\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.localOnlyMode").value(true))
                .andExpect(jsonPath("$.pinEnabled").value(true));

        mockMvc.perform(post("/api/privacy/verify-pin")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"2468\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        mockMvc.perform(get("/api/privacy/export")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("phase5.user@quitter.app"));

        // Account deletion removes user cleanly
        mockMvc.perform(delete("/api/privacy/account")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }
}
