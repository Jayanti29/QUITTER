package com.jayanti.mindmaze.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SmokingCalculatorTest {

    @Test
    fun missingTodayIsNoDataAndNeverZero() {
        val profile = UserProfile(name = "Jayanti", baselineDailyCigarettes = 5, pricePerCigarette = 20.0)
        val summary = SmokingCalculator.summarize(profile, emptyList(), today = LocalDate.of(2026, 12, 2))
        assertEquals(DayStatus.NO_DATA, summary.todayStatus)
        assertEquals(0.0, summary.savedToday, 0.01)
    }

    @Test
    fun reducedDayCalculatesSavingsAndCravingsResisted() {
        val profile = UserProfile(name = "Jayanti", baselineDailyCigarettes = 5, pricePerCigarette = 20.0)
        val today = LocalDate.of(2026, 12, 2)
        val logs = listOf(
            SmokingLogItem(
                id = "1",
                logDate = today.toString(),
                smoked = true,
                cigaretteCount = 2,
                baselineSnapshot = 5,
                priceSnapshot = 20.0
            )
        )
        val cravings = listOf(
            CravingSessionItem(id = "c1", logDate = today.toString(), initialIntensity = 8, postTimerIntensity = 2, triggerType = "After meals", cravingPassed = true),
            CravingSessionItem(id = "c2", logDate = today.toString(), initialIntensity = 7, postTimerIntensity = 6, triggerType = "Boredom", cravingPassed = false)
        )
        val summary = SmokingCalculator.summarize(profile, logs, cravings, today)
        assertEquals(DayStatus.REDUCED, summary.todayStatus)
        assertEquals(2, summary.smokedToday)
        assertEquals(3, summary.avoidedToday)
        assertEquals(60.0, summary.savedToday, 0.01)
        assertEquals(1, summary.cravingsResisted)
    }
}
