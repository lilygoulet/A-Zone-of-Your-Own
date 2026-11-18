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
        compose.assertTodayCoordinates("35.91320, -79.05580")
        capture("01-solar-time")
        compose.onNodeWithTag("today-details").performScrollTo().performClick()
        compose.onNodeWithText("Seasonal correction").assertExists()
        capture("05-calculation")
        compose.onNodeWithTag("today-details-done").performClick()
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
        compose.assertTodayCoordinates("0.00000, 0.00000", "Manual location")
    }

    @Test fun exploreMovesBetweenDatesWithoutChangingLiveLocation() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-explore").performClick()
        compose.onNodeWithTag("season-clock-details").performScrollTo().performClick()
        compose.onNodeWithTag("explore-correction").assertExists()
        val initial = compose.onNodeWithTag("explore-date").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        compose.onNodeWithTag("next-day").performScrollTo().performClick()
        val changed = compose.onNodeWithTag("explore-date").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        org.junit.Assert.assertNotEquals(initial, changed)
        compose.onNodeWithTag("explore-noon").performScrollTo().assertIsDisplayed()
        capture("06-seasonal-exploration")
        compose.onNodeWithTag("nav-today").performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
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

    @Test fun savedPlaceCanBeCreatedEditedRestoredAndDeleted() {
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("places-search-tab").performClick()
        compose.onNodeWithTag("place-search").performTextInput("Tokyo")
        compose.onNodeWithTag("city-save-Tokyo").performScrollTo().performClick()
        compose.onNodeWithTag("place-name").performTextReplacement("Japan trip")
        compose.onNodeWithTag("save-place").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("save-place").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("place-search").performTextClearance()
        compose.onNodeWithTag("places-saved-tab").performClick()
        awaitTag("use-place-Japan trip")
        capture("09-places")
        compose.onNodeWithTag("use-place-Japan trip").performScrollTo().performClick()
        compose.assertTodayCoordinates("35.67620, 139.65030")
        scenario.close(); scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.onNodeWithText("Japan trip").assertExists()
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("place-menu-Japan trip").performScrollTo().performClick()
        compose.onNodeWithTag("edit-place-Japan trip").performScrollTo().performClick()
        compose.onNodeWithTag("place-name").performTextReplacement("Tokyo home")
        compose.onNodeWithTag("save-place").performClick()
        awaitTag("use-place-Tokyo home")
        compose.onNodeWithTag("use-place-Tokyo home").performScrollTo().performClick()
        compose.onNodeWithText("Tokyo home").assertExists()
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("place-menu-Tokyo home").performScrollTo().performClick()
        compose.onNodeWithTag("delete-place-Tokyo home").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-delete-place").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("use-place-Tokyo home").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("nav-today").performClick()
        awaitTag("choose-example")
    }

    @Test fun invalidPlaceCannotBeSavedAndCancelDiscardsDraft() {
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("add-place").performClick()
        compose.onNodeWithTag("place-name").performTextInput("Invalid")
        compose.onNodeWithTag("place-latitude").performTextInput("100")
        compose.onNodeWithTag("place-longitude").performTextInput("0")
        compose.onNodeWithTag("save-place").performClick()
        compose.onNodeWithTag("place-error").assertExists()
        compose.onNodeWithText("Cancel", substring = false).performClick()
        compose.onNodeWithTag("use-place-Invalid").assertDoesNotExist()
    }

    @Test fun clockOrderingAndDetailsWorkAfterReopen() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("clock-local").performScrollTo().performClick()
        compose.onNodeWithTag("clock-utc").performScrollTo().performClick()
        compose.onNodeWithTag("move-up-utc").performScrollTo().performClick()
        capture("10-clock-order")
        compose.onNodeWithTag("save-clocks").performClick()
        awaitTag("solar-time")
        compose.onNodeWithTag("card-utc").performScrollTo().performClick()
        capture("11-clock-details")
        compose.onNodeWithText("Daylight saving time is not in effect.").assertExists()
        compose.onNodeWithText("Done", substring = false).performClick()
        scenario.close(); scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.onNodeWithContentDescription("Clock settings").performClick()
        compose.onNodeWithTag("move-up-utc").assertIsNotEnabled()
    }

    @Test fun exploreKeepsDateAcrossTabsAndChangesComparisonZone() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-explore").performClick()
        compose.onNodeWithTag("season-clock-details").performScrollTo().performClick()
        compose.onNodeWithTag("next-day").performScrollTo().performClick()
        val selected = compose.onNodeWithTag("explore-date").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString { it.text }
        compose.onNodeWithTag("explore-zone").performScrollTo().performClick()
        compose.onNodeWithText("UTC", substring = false).performClick()
        compose.onNodeWithTag("nav-today").performClick()
        compose.onNodeWithTag("nav-explore").performClick()
        compose.onNodeWithTag("season-clock-details").performScrollTo().performClick()
        compose.onNodeWithTag("explore-date").assertTextEquals(selected)
        compose.onNodeWithText("UTC ▾").assertExists()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("open-help").performScrollTo().performClick()
        compose.onNodeWithText("What is saved or shared?").performScrollTo().performClick()
        capture("12-help")
    }

    @Test fun deniedLocationRequestKeepsExistingExampleAndBackNavigation() {
        compose.onNodeWithTag("choose-example").performClick()
        scenario.onActivity {
            val model = androidx.lifecycle.ViewModelProvider(it)[SolarViewModel::class.java]
            model.openLocation()
            model.permissionDenied()
        }
        compose.onNodeWithText("Location access wasn’t granted.", substring = true).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.assertTodayCoordinates("35.91320, -79.05580")
        compose.onNodeWithTag("solar-time").assertExists()
    }

    @Test fun preferenceResetPreservesSavedPlacesAndClearRemovesThem() {
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("save-current-place").performScrollTo().performClick()
        compose.onNodeWithTag("save-place").performClick()
        awaitTag("solar-time")
        // The save confirmation overlays the bottom of Preferences until dismissed.
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Dismiss").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Dismiss").performClick()
        compose.onNodeWithTag("nav-places").performClick()
        awaitTag("use-place-Chapel Hill")
        compose.onNodeWithTag("use-place-Chapel Hill").performScrollTo().performClick()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithText("Restore default preferences").performScrollTo().performClick()
        capture("13-restore-confirmation")
        compose.onNodeWithText("Restore defaults", substring = false).performClick()
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("use-place-Chapel Hill").assertExists()
        compose.onNodeWithTag("nav-preferences").performClick()
        compose.onNodeWithTag("clear-places").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-clear-places").performClick()
        compose.onNodeWithTag("nav-places").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("use-place-Chapel Hill").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("nav-today").performClick()
        awaitTag("choose-example")
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(350)
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        val directory = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        FileOutputStream(File(directory, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
