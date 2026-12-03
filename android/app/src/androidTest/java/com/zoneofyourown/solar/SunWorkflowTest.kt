package com.zoneofyourown.solar

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class SunWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    @Before fun launch() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            context.clockDataStore.edit { it.clear() }
            PreferencesStore(context).savePlace(SavedPlace("tokyo","Tokyo home",Coordinates(35.6762,139.6503),"Asia/Tokyo"))
        }
        scenario=ActivityScenario.launch(MainActivity::class.java)
        awaitTag("choose-example")
        compose.onNodeWithTag("choose-example").performClick()
        awaitTag("solar-time")
    }
    @After fun close() { scenario.close() }

    @Test fun dailyPreviewScrubsJumpsAndReturnsToLiveWithoutChangingToday() {
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("theme-PIXEL").performScrollTo().performClick()
        compose.onNodeWithTag("nav-today").performClick()
        compose.onNodeWithTag("sun-scene").performScrollTo().performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Live")
        compose.onNodeWithTag("day-next").performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Preview")
        compose.onNodeWithTag("day-slider").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        compose.onNodeWithTag("preview-civil-time").assertTextEquals("00:30")
        capture("preview-night")
        compose.onNodeWithTag("day-jump-noon").performScrollTo().performClick()
        compose.onNodeWithTag("preview-solar-time").assertTextEquals("12:00")
        compose.onNodeWithTag("sun-scene").performScrollTo()
        capture("preview-noon")
        scenario.recreate()
        awaitTag("day-mode")
        compose.onNodeWithTag("day-mode").assertTextEquals("Preview")
        compose.onNodeWithTag("day-now").performScrollTo().performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Live")
        compose.onNodeWithContentDescription("Back",useUnmergedTree=true).performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
        compose.onNodeWithTag("solar-time").assertExists()
    }

    @Test fun allThemesAndReducedMotionPersistWithoutChangingClocks() {
        for(theme in VisualTheme.entries) {
            compose.onNodeWithTag("nav-preferences").performClick()
            compose.onNodeWithTag("theme-${theme.name}").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onNodeWithTag("theme-${theme.name}").isSelected() }
            capture("preferences-${theme.name.lowercase()}")
            compose.onNodeWithTag("nav-today").performClick()
            compose.assertTodayCoordinates("35.91320, -79.05580")
            capture("today-${theme.name.lowercase()}")
        }
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-reduced-motion").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onNodeWithTag("pref-reduced-motion").isOn() }
        scenario.close(); scenario=ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("theme-PIXEL").assertIsSelected()
        compose.onNodeWithTag("pref-reduced-motion").performScrollTo().assertIsOn()
    }

    @Test fun quickSwitchUsesPlaceZoneAndPersistsAndDismissDoesNotChangePlace() {
        compose.onNodeWithTag("quick-place-switcher").performClick()
        capture("quick-places")
        compose.onNodeWithTag("close-place-switcher").performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
        compose.onNodeWithTag("quick-place-switcher").performClick()
        compose.onNodeWithTag("quick-place-Tokyo home").performScrollTo().performClick()
        compose.assertTodayCoordinates("35.67620, 139.65030")
        compose.assertTodayZone("Place zone · Asia/Tokyo")
        compose.onNodeWithTag("sun-scene").performScrollTo().performClick()
        compose.onNodeWithText("Place zone · Asia/Tokyo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Back",useUnmergedTree=true).performClick()
        scenario.close();scenario=ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.assertTodayCoordinates("35.67620, 139.65030")
        compose.onNodeWithTag("quick-place-switcher").performClick()
        compose.onNodeWithTag("quick-example").performScrollTo().performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
    }

    @Test fun previewAndThemeControlsStayReachableInLandscape() {
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("theme-PIXEL").performClick()
        compose.onNodeWithTag("pref-text-size").performScrollTo().performClick()
        compose.onNodeWithText("Larger",substring=false).performClick()
        compose.onNodeWithTag("nav-today").performClick()
        compose.onNodeWithTag("sun-scene").performScrollTo().performClick()
        scenario.onActivity { it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(5_000) { ApplicationProvider.getApplicationContext<Context>().resources.configuration.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE }
        compose.onNodeWithTag("day-jump-sunset").performScrollTo().performClick()
        compose.onNodeWithTag("day-slider").performScrollTo().assertIsDisplayed()
        capture("preview-landscape")
        compose.onNodeWithTag("day-now").performScrollTo().performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Live")
        scenario.onActivity { it.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }
    private fun awaitTag(tag:String) { compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() };compose.waitForIdle() }
    private fun SemanticsNodeInteraction.isSelected() = runCatching { assertIsSelected();true }.getOrDefault(false)
    private fun SemanticsNodeInteraction.isOn() = runCatching { assertIsOn();true }.getOrDefault(false)
    private fun capture(name:String) {
        compose.mainClock.advanceTimeBy(500);compose.waitForIdle()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val dir=File(instrumentation.targetContext.getExternalFilesDir(null),"sun-screenshots").apply {mkdirs()}
        val bitmap=checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        FileOutputStream(File(dir,"$name.png")).use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
        bitmap.recycle()
    }
}
