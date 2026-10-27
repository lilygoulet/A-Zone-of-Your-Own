package com.zoneofyourown.solar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences

private val LightColors = lightColorScheme(
    primary = Color(0xFF287293), onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEEF3), onPrimaryContainer = Color(0xFF173F53),
    secondaryContainer = Color(0xFFE2EBEF), onSecondaryContainer = Color(0xFF244C60),
    background = Color(0xFFFAFBF7), surface = Color(0xFFFAFBF7),
    surfaceVariant = Color(0xFFEDF3EF), onSurfaceVariant = Color(0xFF586D76),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF4F7F3),
    surfaceContainer = Color(0xFFEDF3EF), surfaceContainerHigh = Color(0xFFEDF3EF),
    surfaceContainerHighest = Color(0xFFE2EBE7), outline = Color(0xFF6C8087),
    outlineVariant = Color(0xFFDCE3DF), secondary = Color(0xFF94703D),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7D1E1), onPrimary = Color(0xFF123445),
    primaryContainer = Color(0xFF284D5D), onPrimaryContainer = Color(0xFFD8EFF7),
    secondaryContainer = Color(0xFF304C59), onSecondaryContainer = Color(0xFFD8EFF7),
    background = Color(0xFF14242E), surface = Color(0xFF14242E),
    surfaceVariant = Color(0xFF223943), onSurfaceVariant = Color(0xFFB4C6C9),
    surfaceContainerLowest = Color(0xFF0F1E27), surfaceContainerLow = Color(0xFF192D38),
    surfaceContainer = Color(0xFF203640), surfaceContainerHigh = Color(0xFF263E49),
    surfaceContainerHighest = Color(0xFF304A55), outline = Color(0xFF8CA3AB),
    outlineVariant = Color(0xFF3B5059), secondary = Color(0xFFE9C28A),
)

@Composable
fun SolarTheme(preferences: ClockPreferences, onDark: (Boolean) -> Unit, content: @Composable () -> Unit) {
    val dark = when (preferences.appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    LaunchedEffect(dark) { onDark(dark) }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * if (preferences.largeText) 1.15f else 1f)) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
