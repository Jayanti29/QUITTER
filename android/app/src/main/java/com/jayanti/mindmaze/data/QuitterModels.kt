package com.jayanti.mindmaze.data

import java.time.LocalDate

enum class DayStatus {
    SMOKE_FREE,
    REDUCED,
    INCREASED,
    NO_DATA
}

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val age: Int? = null,
    val dailyRoutine: String = "College",
    val baselineDailyCigarettes: Int = 5,
    val pricePerCigarette: Double = 20.0,
    val currencySymbol: String = "₹",
    val triggers: List<String> = emptyList(),
    val personalityTraits: List<String> = emptyList(),
    val goals: List<String> = emptyList(),
    val longestStreakDays: Int = 0,
    val onboardingCompleted: Boolean = false
)

data class SmokingLogItem(
    val id: String = "",
    val logDate: String = LocalDate.now().toString(),
    val eventTime: String = "13:10",
    val smoked: Boolean = false,
    val cigaretteCount: Int = 0,
    val triggerReason: String = "",
    val mood: String = "Hopeful",
    val notes: String = "",
    val baselineSnapshot: Int = 5,
    val priceSnapshot: Double = 20.0
)

data class CravingSessionItem(
    val id: String = "",
    val logDate: String = LocalDate.now().toString(),
    val initialIntensity: Int = 7,
    val postTimerIntensity: Int = 3,
    val triggerType: String = "Boredom",
    val cravingPassed: Boolean = true
)

data class JournalNoteItem(
    val id: String = "",
    val entryDate: String = LocalDate.now().toString(),
    val mood: String = "Hopeful",
    val anxietyLevel: Int = 3,
    val gratefulFor: String = "",
    val freeText: String = "",
    val excludeFromAi: Boolean = false
)

data class DashboardSummary(
    val smokedToday: Int = 0,
    val avoidedToday: Int = 0,
    val savedToday: Double = 0.0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val todayStatus: DayStatus = DayStatus.NO_DATA,
    val totalSaved: Double = 0.0,
    val cravingsResisted: Int = 0
)

object SmokingCalculator {
    fun summarize(
        profile: UserProfile,
        logs: List<SmokingLogItem>,
        cravings: List<CravingSessionItem> = emptyList(),
        today: LocalDate = LocalDate.now()
    ): DashboardSummary {
        val byDate = logs.groupBy { it.logDate }
        val todayStr = today.toString()
        val todayLogs = byDate[todayStr]

        val smokedToday = todayLogs?.filter { it.smoked }?.sumOf { it.cigaretteCount.coerceAtLeast(0) } ?: 0
        val baseline = profile.baselineDailyCigarettes.coerceAtLeast(1)
        val avoidedToday = if (todayLogs == null) 0 else (baseline - smokedToday).coerceAtLeast(0)
        val savedToday = avoidedToday * profile.pricePerCigarette

        val todayStatus = when {
            todayLogs == null -> DayStatus.NO_DATA
            smokedToday == 0 -> DayStatus.SMOKE_FREE
            smokedToday < baseline -> DayStatus.REDUCED
            else -> DayStatus.INCREASED
        }

        var streak = 0
        var cursor = if (byDate.containsKey(todayStr)) today else today.minusDays(1)
        while (true) {
            val dayLogs = byDate[cursor.toString()] ?: break
            val count = dayLogs.filter { it.smoked }.sumOf { it.cigaretteCount.coerceAtLeast(0) }
            if (count == 0) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        val totalSaved = byDate.values.sumOf { dayList ->
            val ref = dayList.first()
            val smoked = dayList.filter { it.smoked }.sumOf { it.cigaretteCount.coerceAtLeast(0) }
            val avoided = (ref.baselineSnapshot - smoked).coerceAtLeast(0)
            avoided * ref.priceSnapshot
        }

        return DashboardSummary(
            smokedToday = smokedToday,
            avoidedToday = avoidedToday,
            savedToday = savedToday,
            currentStreak = streak,
            longestStreak = maxOf(profile.longestStreakDays, streak),
            todayStatus = todayStatus,
            totalSaved = totalSaved,
            cravingsResisted = cravings.count { it.cravingPassed }
        )
    }
}
