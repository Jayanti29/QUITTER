package com.jayanti.mindmaze.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jayanti.mindmaze.data.*
import com.jayanti.mindmaze.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardAndTrackerScreen(
    profile: UserProfile,
    logs: List<SmokingLogItem>,
    cravings: List<CravingSessionItem>,
    supportiveBanner: String?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSaveLog: (SmokingLogItem) -> Unit,
    onDeleteLog: (String) -> Unit,
    onSaveCraving: (CravingSessionItem) -> Unit,
    onSaveJournal: (JournalNoteItem) -> Unit,
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit
) {
    val summary = remember(profile, logs, cravings) { SmokingCalculator.summarize(profile, logs, cravings) }
    var activeTab by remember { mutableStateOf("all") }
    var smoked by remember { mutableStateOf(false) }
    var cigCountText by remember { mutableStateOf("1") }
    var triggerText by remember { mutableStateOf("When bored") }
    var notesText by remember { mutableStateOf("") }

    // Emergency Craving Mode state
    var showEmergency by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    var urgeBefore by remember { mutableFloatStateOf(7f) }
    var urgeAfter by remember { mutableFloatStateOf(3f) }

    // Quick Journal state
    var journalMood by remember { mutableStateOf("Hopeful") }
    var journalText by remember { mutableStateOf("") }
    var excludeAi by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        if (secondsLeft == 0) timerRunning = false
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == "all",
                    onClick = { activeTab = "all" },
                    icon = { Text("🏠") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = activeTab == "tracker",
                    onClick = { activeTab = "tracker"; smoked = true },
                    icon = { Text("🚬") },
                    label = { Text("Add Cigs") }
                )
                NavigationBarItem(
                    selected = activeTab == "journal",
                    onClick = { activeTab = "journal" },
                    icon = { Text("📓") },
                    label = { Text("Journal") }
                )
                NavigationBarItem(
                    selected = activeTab == "logs",
                    onClick = { activeTab = "logs" },
                    icon = { Text("📋") },
                    label = { Text("History") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Hello, ${profile.name}! 🌷",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Today is another chance to bloom.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(onClick = onSignOut) { Text("Sign Out") }
            }

            // Adaptive Theme Switcher Row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Theme:", style = MaterialTheme.typography.labelLarge)
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showEmergency = true; secondsLeft = 300 },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("🆘 Urge SOS")
                }
                FilledTonalButton(
                    onClick = { activeTab = "tracker"; smoked = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("🚬 + Add Cigarette")
                }
            }

            if (!supportiveBanner.isNullOrBlank()) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                        supportiveBanner,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (activeTab == "all") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Smoked today", "${summary.smokedToday}", Modifier.weight(1f))
                    StatTile("Saved today", "${profile.currencySymbol}${summary.savedToday.toInt()}", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Cravings resisted", "${summary.cravingsResisted}", Modifier.weight(1f))
                    StatTile("Streak", "${summary.currentStreak}d (Best ${summary.longestStreak}d)", Modifier.weight(1f))
                }
            }

            if (activeTab == "all" || activeTab == "tracker") {
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Smoking Tracker · Log Smoke-Free or Add Cigarettes", fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = !smoked,
                                onClick = { smoked = false },
                                label = { Text("Smoke-free 🌸") }
                            )
                            FilterChip(
                                selected = smoked,
                                onClick = { smoked = true },
                                label = { Text("Add Cigarettes 🚬") }
                            )
                        }

                        // Stepper & quick buttons always accessible so adding cigarettes is unmistakable
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Count:", fontWeight = FontWeight.Medium)
                            OutlinedButton(
                                onClick = {
                                    val curr = cigCountText.toIntOrNull() ?: 1
                                    if (curr <= 1) {
                                        smoked = false
                                        cigCountText = "0"
                                    } else {
                                        smoked = true
                                        cigCountText = (curr - 1).toString()
                                    }
                                }
                            ) { Text("−") }
                            OutlinedTextField(
                                value = if (smoked) cigCountText else "0",
                                onValueChange = {
                                    cigCountText = it
                                    if ((it.toIntOrNull() ?: 0) > 0) smoked = true
                                },
                                modifier = Modifier.width(72.dp),
                                singleLine = true
                            )
                            OutlinedButton(
                                onClick = {
                                    val curr = if (smoked) (cigCountText.toIntOrNull() ?: 0) else 0
                                    smoked = true
                                    cigCountText = (curr + 1).toString()
                                }
                            ) { Text("+") }
                            AssistChip(
                                onClick = { smoked = true; cigCountText = "1" },
                                label = { Text("+1") }
                            )
                        }

                        if (smoked) {
                            OutlinedTextField(
                                value = triggerText,
                                onValueChange = { triggerText = it },
                                label = { Text("Trigger") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = notesText,
                            onValueChange = { notesText = it },
                            label = { Text("Optional notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val count = if (smoked) (cigCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1) else 0
                                onSaveLog(
                                    SmokingLogItem(
                                        logDate = LocalDate.now().toString(),
                                        eventTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                                        smoked = smoked,
                                        cigaretteCount = count,
                                        triggerReason = if (smoked) triggerText else "Smoke-free check-in",
                                        notes = notesText,
                                        baselineSnapshot = profile.baselineDailyCigarettes,
                                        priceSnapshot = profile.pricePerCigarette
                                    )
                                )
                                notesText = ""
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (smoked) "Save Cigarette Entry (No Shame)" else "Save Smoke-Free Check-in 🌸")
                        }
                    }
                }
            }

            if (activeTab == "all" || activeTab == "journal") {
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Emotional Journal · Quick Reflection", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = journalMood,
                            onValueChange = { journalMood = it },
                            label = { Text("Mood") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = journalText,
                            onValueChange = { journalText = it },
                            label = { Text("Thoughts or triggers") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = excludeAi, onCheckedChange = { excludeAi = it })
                            Text("Private entry: exclude from AI analysis")
                        }
                        Button(
                            onClick = {
                                onSaveJournal(
                                    JournalNoteItem(
                                        mood = journalMood.ifBlank { "Hopeful" },
                                        freeText = journalText,
                                        excludeFromAi = excludeAi
                                    )
                                )
                                journalText = ""
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Journal Entry ♡")
                        }
                    }
                }
            }

            if (activeTab == "all" || activeTab == "logs") {
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Logs", fontWeight = FontWeight.Bold)
                        if (logs.isEmpty()) {
                            Text("No recorded entries yet. Missing days are never treated as zero.")
                        } else {
                            logs.take(12).forEach { log ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (log.smoked) "${log.logDate} ${log.eventTime} · ${log.cigaretteCount} cig(s)"
                                            else "${log.logDate} ${log.eventTime} · Smoke-Free 🌸",
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (log.triggerReason.isNotBlank()) {
                                            Text("Trigger: ${log.triggerReason}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    TextButton(onClick = { onDeleteLog(log.id) }) { Text("Delete") }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                Text("Get Professional Help (India Quitline: 1800-11-2356)")
            }
        }
    }

    if (showEmergency) {
        AlertDialog(
            onDismissRequest = { timerRunning = false; showEmergency = false },
            title = { Text("Urge Surfing · Breathe 🌸") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val m = secondsLeft / 60
                    val s = secondsLeft % 60
                    Text("Timer: %02d:%02d".format(m, s), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Inhale 4s · Hold 4s · Exhale 6s. Sip lemon water or take a 5-min walk.")
                    Text("Urge before: ${urgeBefore.toInt()}/10")
                    Slider(value = urgeBefore, onValueChange = { urgeBefore = it }, valueRange = 1f..10f)
                    Text("Urge after: ${urgeAfter.toInt()}/10")
                    Slider(value = urgeAfter, onValueChange = { urgeAfter = it }, valueRange = 1f..10f)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { timerRunning = !timerRunning }) {
                        Text(if (timerRunning) "Pause" else "Start 5-Min Timer")
                    }
                    Button(onClick = {
                        timerRunning = false
                        onSaveCraving(
                            CravingSessionItem(
                                initialIntensity = urgeBefore.toInt(),
                                postTimerIntensity = urgeAfter.toInt(),
                                triggerType = triggerText,
                                cravingPassed = true
                            )
                        )
                        showEmergency = false
                    }) {
                        Text("Craving Passed!")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { timerRunning = false; showEmergency = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
