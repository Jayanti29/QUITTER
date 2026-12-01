package com.jayanti.mindmaze.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jayanti.mindmaze.data.SmokingCalculator
import com.jayanti.mindmaze.data.SmokingLogItem
import com.jayanti.mindmaze.data.UserProfile
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun DashboardAndTrackerScreen(
    profile: UserProfile,
    logs: List<SmokingLogItem>,
    supportiveBanner: String?,
    onSaveLog: (SmokingLogItem) -> Unit,
    onDeleteLog: (String) -> Unit,
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit
) {
    val summary = remember(profile, logs) { SmokingCalculator.summarize(profile, logs) }
    var smoked by remember { mutableStateOf(false) }
    var cigCountText by remember { mutableStateOf("1") }
    var triggerText by remember { mutableStateOf("When bored") }
    var notesText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Hello, ${profile.name}! 🌷", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Today is another chance to bloom.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = onSignOut) { Text("Sign Out") }
        }

        if (!supportiveBanner.isNullOrBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(supportiveBanner, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Smoked today", "${summary.smokedToday}", Modifier.weight(1f))
            StatTile("Saved today", "${profile.currencySymbol}${summary.savedToday.toInt()}", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Avoided today", "${summary.avoidedToday}", Modifier.weight(1f))
            StatTile("Streak", "${summary.currentStreak}d (Best ${summary.longestStreak}d)", Modifier.weight(1f))
        }

        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Smoking Tracker · Quick Check-in", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(selected = !smoked, onClick = { smoked = false }, label = { Text("Smoke-free 🌸") })
                    FilterChip(selected = smoked, onClick = { smoked = true }, label = { Text("I smoked") })
                }
                if (smoked) {
                    OutlinedTextField(value = cigCountText, onValueChange = { cigCountText = it }, label = { Text("How many cigarettes?") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = triggerText, onValueChange = { triggerText = it }, label = { Text("Trigger (e.g. After meals, Bored)") }, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = notesText, onValueChange = { notesText = it }, label = { Text("Optional notes") }, modifier = Modifier.fillMaxWidth())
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
                    Text(if (smoked) "Record Entry (No Shame)" else "Save Smoke-Free Check-in")
                }
            }
        }

        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Recent Logs", fontWeight = FontWeight.Bold)
                if (logs.isEmpty()) {
                    Text("No recorded entries yet. Missing days are never treated as zero.")
                } else {
                    logs.take(10).forEach { log ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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

        OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
            Text("Get Professional Help (India Quitline: 1800-11-2356)")
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
