package com.zoneofyourown.solar

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.core.graphics.ColorUtils
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.glance.GlanceController
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class GlanceViewsTest {
    private val paris = SavedPlace("paris", "Paris", Coordinates(48.85826, 2.2945), "Europe/Paris")
    private val now = Instant.parse("2026-11-18T12:00:00Z")

    @Test fun bothWidgetSizesInflateWithIndependentSolarAndCivilClocks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            for (compact in listOf(false, true)) {
                val view = GlanceController.widgetViews(context, paris, now, compact).apply(context, FrameLayout(context))
                assertEquals("Paris", view.findViewById<TextView>(R.id.glance_place).text.toString())
                assertEquals("Europe/Paris", view.findViewById<TextClock>(R.id.glance_local).timeZone)
                assertEquals(SolarGlance.clockZone(now, paris.coordinates.longitude), view.findViewById<TextClock>(R.id.glance_solar).timeZone)
                assertEquals("HH:mm", view.findViewById<TextClock>(R.id.glance_solar).format24Hour.toString())
                assertEquals(View.GONE, view.findViewById<View>(R.id.glance_empty).visibility)
                if (!compact) assertTrue(view.findViewById<TextView>(R.id.glance_events).text.startsWith("Nov 18"))
            }
        }
    }

    @Test fun unconfiguredWidgetAndPolarNightDoNotInventTimes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val empty = GlanceController.widgetViews(context, null, now).apply(context, FrameLayout(context))
            assertEquals(View.GONE, empty.findViewById<View>(R.id.glance_content).visibility)
            assertEquals(View.VISIBLE, empty.findViewById<View>(R.id.glance_empty).visibility)
            val polar = SavedPlace("tromso", "Tromsø", Coordinates(69.6492, 18.9553), "Europe/Oslo")
            val view = GlanceController.widgetViews(context, polar, Instant.parse("2026-12-21T12:00:00Z")).apply(context, FrameLayout(context))
            assertTrue(view.findViewById<TextView>(R.id.glance_events).text.contains("Sun stays below"))
        }
    }

    @Test fun notificationLayoutsInflateWithoutExposingTheHiddenPlaceName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            for (expanded in listOf(false, true)) {
                val view = GlanceController.notificationViews(context, paris, now, "Solar Time", expanded).apply(context, FrameLayout(context))
                assertEquals("Solar Time", view.findViewById<TextView>(R.id.glance_place).text.toString())
                assertEquals(SolarGlance.clockZone(now, paris.coordinates.longitude), view.findViewById<TextClock>(R.id.glance_solar).timeZone)
                if (expanded) assertFalse(view.findViewById<TextView>(R.id.glance_local_label).text.contains("Paris"))
            }
        }
    }

    @Test fun allThemesInflateWithReadableLightAndDarkClocksAndTheirOwnFonts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            for (theme in VisualTheme.entries) for (appearance in listOf(Appearance.LIGHT, Appearance.DARK)) for (compact in listOf(false, true)) {
                val preferences = ClockPreferences(visualTheme = theme, appearance = appearance)
                val view = GlanceController.widgetViews(context, paris, now, compact, preferences).apply(context, FrameLayout(context))
                val clock = view.findViewById<TextClock>(R.id.glance_solar)
                val expectedFont = when (theme) { VisualTheme.CLASSIC -> "sans-serif"; VisualTheme.STORYBOOK -> "serif"; VisualTheme.PIXEL -> "monospace" }
                assertEquals(Typeface.create(expectedFont, Typeface.NORMAL), clock.typeface)
                assertEquals("Europe/Paris", view.findViewById<TextClock>(R.id.glance_local).timeZone)
                assertTrue(view.findViewById<TextView>(R.id.glance_local_label).text.toString() in listOf("Local · CET", "Local · UTC+1"))
                val background = Color.parseColor(when (theme) {
                    VisualTheme.CLASSIC -> if (appearance == Appearance.LIGHT) "#DDEEF3" else "#284D5D"
                    VisualTheme.STORYBOOK -> if (appearance == Appearance.LIGHT) "#F4EBD5" else "#304C37"
                    VisualTheme.PIXEL -> if (appearance == Appearance.LIGHT) "#EBDDFF" else "#32264D"
                })
                assertTrue("Clock contrast: $theme $appearance", ColorUtils.calculateContrast(clock.currentTextColor, background) >= 4.5)
                assertTrue("Label contrast: $theme $appearance", ColorUtils.calculateContrast(view.findViewById<TextView>(R.id.glance_local_label).currentTextColor, background) >= 4.5)
            }
        }
    }

    @Test fun clocksFitCompactCardsIncludingLargerSystemText() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            for (fontScale in listOf(1f, 1.3f)) for (theme in VisualTheme.entries) for (compact in listOf(false, true)) {
                val context = base.createConfigurationContext(Configuration(base.resources.configuration).apply { this.fontScale = fontScale })
                val density = context.resources.displayMetrics.density
                val view = GlanceController.widgetViews(context, paris, now, compact, ClockPreferences(visualTheme = theme)).apply(context, FrameLayout(context))
                val width = ((if (compact) 180 else 300) * density).toInt()
                view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                view.layout(0, 0, width, view.measuredHeight)
                assertTrue("Card height: $theme $compact $fontScale = ${view.measuredHeight / density}", view.measuredHeight / density <= 200)
                for (id in listOf(R.id.glance_solar, R.id.glance_local)) {
                    val clock = view.findViewById<TextClock>(id)
                    assertTrue("Clock fits: $theme $compact $fontScale", clock.paint.measureText("23:59") <= clock.width - clock.paddingLeft - clock.paddingRight + 1)
                }
            }
        }
    }

    @Test fun matchingSystemAppearanceUsesTheHostsCurrentMode() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            for (mode in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
                val context = base.createConfigurationContext(Configuration(base.resources.configuration).apply { uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode })
                val system = GlanceController.widgetViews(context, paris, now).apply(context, FrameLayout(context))
                val explicit = GlanceController.widgetViews(context, paris, now, settings = ClockPreferences(appearance = if (mode == Configuration.UI_MODE_NIGHT_YES) Appearance.DARK else Appearance.LIGHT)).apply(context, FrameLayout(context))
                assertEquals(explicit.findViewById<TextClock>(R.id.glance_solar).currentTextColor, system.findViewById<TextClock>(R.id.glance_solar).currentTextColor)
            }
        }
    }

    @Test fun shallowLandscapeCardsFitWithoutClippingTheClocks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val density = context.resources.displayMetrics.density
            for (theme in VisualTheme.entries) {
                val view = GlanceController.widgetViews(context, paris, now, settings = ClockPreferences(visualTheme = theme), short = true).apply(context, FrameLayout(context))
                val width = (150 * density).toInt()
                view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                view.layout(0, 0, width, view.measuredHeight)
                assertTrue("Shallow card: $theme", view.measuredHeight / density <= 110)
                for (id in listOf(R.id.glance_solar, R.id.glance_local)) {
                    val clock = view.findViewById<TextClock>(id)
                    assertTrue("Shallow clock: $theme", clock.paint.measureText("23:59") <= clock.width + 1)
                }
            }
        }
    }
}
