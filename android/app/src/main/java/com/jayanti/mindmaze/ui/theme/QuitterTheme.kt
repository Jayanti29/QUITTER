package com.jayanti.mindmaze.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PastelPink = Color(0xFFF6DCEB)
val Lavender = Color(0xFFE9E1F8)
val SoftPurple = Color(0xFFCDBBEF)
val Cream = Color(0xFFFFF8F3)
val PureWhite = Color(0xFFFFFFFF)
val DeepText = Color(0xFF51465B)
val AccentPink = Color(0xFFD88FB6)
val SuccessGreen = Color(0xFFA9D7B5)

private val LightColors = lightColorScheme(
    primary = AccentPink,
    onPrimary = PureWhite,
    secondary = SoftPurple,
    onSecondary = DeepText,
    tertiary = SuccessGreen,
    background = Cream,
    onBackground = DeepText,
    surface = PureWhite,
    onSurface = DeepText,
    surfaceVariant = Lavender,
    onSurfaceVariant = DeepText
)

private val DarkColors = darkColorScheme(
    primary = AccentPink,
    onPrimary = PureWhite,
    secondary = SoftPurple,
    onSecondary = Color(0xFFF5ECF7),
    tertiary = SuccessGreen,
    background = Color(0xFF231D29),
    onBackground = Color(0xFFF5ECF7),
    surface = Color(0xFF31273D),
    onSurface = Color(0xFFF5ECF7),
    surfaceVariant = Color(0xFF3E314D),
    onSurfaceVariant = Color(0xFFE6D9F0)
)

@Composable
fun QuitterTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
