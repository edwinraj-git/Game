package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val UrbanStrikeColorScheme = darkColorScheme(
    primary = TacticalAmber,
    onPrimary = TacticalObsidian,
    primaryContainer = TacticalSurfaceBright,
    onPrimaryContainer = TacticalAmberGlow,
    secondary = TacticalCyan,
    onSecondary = TacticalObsidian,
    secondaryContainer = TacticalSurface,
    onSecondaryContainer = TacticalCyan,
    tertiary = TacticalGold,
    onTertiary = TacticalObsidian,
    background = TacticalObsidian,
    onBackground = TacticalTextPrimary,
    surface = TacticalSlate,
    onSurface = TacticalTextPrimary,
    surfaceVariant = TacticalSurface,
    onSurfaceVariant = TacticalTextMuted,
    error = TacticalCrimson,
    onError = TacticalTextPrimary,
    outline = TacticalBorder
)

@Composable
fun UrbanStrikeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UrbanStrikeColorScheme,
        typography = UrbanStrikeTypography,
        content = content
    )
}
