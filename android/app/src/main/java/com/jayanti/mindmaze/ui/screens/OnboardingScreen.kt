package com.jayanti.mindmaze.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jayanti.mindmaze.data.UserProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onBack: () -> Unit,
    onComplete: (email: String, password: String, profile: UserProfile) -> Unit,
    errorMessage: String?,
    loading: Boolean
) {
    var step by remember { mutableIntStateOf(1) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var routine by remember { mutableStateOf("College") }
    var dailyCigsText by remember { mutableStateOf("5") }
    var priceText by remember { mutableStateOf("20") }
    val selectedTriggers = remember { mutableStateListOf<String>() }
    val selectedTraits = remember { mutableStateListOf<String>() }
    val selectedGoals = remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Step $step of 5", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        LinearProgressIndicator(progress = { step / 5f }, modifier = Modifier.fillMaxWidth())

        when (step) {
            1 -> {
                Text("Create your Quitter space", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("What should we call you?") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            }
            2 -> {
                Text("Let's get to know you!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = ageText, onValueChange = { ageText = it }, label = { Text("Your age") }, modifier = Modifier.fillMaxWidth())
                Text("Daily routine", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("College", "Work", "Both", "Other").forEach { option ->
                        FilterChip(selected = routine == option, onClick = { routine = option }, label = { Text(option) })
                    }
                }
            }
            3 -> {
                Text("Understand your habits", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = dailyCigsText, onValueChange = { dailyCigsText = it }, label = { Text("Cigarettes smoked per day") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price per cigarette (₹)") }, modifier = Modifier.fillMaxWidth())
                Text("When do you usually feel like smoking?", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("After meals", "When bored", "During anxiety", "While studying", "With friends", "Tea/Coffee", "When alone").forEach { item ->
                        val active = item in selectedTriggers
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedTriggers.remove(item) else selectedTriggers.add(item) },
                            label = { Text(item) }
                        )
                    }
                }
            }
            4 -> {
                Text("What makes you YOU?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Creative", "Ambitious", "Introverted", "Social", "Emotional", "Curious", "Overthinker", "Aesthetic lover").forEach { item ->
                        val active = item in selectedTraits
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedTraits.remove(item) else selectedTraits.add(item) },
                            label = { Text(item) }
                        )
                    }
                }
            }
            else -> {
                Text("What are we working towards?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Quit smoking completely", "Reduce anxiety", "Improve stamina", "Learn new things", "Save money").forEach { item ->
                        val active = item in selectedGoals
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedGoals.remove(item) else selectedGoals.add(item) },
                            label = { Text(item) }
                        )
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(
                onClick = { if (step == 1) onBack() else step-- },
                shape = RoundedCornerShape(50)
            ) { Text(if (step == 1) "Welcome" else "Back") }

            Button(
                onClick = {
                    if (step < 5) {
                        step++
                    } else {
                        onComplete(
                            email,
                            password,
                            UserProfile(
                                name = name.ifBlank { "Friend" },
                                age = ageText.toIntOrNull(),
                                dailyRoutine = routine,
                                baselineDailyCigarettes = dailyCigsText.toIntOrNull()?.coerceAtLeast(1) ?: 5,
                                pricePerCigarette = priceText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 20.0,
                                triggers = selectedTriggers.toList(),
                                personalityTraits = selectedTraits.toList(),
                                goals = selectedGoals.toList()
                            )
                        )
                    }
                },
                enabled = !loading && (step != 1 || (name.isNotBlank() && email.isNotBlank() && password.length >= 6)),
                shape = RoundedCornerShape(50)
            ) {
                Text(if (step < 5) "Continue ♡" else if (loading) "Saving..." else "Complete & Bloom ♡")
            }
        }
    }
}
