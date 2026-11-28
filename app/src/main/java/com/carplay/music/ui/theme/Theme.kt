package com.carplay.music.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val CarPlayDarkColors = darkColorScheme(
    primary = CarAccent,
    onPrimary = CarOnAccent,
    primaryContainer = CarPillActive,
    onPrimaryContainer = CarOnSurface,
    secondary = CarAccent,
    onSecondary = CarOnAccent,
    background = CarBackground,
    onBackground = CarOnSurface,
    surface = CarSurface,
    onSurface = CarOnSurface,
    surfaceVariant = CarSurfaceVariant,
    onSurfaceVariant = CarOnSurfaceMuted,
    outline = CarOutline,
    outlineVariant = CarOutline.copy(alpha = 0.35f),
)

@Composable
fun CarPlayTheme(content: @Composable () -> Unit) {
    val quietIndication = ripple(
        bounded = true,
        color = CarAccent.copy(alpha = 0.22f),
    )

    CompositionLocalProvider(LocalIndication provides quietIndication) {
        MaterialTheme(
            colorScheme = CarPlayDarkColors,
            typography = CarPlayTypography,
            content = content,
        )
    }
}
