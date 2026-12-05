package com.odrewatch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val OdreDarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = ObsidianBg,
    secondary = EmeraldPulse,
    onSecondary = ObsidianBg,
    tertiary = VioletSleep,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = CoralHeart
)

@Composable
fun OdreWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OdreDarkColorScheme,
        content = content
    )
}
