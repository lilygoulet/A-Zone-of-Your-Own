package com.zoneofyourown.solar.glance

import android.content.Context
import android.content.res.Configuration
import androidx.core.graphics.toColorInt
import android.widget.RemoteViews
import com.zoneofyourown.solar.R
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.VisualTheme

/** Native widget equivalents of SolarTheme's three palettes and type families. */
internal object WidgetStyle {
    fun layout(theme: VisualTheme, compact: Boolean, short: Boolean): Int = if (short) when (theme) {
        VisualTheme.CLASSIC -> R.layout.solar_widget_short
        VisualTheme.STORYBOOK -> R.layout.solar_widget_short_storybook
        VisualTheme.PIXEL -> R.layout.solar_widget_short_pixel
    } else when (theme) {
        VisualTheme.CLASSIC -> if (compact) R.layout.solar_widget_compact else R.layout.solar_widget
        VisualTheme.STORYBOOK -> if (compact) R.layout.solar_widget_compact_storybook else R.layout.solar_widget_storybook
        VisualTheme.PIXEL -> if (compact) R.layout.solar_widget_compact_pixel else R.layout.solar_widget_pixel
    }

    fun apply(context: Context, views: RemoteViews, settings: ClockPreferences, compact: Boolean) {
        val dark = when (settings.appearance) {
            Appearance.LIGHT -> false
            Appearance.DARK -> true
            Appearance.SYSTEM -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }
        val style = when (settings.visualTheme) {
            VisualTheme.CLASSIC -> if (dark) Palette(R.drawable.widget_background_dark, "#D8EFF7", "#B4C6C9", "#A7D1E1", "#526B77", R.drawable.widget_sun_classic)
                else Palette(R.drawable.widget_background, "#173F53", "#586D76", "#287293", "#BCCFD5", R.drawable.widget_sun_classic)
            VisualTheme.STORYBOOK -> if (dark) Palette(R.drawable.widget_storybook_dark, "#DFEEDA", "#C4CDB9", "#E9C28A", "#58745B", R.drawable.widget_sun_storybook)
                else Palette(R.drawable.widget_storybook, "#273F2D", "#62634E", "#426347", "#D7CAA8", R.drawable.widget_sun_storybook)
            VisualTheme.PIXEL -> if (dark) Palette(R.drawable.widget_pixel_dark, "#EBDFFF", "#C8BFD9", "#D0BCFF", "#756194", R.drawable.widget_sun_pixel)
                else Palette(R.drawable.widget_pixel, "#39255C", "#695E7D", "#65469A", "#BDA6DE", R.drawable.widget_sun_pixel)
        }
        views.setInt(R.id.glance_root, "setBackgroundResource", style.background)
        views.setImageViewResource(R.id.glance_art, style.art)
        for (id in listOf(R.id.glance_place, R.id.glance_solar, R.id.glance_local)) views.setTextColor(id, style.foreground.toColorInt())
        for (id in listOf(R.id.glance_solar_label, R.id.glance_local_label, R.id.glance_empty)) views.setTextColor(id, style.secondary.toColorInt())
        views.setTextColor(R.id.glance_refresh, style.accent.toColorInt())
        if (!compact) {
            views.setTextColor(R.id.glance_events, style.secondary.toColorInt())
            views.setInt(R.id.glance_divider, "setBackgroundColor", style.border.toColorInt())
        }
    }

    private data class Palette(val background: Int, val foreground: String, val secondary: String, val accent: String, val border: String, val art: Int)
}
