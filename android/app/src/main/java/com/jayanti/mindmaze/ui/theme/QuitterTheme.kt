package com.jayanti.mindmaze.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

val LocalQuitterDarkTheme = compositionLocalOf { false }

val PastelPink = Color(0xFFF6DCEB)
val Lavender = Color(0xFFE9E1F8)
val SoftPurple = Color(0xFFCDBBEF)
val Cream = Color(0xFFFFF8F3)
val PureWhite = Color(0xFFFFFFFF)
val DeepText = Color(0xFF51465B)
val MutedLightText = Color(0xFF726280)
val AccentPink = Color(0xFFD88FB6)
val SuccessGreen = Color(0xFFA9D7B5)

val DarkBg = Color(0xFF1D1724)
val DarkSurface = Color(0xFF2E243B)
val DarkSurfaceVariant = Color(0xFF3E314D)
val DarkText = Color(0xFFF5ECF7)
val DarkMutedText = Color(0xFFCFC0DC)
val DarkOutline = Color(0xFF6B5685)

private val LightColors = lightColorScheme(
    primary = AccentPink,
    onPrimary = PureWhite,
    primaryContainer = PastelPink,
    onPrimaryContainer = DeepText,
    secondary = SoftPurple,
    onSecondary = DeepText,
    secondaryContainer = Lavender,
    onSecondaryContainer = DeepText,
    tertiary = SuccessGreen,
    onTertiary = Color(0xFF1E3B27),
    background = Cream,
    onBackground = DeepText,
    surface = PureWhite,
    onSurface = DeepText,
    surfaceVariant = Lavender,
    onSurfaceVariant = MutedLightText,
    outline = SoftPurple,
    error = Color(0xFFB3261E),
    onError = PureWhite
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE29BC0),
    onPrimary = Color(0xFF2A1424),
    primaryContainer = Color(0xFF53334F),
    onPrimaryContainer = DarkText,
    secondary = SoftPurple,
    onSecondary = Color(0xFF231934),
    secondaryContainer = Color(0xFF42345A),
    onSecondaryContainer = DarkText,
    tertiary = Color(0xFF7BC290),
    onTertiary = Color(0xFF122618),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    error = Color(0xFFFF8FA3),
    onError = Color(0xFF3D0B18)
)

@Composable
fun QuitterTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    CompositionLocalProvider(LocalQuitterDarkTheme provides useDark) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColors else LightColors,
            content = content
        )
    }
}
