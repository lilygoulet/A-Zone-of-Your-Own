package com.zoneofyourown.solar

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zoneofyourown.solar.data.clockDataStore
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before fun launchFreshApp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { context.clockDataStore.edit { it.clear() } }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("choose-example")
    }
    @After fun close() { scenario.close() }

    @Test fun exampleClocksAndPreferencesSurviveActivityRelaunch() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("coordinates").assertTextEquals("35.91320, -79.05580")
        capture("01-solar-time")
        compose.onNodeWithTag("explain-difference").performClick()
        compose.onNodeWithText("Seasonal correction").assertExists()
        capture("05-calculation")
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("clock-local").performClick()
        compose.onNodeWithTag("clock-utc").performClick()
        compose.onNodeWithTag("clock-home").performScrollTo().performClick()
        compose.onNodeWithTag("zone-search").performScrollTo().performTextInput("Shanghai")
        compose.onNodeWithTag("zone-Asia/Shanghai").performScrollTo().performClick()
        capture("02-clock-settings")
        compose.onNodeWithTag("save-clocks").performClick()
        awaitTag("solar-time")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Home · Shanghai").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Home · Shanghai").assertExists()
        compose.onNodeWithText("Home · Shanghai").performScrollTo()
        capture("03-comparison-clocks")
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-seconds").performClick()
        compose.waitUntil(5_000) {
            compose.onNodeWithTag("pref-seconds").fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.Off
        }
        compose.onNodeWithTag("pref-appearance").performClick()
        compose.onNodeWithText("Dark", substring = false).performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Dark ▾").fetchSemanticsNodes().isNotEmpty() }
        capture("04-preferences")
        compose.waitForIdle()
        scenario.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.onNodeWithText("Home · Shanghai").assertExists()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-seconds").assertIsOff()
        compose.onNodeWithText("Dark ▾").assertExists()
    }

    @Test fun cancelDoesNotApplyClockDraft() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("clock-utc").performClick()
        compose.onNodeWithText("Cancel", substring = false).performClick()
        compose.onNodeWithText("UTC", substring = false).assertDoesNotExist()
    }

    @Test fun manualCoordinatesRejectInvalidInputAndAcceptZero() {
        compose.onNodeWithText("Enter coordinates", substring = false).performClick()
        compose.onNodeWithTag("manual-latitude").performTextInput("95")
        compose.onNodeWithTag("manual-longitude").performTextInput("0")
        compose.onNodeWithText("Use these coordinates").performScrollTo().performClick()
        compose.onNodeWithTag("manual-error").assertExists()
        compose.onNodeWithTag("manual-latitude").performScrollTo().performTextReplacement("0")
        compose.onNodeWithText("Use these coordinates").performScrollTo().performClick()
        compose.onNodeWithTag("coordinates").assertTextEquals("0.00000, 0.00000")
        compose.onNodeWithText("Manual location").assertExists()
    }

    @Test fun exploreMovesBetweenDatesWithoutChangingLiveLocation() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-explore").performClick()
        compose.onNodeWithTag("explore-correction").assertExists()
        val initial = compose.onNodeWithTag("explore-date").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        compose.onNodeWithTag("next-day").performScrollTo().performClick()
        val changed = compose.onNodeWithTag("explore-date").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        org.junit.Assert.assertNotEquals(initial, changed)
        compose.onNodeWithTag("explore-noon").performScrollTo().assertIsDisplayed()
        capture("06-seasonal-exploration")
        compose.onNodeWithTag("nav-today").performClick()
        compose.onNodeWithTag("coordinates").assertTextEquals("35.91320, -79.05580")
    }

    @Test fun worldClocksRespectCapacityAndPersistWithDisplayChoices() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("world-search").performScrollTo().performTextInput("Tokyo")
        compose.onNodeWithTag("world-Asia/Tokyo").performScrollTo().performClick()
        compose.onNodeWithTag("clock-local").performScrollTo().performClick()
        compose.onNodeWithTag("clock-utc").performScrollTo().performClick()
        compose.onNodeWithTag("clock-mean").performScrollTo().performClick()
        compose.onNodeWithTag("clock-home").assertIsNotEnabled()
        compose.onNodeWithTag("save-clocks").performClick()
        awaitTag("solar-time")
        compose.onNodeWithText("Tokyo", substring = false).performScrollTo().assertIsDisplayed()
        capture("07-world-clocks")
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-awake").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onNodeWithTag("pref-awake").fetchSemanticsNode().config[SemanticsProperties.ToggleableState] == ToggleableState.On }
        scenario.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.onNodeWithText("Tokyo", substring = false).assertExists()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-awake").performScrollTo().assertIsOn()
    }

    @Test fun largeTextAndLandscapeKeepNavigationAndClockUsable() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-text-size").performClick()
        compose.onNodeWithText("Larger", substring = false).performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Larger ▾").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("nav-today").performClick()
        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(5_000) { ApplicationProvider.getApplicationContext<Context>().resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE }
        compose.onNodeWithTag("solar-time").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("nav-preferences").assertIsDisplayed()
        capture("08-landscape-large-text")
        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        FileOutputStream(File(directory, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
