package com.jayanti.mindmaze

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.jayanti.mindmaze.data.*
import com.jayanti.mindmaze.ui.screens.DashboardAndTrackerScreen
import com.jayanti.mindmaze.ui.screens.OnboardingScreen
import com.jayanti.mindmaze.ui.screens.WelcomeScreen
import com.jayanti.mindmaze.ui.theme.QuitterTheme
import com.jayanti.mindmaze.ui.theme.ThemeMode
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = QuitterRepository()
        val prefs = getSharedPreferences("quitter_prefs", Context.MODE_PRIVATE)
        val initialTheme = runCatching {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        setContent {
            var themeMode by remember { mutableStateOf(initialTheme) }
            val updateTheme: (ThemeMode) -> Unit = { mode ->
                themeMode = mode
                prefs.edit().putString("theme_mode", mode.name).apply()
            }

            QuitterTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val scope = rememberCoroutineScope()
                    var screen by remember { mutableStateOf(if (repository.currentUid() != null) "dashboard" else "welcome") }
                    var profile by remember { mutableStateOf(UserProfile()) }
                    var logs by remember { mutableStateOf<List<SmokingLogItem>>(emptyList()) }
                    var cravings by remember { mutableStateOf<List<CravingSessionItem>>(emptyList()) }
                    var loading by remember { mutableStateOf(false) }
                    var error by remember { mutableStateOf<String?>(null) }
                    var banner by remember { mutableStateOf<String?>(null) }
                    var showSupportDialog by remember { mutableStateOf(false) }

                    LaunchedEffect(screen) {
                        val uid = repository.currentUid()
                        if (screen == "dashboard" && uid != null) {
                            runCatching {
                                profile = repository.fetchProfile(uid)
                                logs = repository.fetchLogs(uid)
                                cravings = repository.fetchCravings(uid)
                            }.onFailure { error = it.message }
                        }
                    }

                    when (screen) {
                        "welcome" -> WelcomeScreen(
                            themeMode = themeMode,
                            onThemeModeChange = updateTheme,
                            onGetStarted = {
                                error = null
                                screen = "onboarding"
                            },
                            onSignIn = { email, pass ->
                                scope.launch {
                                    loading = true
                                    error = null
                                    runCatching { repository.signIn(email, pass) }
                                        .onSuccess {
                                            profile = it
                                            logs = repository.fetchLogs(it.uid)
                                            cravings = repository.fetchCravings(it.uid)
                                            screen = "dashboard"
                                        }
                                        .onFailure { error = it.message }
                                    loading = false
                                }
                            },
                            onOpenSupport = { showSupportDialog = true },
                            errorMessage = error,
                            loading = loading
                        )

                        "onboarding" -> OnboardingScreen(
                            onBack = { screen = "welcome" },
                            onComplete = { email, pass, draft ->
                                scope.launch {
                                    loading = true
                                    error = null
                                    runCatching { repository.registerAndSaveOnboarding(email, pass, draft) }
                                        .onSuccess {
                                            profile = it
                                            logs = emptyList()
                                            cravings = emptyList()
                                            screen = "dashboard"
                                        }
                                        .onFailure { error = it.message }
                                    loading = false
                                }
                            },
                            errorMessage = error,
                            loading = loading
                        )

                        "dashboard" -> DashboardAndTrackerScreen(
                            profile = profile,
                            logs = logs,
                            cravings = cravings,
                            supportiveBanner = banner,
                            themeMode = themeMode,
                            onThemeModeChange = updateTheme,
                            onSaveLog = { item ->
                                val uid = repository.currentUid() ?: return@DashboardAndTrackerScreen
                                scope.launch {
                                    runCatching { repository.saveLog(uid, item) }
                                        .onSuccess {
                                            logs = repository.fetchLogs(uid)
                                            banner = if (item.smoked) {
                                                "You smoked today. That doesn't erase the progress you've made — let's adjust gently tomorrow."
                                            } else {
                                                "Beautiful smoke-free check-in! Every gentle pause counts."
                                            }
                                        }
                                }
                            },
                            onDeleteLog = { id ->
                                val uid = repository.currentUid() ?: return@DashboardAndTrackerScreen
                                scope.launch {
                                    runCatching { repository.deleteLog(uid, id) }
                                        .onSuccess { logs = repository.fetchLogs(uid) }
                                }
                            },
                            onSaveCraving = { cItem ->
                                val uid = repository.currentUid() ?: return@DashboardAndTrackerScreen
                                scope.launch {
                                    runCatching { repository.saveCraving(uid, cItem) }
                                        .onSuccess {
                                            cravings = repository.fetchCravings(uid)
                                            banner = "You surfed the urge! That resisted craving is saved to your progress."
                                        }
                                }
                            },
                            onSaveJournal = { jItem ->
                                val uid = repository.currentUid() ?: return@DashboardAndTrackerScreen
                                scope.launch {
                                    runCatching { repository.saveJournal(uid, jItem) }
                                        .onSuccess { banner = "Journal reflection saved ♡" }
                                }
                            },
                            onOpenSupport = { showSupportDialog = true },
                            onSignOut = {
                                repository.signOut()
                                screen = "welcome"
                            }
                        )
                    }

                    if (showSupportDialog) {
                        AlertDialog(
                            onDismissRequest = { showSupportDialog = false },
                            title = { Text("Get Professional Help") },
                            text = {
                                Text(
                                    "National Tobacco Quitline (India): 1800-11-2356 (Toll-free)\n\n" +
                                        "NIMHANS Bengaluru Quitline: Tue–Sun, 8 AM–8 PM (English, Hindi, Kannada & regional languages)\n\n" +
                                        "WHO recommends combining behavioural support with appropriate cessation treatment rather than relying on willpower alone."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = { showSupportDialog = false }) { Text("Close") }
                            }
                        )
                    }
                }
            }
        }
    }
}
