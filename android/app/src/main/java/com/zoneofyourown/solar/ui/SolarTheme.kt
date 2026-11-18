package com.zoneofyourown.solar.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.VisualTheme

val LocalVisualTheme = staticCompositionLocalOf { VisualTheme.CLASSIC }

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
fun SolarTheme(preferences: ClockPreferences, onDark: (Boolean) -> Unit, forceDarkSystemBars: Boolean = false, content: @Composable () -> Unit) {
    val dark = when (preferences.appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    LaunchedEffect(dark, forceDarkSystemBars) { onDark(dark || forceDarkSystemBars) }
    val density = LocalDensity.current
    val base = if (dark) DarkColors else LightColors
    val colors = when (preferences.visualTheme) {
        VisualTheme.CLASSIC -> base
        VisualTheme.STORYBOOK -> if (dark) base.copy(
            primary = Color(0xFFB6D7AD), onPrimary = Color(0xFF19351E),
            primaryContainer = Color(0xFF304C37), onPrimaryContainer = Color(0xFFDFEEDA),
            background = Color(0xFF20271F), surface = Color(0xFF20271F),
            surfaceVariant = Color(0xFF333D2F), onSurfaceVariant = Color(0xFFC4CDB9),
            secondaryContainer = Color(0xFF454632), onSecondaryContainer = Color(0xFFF0E7C2),
        ) else base.copy(
            primary = Color(0xFF426347), onPrimary = Color.White,
            primaryContainer = Color(0xFFE2EBD4), onPrimaryContainer = Color(0xFF273F2D),
            background = Color(0xFFFFFBF0), surface = Color(0xFFFFFBF0),
            surfaceVariant = Color(0xFFF0EBD8), onSurfaceVariant = Color(0xFF62634E),
            secondaryContainer = Color(0xFFE8DEC4), onSecondaryContainer = Color(0xFF4B4732),
        )
        VisualTheme.PIXEL -> if (dark) base.copy(
            primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF302052),
            primaryContainer = Color(0xFF423063), onPrimaryContainer = Color(0xFFEBDFFF),
            background = Color(0xFF1D1930), surface = Color(0xFF1D1930),
            surfaceVariant = Color(0xFF322A45), onSurfaceVariant = Color(0xFFC8BFD9),
            secondaryContainer = Color(0xFF433653), onSecondaryContainer = Color(0xFFEADCF5),
        ) else base.copy(
            primary = Color(0xFF65469A), onPrimary = Color.White,
            primaryContainer = Color(0xFFEBDDFF), onPrimaryContainer = Color(0xFF39255C),
            background = Color(0xFFFAF7FF), surface = Color(0xFFFAF7FF),
            surfaceVariant = Color(0xFFEEE8F7), onSurfaceVariant = Color(0xFF695E7D),
            secondaryContainer = Color(0xFFE4D9F3), onSecondaryContainer = Color(0xFF433159),
        )
    }
    val font = when (preferences.visualTheme) {
        VisualTheme.CLASSIC -> FontFamily.Default
        VisualTheme.STORYBOOK -> FontFamily.Serif
        VisualTheme.PIXEL -> FontFamily.Monospace
    }
    val typography = Typography().let { it.copy(
        headlineSmall = it.headlineSmall.copy(fontFamily = font),
        headlineMedium = it.headlineMedium.copy(fontFamily = font),
        titleLarge = it.titleLarge.copy(fontFamily = font),
        titleMedium = it.titleMedium.copy(fontFamily = if (preferences.visualTheme == VisualTheme.PIXEL) font else it.titleMedium.fontFamily),
        titleSmall = it.titleSmall.copy(fontFamily = if (preferences.visualTheme == VisualTheme.PIXEL) font else it.titleSmall.fontFamily),
        labelLarge = it.labelLarge.copy(fontFamily = if (preferences.visualTheme == VisualTheme.PIXEL) font else it.labelLarge.fontFamily),
        labelMedium = it.labelMedium.copy(fontFamily = if (preferences.visualTheme == VisualTheme.PIXEL) font else it.labelMedium.fontFamily),
    ) }
    val radius = when (preferences.visualTheme) { VisualTheme.CLASSIC -> 18; VisualTheme.STORYBOOK -> 26; VisualTheme.PIXEL -> 0 }
    CompositionLocalProvider(LocalVisualTheme provides preferences.visualTheme,
        LocalDensity provides Density(density.density, density.fontScale * if (preferences.largeText) 1.15f else 1f)) {
        MaterialTheme(colorScheme = colors, typography = typography,
            shapes = Shapes(small = RoundedCornerShape((radius / 2).dp), medium = RoundedCornerShape(radius.dp),
                large = RoundedCornerShape(radius.dp), extraLarge = RoundedCornerShape((if (preferences.visualTheme == VisualTheme.PIXEL) 0 else radius + 4).dp)), content = content)
    }
}
