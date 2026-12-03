package com.zoneofyourown.solar

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.*
import com.zoneofyourown.solar.glance.GlanceController
import com.zoneofyourown.solar.ui.clockText
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class GlanceWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val paris = SavedPlace("paris", "Paris", Coordinates(48.85826, 2.2945), "Europe/Paris")

    @Before fun launch() {
        runBlocking {
            context.clockDataStore.edit { it.clear() }
            PreferencesStore(context).apply { savePlace(paris, select = true); setSeconds(false) }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("local-civil-time")
    }
    @After fun close() {
        scenario.close()
        runBlocking { PreferencesStore(context).setLockScreenCard(false); GlanceController.refresh(context) }
    }

    @Test fun allThemesCompareParisAgainstParisAndLabelPhoneClocksSeparately() {
        runBlocking { PreferencesStore(context).saveClocks(ClockSelection(local = true)) }
        for (theme in VisualTheme.entries) {
            compose.onNodeWithTag("nav-preferences").performClick()
            compose.onNodeWithTag("theme-${theme.name}").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onNodeWithTag("theme-${theme.name}").fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false } }
            compose.onNodeWithTag("nav-today").performClick()
            val now = Instant.now()
            val zone = ZoneId.of("Europe/Paris")
            compose.onNodeWithTag("local-civil-time").assert(
                hasText(clockText(now, zone, false), substring = true) or hasText(clockText(now.minusSeconds(60), zone, false), substring = true))
            compose.onNodeWithTag("today-details").performScrollTo().performClick()
            compose.onNodeWithTag("explain-difference").assert(hasText("local time", substring = true))
            compose.onNodeWithTag("explain-difference").assert(hasText("EST", substring = true).not())
            compose.onNodeWithTag("today-details-done").performClick()
        }
        compose.onNodeWithText("Phone time").assertExists()
    }

    @Test fun widgetIntentOpensItsSavedPlaceOnAColdLaunch() {
        scenario.close()
        runBlocking {
            val store = PreferencesStore(context)
            store.setWidgetPlace(paris.id)
            store.setLocationMode(LocationMode.EXAMPLE)
        }
        scenario = ActivityScenario.launch(GlanceController.openIntent(context))
        awaitTag("solar-time")
        compose.assertTodayCoordinates("48.85826, 2.29450", "Saved place")
    }

    @Test fun configureCardOpenPlaceAndHideItWithoutLeavingABackgroundNotification() {
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("open-widgets").performScrollTo().performClick()
        compose.onNodeWithTag("widget-use-current").performScrollTo().performClick()
        awaitTag("widget-place-name")
        compose.onNodeWithTag("widget-place-name").assertTextEquals("Paris")
        compose.onNodeWithTag("lock-card").performScrollTo().performClick()
        val manager = context.getSystemService(NotificationManager::class.java)
        compose.waitUntil(5_000) { manager.activeNotifications.any { it.id == GlanceController.NOTIFICATION_ID } }
        var notification = manager.activeNotifications.first { it.id == GlanceController.NOTIFICATION_ID }.notification
        assertEquals("Solar Time", notification.extras.getString("android.title"))
        compose.onNodeWithTag("lock-place-name").performScrollTo().performClick()
        compose.waitUntil(5_000) { manager.activeNotifications.firstOrNull()?.notification?.extras?.getString("android.title") == "Paris" }
        notification = manager.activeNotifications.first { it.id == GlanceController.NOTIFICATION_ID }.notification
        lateinit var launchedActivity: MainActivity
        lateinit var initialIntent: Intent
        scenario.onActivity { launchedActivity = it; initialIntent = Intent(it.intent) }
        try {
            notification.contentIntent.send()
            awaitTag("solar-time")
            compose.assertTodayCoordinates("48.85826, 2.29450")
        } finally {
            // ActivityScenario matches lifecycle callbacks by its original intent. onNewIntent
            // correctly replaces it in the app; restore only the test harness identity for cleanup.
            InstrumentationRegistry.getInstrumentation().runOnMainSync { launchedActivity.intent = initialIntent }
        }
        notification.actions.first { it.title == "Hide" }.actionIntent.send()
        compose.waitUntil(5_000) { manager.activeNotifications.none { it.id == GlanceController.NOTIFICATION_ID } }
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("open-widgets").performScrollTo().performClick()
        compose.onNodeWithTag("lock-card").performScrollTo().assertIsOff()
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
}
