package com.quitter.desktop.model;

import com.quitter.desktop.model.ApiModels.DashboardResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiModelsTest {

    @Test
    void dashboardRecordHoldsRealValuesAccurately() {
        DashboardResponse d = new DashboardResponse(
                "Jayanti",
                LocalDate.of(2026, 12, 2),
                "GOOD MORNING ♡ · Hello, Jayanti!",
                "Keep blooming",
                "Happy",
                "₹",
                5,
                20.0,
                2,
                3,
                60.0,
                60.0,
                "REDUCED",
                0,
                3,
                4,
                18,
                360.0,
                2L,
                25,
                4,
                2,
                2,
                "Estimated from your baseline average consumption",
                List.of()
        );
        assertEquals(3, d.avoidedToday());
        assertEquals(60.0, d.savedToday());
        assertEquals("REDUCED", d.todayStatus());
    }
}
