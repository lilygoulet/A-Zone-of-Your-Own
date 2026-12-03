package com.zoneofyourown.solar

import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorybookWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    @Before fun launch() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            context.clockDataStore.edit { it.clear() }
            PreferencesStore(context).apply {
                setVisualTheme(VisualTheme.STORYBOOK); setSeconds(false)
                saveClocks(ClockSelection(local = true, utc = true))
                savePlace(SavedPlace("tokyo", "Tokyo", Coordinates(35.6762, 139.6503), "Asia/Tokyo"))
                savePlace(SavedPlace("pole", "North Pole", Coordinates(90.0, 0.0), "UTC"))
                setLocationMode(LocationMode.EXAMPLE)
            }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
    }
    @After fun close() { scenario.close() }

    @Test fun previewNoonNightAndLiveSurviveRecreation() {
        compose.onNodeWithTag("today-preview").performScrollTo().performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Live")
        compose.onNodeWithTag("day-jump-noon").performScrollTo().performClick()
        compose.onNodeWithTag("preview-solar-time").assertTextEquals("12:00")
        compose.onNodeWithTag("day-jump-night").performScrollTo().performClick()
        compose.onNodeWithTag("preview-civil-time").assertTextEquals("21:00")
        scenario.recreate(); awaitTag("day-mode")
        compose.onNodeWithTag("day-mode").assertTextEquals("Preview")
        compose.onNodeWithTag("preview-civil-time").assertTextEquals("21:00")
        compose.onNodeWithTag("day-now").performScrollTo().performClick()
        compose.onNodeWithTag("day-mode").assertTextEquals("Live")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
    }

    @Test fun detailsClocksAndQuickSwitchUseTheSameControlsAsOtherThemes() {
        compose.onNodeWithTag("coordinates").assertDoesNotExist()
        compose.onNodeWithTag("today-sun-events").assertIsDisplayed()
        compose.onNodeWithTag("today-details").performClick()
        compose.onNodeWithText("Seasonal correction").assertExists()
        compose.onNodeWithTag("today-details-done").performClick()
        compose.onNodeWithTag("card-utc").performScrollTo().performClick()
        compose.onNodeWithText("Daylight saving time is not in effect.").assertExists()
        compose.onNodeWithTag("clock-detail-done").performClick()
        compose.onNodeWithTag("quick-place-switcher").performClick()
        compose.onNodeWithTag("quick-place-Tokyo").performScrollTo().performClick()
        compose.assertTodayCoordinates("35.67620, 139.65030")
        compose.assertTodayZone("Place zone · Asia/Tokyo")
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("clock-local").assertIsOn()
        compose.onNodeWithText("Cancel", substring = false).performClick()
        awaitTag("solar-time")
    }

    @Test fun largerTextLandscapeKeepsPreviewDateAndControlsReachable() {
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("pref-text-size").performScrollTo().performClick()
        compose.onNodeWithText("Larger", substring = false).performClick()
        compose.onNodeWithTag("nav-today").performClick()
        compose.onNodeWithTag("today-preview").performScrollTo().performClick()
        compose.onNodeWithTag("day-next").performScrollTo().performClick()
        val date = compose.onNodeWithTag("day-date").fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        compose.onNodeWithTag("day-jump-noon").performScrollTo().performClick()
        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(5_000) { ApplicationProvider.getApplicationContext<Context>().resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE }
        compose.onNodeWithTag("day-date").assertTextEquals(date)
        compose.onNodeWithTag("preview-solar-time").performScrollTo().assertTextEquals("12:00")
        compose.onNodeWithTag("day-jump-night").performScrollTo().performClick()
        compose.onNodeWithTag("preview-civil-time").assertTextEquals("21:00")
        scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }

    @Test fun polarDatesKeepMissingHorizonEventsDisabled() {
        compose.onNodeWithTag("quick-place-switcher").performClick()
        compose.onNodeWithTag("quick-place-North Pole").performScrollTo().performClick()
        compose.onNodeWithTag("today-preview").performScrollTo().performClick()
        compose.onNodeWithTag("day-date").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Switch to text input mode").performClick()
        compose.onNodeWithText("Date", substring = false).performTextReplacement("12212026")
        compose.onNodeWithText("Choose date").performClick()
        compose.onNodeWithTag("day-jump-sunrise").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("day-jump-sunset").assertIsNotEnabled()
        compose.onNodeWithText("Sun stays below the horizon on this date.").performScrollTo().assertIsDisplayed()
    }
    private fun awaitTag(tag: String) { compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }; compose.waitForIdle() }
}
