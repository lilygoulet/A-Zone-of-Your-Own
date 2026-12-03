package com.zoneofyourown.solar

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExperienceWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val context = ApplicationProvider.getApplicationContext<Context>()
    @Before fun launch() {
        runBlocking {
            context.clockDataStore.edit { it.clear() }
            PreferencesStore(context).apply {
                savePlace(SavedPlace("paris", "Paris", Coordinates(48.85826, 2.2945), "Europe/Paris"))
                savePlace(SavedPlace("sydney", "Sydney", Coordinates(-33.9,151.2), "Australia/Sydney"))
                setLocationMode(LocationMode.EXAMPLE); setSeconds(false)
            }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java); awaitTag("solar-time")
    }
    @After fun close() { scenario.close() }

    @Test fun searchTextDoesNotHideSavedPlacesAndManagementLivesInMenus() {
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("edit-place-Paris").assertDoesNotExist()
        compose.onNodeWithTag("places-search-tab").performClick()
        compose.onNodeWithTag("place-search").performTextInput("Tokyo")
        compose.onNodeWithTag("places-saved-tab").performClick()
        compose.onNodeWithTag("use-place-Paris").assertIsDisplayed()
        compose.onNodeWithTag("use-place-Sydney").assertIsDisplayed()
        compose.onNodeWithTag("place-menu-Paris").performClick()
        compose.onNodeWithTag("edit-place-Paris").performClick()
        compose.onNodeWithTag("place-name").performTextReplacement("Paris trip")
        compose.onNodeWithTag("save-place").performClick(); awaitTag("use-place-Paris trip")
        compose.onNodeWithTag("places-search-tab").performClick()
        compose.onNodeWithTag("place-search").assertTextContains("Tokyo")
        compose.onNodeWithTag("places-saved-tab").performClick()
        compose.onNodeWithTag("use-place-Paris trip").performClick()
        compose.assertTodayCoordinates("48.85826, 2.29450")
    }

    @Test fun explicitDefaultSurvivesTemporarySelectionAndDeletionClearsIt() {
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("place-menu-Paris").performClick()
        compose.onNodeWithTag("default-place-Paris").performClick()
        compose.waitUntil(5_000) { runBlocking { PreferencesStore(context).preferences.first().defaultPlaceId == "paris" } }
        scenario.onActivity { ViewModelProvider(it)[SolarViewModel::class.java].useCity(Places.cities.first { it.name == "Tokyo" }) }
        compose.assertTodayCoordinates("35.67620, 139.65030")
        scenario.close(); scenario = ActivityScenario.launch(MainActivity::class.java); awaitTag("solar-time")
        compose.assertTodayCoordinates("48.85826, 2.29450")
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("place-menu-Paris").performClick()
        compose.onNodeWithTag("delete-place-Paris").performClick()
        compose.onNodeWithTag("confirm-delete-place").performClick()
        compose.waitUntil(5_000) { runBlocking { PreferencesStore(context).preferences.first().defaultPlaceId == null } }
        scenario.close(); scenario = ActivityScenario.launch(MainActivity::class.java); awaitTag("choose-example")
    }

    @Test fun homeKeepsKeyControlsVisibleAndDetailsOutOfTheFirstScreenInAllThemes() {
        for (theme in VisualTheme.entries) {
            compose.onNodeWithTag("nav-preferences").performClick()
            compose.onNodeWithTag("theme-${theme.name}").performScrollTo().performClick()
            compose.waitUntil(5_000) { compose.onNodeWithTag("theme-${theme.name}").fetchSemanticsNode().config.getOrElse(SemanticsProperties.Selected) { false } }
            compose.onNodeWithTag("nav-today").performClick()
            for (tag in listOf("quick-place-switcher", "solar-time", "local-civil-time", "sun-scene", "today-sun-events", "today-details", "today-preview")) compose.onNodeWithTag(tag).assertIsDisplayed()
            compose.onNodeWithTag("coordinates").assertDoesNotExist()
            compose.onNodeWithText("Seasonal correction", substring = false).assertDoesNotExist()
            compose.assertTodayCoordinates("35.91320, -79.05580")
        }
    }

    @Test fun solsticeShortcutsCompareDaylightAndSunHeightInBothHemispheres() {
        for (southern in listOf(false, true)) {
            if (southern) {
                compose.onNodeWithTag("nav-places").performClick()
                compose.onNodeWithTag("use-place-Sydney").performClick()
            }
            compose.onNodeWithTag("nav-explore").performClick()
            compose.onNodeWithTag("season-summer").performClick()
            val summerHeight = text("season-elevation").removeSuffix("°").toDouble()
            val summerLight = daylightMinutes(text("season-daylight"))
            compose.onNodeWithTag("season-winter").performClick()
            assertTrue(summerHeight > text("season-elevation").removeSuffix("°").toDouble())
            assertTrue(summerLight > daylightMinutes(text("season-daylight")))
            compose.onNodeWithTag("daylight-vs-correction").performScrollTo().assertIsDisplayed()
            compose.onNodeWithTag("season-today").performScrollTo().performClick()
            compose.onNodeWithTag("season-today").assertIsSelected()
        }
    }
    private fun daylightMinutes(value: String): Int { val parts = Regex("\\d+").findAll(value).map { it.value.toInt() }.toList(); return parts[0]*60 + parts[1] }
    private fun text(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.Text].first().text
    private fun awaitTag(tag: String) { compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }; compose.waitForIdle() }
}
