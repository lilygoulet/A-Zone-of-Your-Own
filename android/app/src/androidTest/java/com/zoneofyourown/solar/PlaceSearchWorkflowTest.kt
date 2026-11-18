package com.zoneofyourown.solar

import android.app.Application
import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.core.Coordinates
import com.zoneofyourown.solar.core.LocationMode
import com.zoneofyourown.solar.data.clockDataStore
import com.zoneofyourown.solar.location.PlaceMatch
import com.zoneofyourown.solar.location.PlaceSearchClient
import com.zoneofyourown.solar.location.PlaceTimeZoneClient
import com.zoneofyourown.solar.ui.SolarApp
import com.zoneofyourown.solar.ui.clockText
import com.zoneofyourown.solar.core.SunCalculator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class PlaceSearchWorkflowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var scenario: ActivityScenario<MainActivity>
    private lateinit var model: SolarViewModel
    private val paris = PlaceMatch("osm:W:1", "Eiffel Tower", "Paris, France", Coordinates(48.85826, 2.29450))
    private val tokyo = PlaceMatch("osm:N:2", "東京駅", "Tokyo, Japan", Coordinates(35.68124, 139.76712))
    private var response: suspend (String) -> List<PlaceMatch> = { listOf(paris) }
    private var calls = 0
    private var zoneCalls = 0
    private var zoneResponse: suspend (Coordinates) -> String = { if (it == tokyo.coordinates) "Asia/Tokyo" else "Europe/Paris" }

    @Before fun launch() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { context.clockDataStore.edit { it.clear() } }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { activity ->
            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SolarViewModel(activity.application as Application,
                        PlaceSearchClient { query -> calls++; response(query) },
                        PlaceTimeZoneClient { coordinates -> zoneCalls++; zoneResponse(coordinates) }) as T
            }
            model = ViewModelProvider(activity, factory)["place-search-test", SolarViewModel::class.java]
            activity.setContent { SolarApp(model, {}, {}, {}, {}) }
        }
        awaitTag("choose-example")
        compose.onNodeWithTag("choose-example").performClick()
        compose.onNodeWithTag("nav-places").performClick()
        compose.onNodeWithTag("places-search-tab").performClick()
    }

    @After fun close() { scenario.close() }

    @Test fun oneTimeSearchCanBeSavedAsDefaultAndRestoresAfterAnotherSearch() {
        compose.onNodeWithTag("place-search").performTextInput("Paris")
        compose.onNodeWithTag("search-online").performClick(); awaitTag("search-use-${paris.id}")
        compose.onNodeWithTag("search-use-${paris.id}").performClick(); awaitTag("solar-time")
        compose.onNodeWithTag("save-current-default").performScrollTo().performClick()
        compose.waitUntil(5_000) { model.preferences.defaultPlaceId != null }
        compose.runOnIdle { model.useSearchResult(tokyo) }
        compose.waitUntil(5_000) { model.position?.coordinates == tokyo.coordinates }
        scenario.close(); scenario = ActivityScenario.launch(MainActivity::class.java); awaitTag("solar-time")
        compose.assertTodayCoordinates("48.85826, 2.29450", "Saved place")
    }

    @Test fun typingStaysLocalThenResultSetsTheCurrentCoordinates() {
        compose.onNodeWithTag("search-online").assertIsNotEnabled()
        compose.onNodeWithTag("place-search").performTextInput("Eiffel Tower Paris")
        compose.runOnIdle { assertEquals(0, calls) }
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-use-${paris.id}")
        compose.onNodeWithText("Paris, France").assertExists()
        compose.onNodeWithTag("search-result-${paris.id}").performClick()
        awaitTag("solar-time")
        compose.assertTodayCoordinates("48.85826, 2.29450", "Search result")
        val localZone = ZoneId.of("Europe/Paris")
        val day = SunCalculator.day(model.now.atZone(localZone).toLocalDate(), paris.coordinates, localZone)
        compose.onNodeWithText(clockText(day.sunrise!!, localZone, false)).assertExists()
        compose.onNodeWithText(clockText(day.sunset!!, localZone, false)).assertExists()
        compose.runOnIdle {
            assertEquals(LocationMode.SEARCH, model.position?.mode)
            assertEquals("Europe/Paris", model.position?.zoneId)
            assertTrue(model.preferences.places.isEmpty())
        }
    }

    @Test fun savesCoordinatesAndZoneThenRestoresThePlaceWithoutSearching() {
        compose.onNodeWithTag("place-search").performTextInput("Eiffel Tower")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-save-${paris.id}")
        compose.onNodeWithTag("search-save-${paris.id}").performScrollTo().performClick()
        awaitTag("place-name")
        compose.onNodeWithTag("place-latitude").assertTextContains("48.85826")
        compose.onNodeWithTag("place-longitude").assertTextContains("2.2945")
        compose.onNodeWithTag("place-zone").performScrollTo().assertTextContains("Europe/Paris")
        compose.onNodeWithTag("save-place").performClick()
        awaitTag("solar-time")
        compose.runOnIdle { assertEquals("Europe/Paris", model.position?.zoneId) }
        scenario.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitTag("solar-time")
        compose.assertTodayCoordinates("48.85826, 2.29450", "Saved place")
        assertEquals(1, calls)
        assertEquals(1, zoneCalls)
    }

    @Test fun showsConnectionErrorAndRetryThenEmptyResultsAndLocalFallback() {
        response = { throw IOException("Offline") }
        compose.onNodeWithTag("place-search").performTextInput("Tokyo")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("place-search-error")
        compose.onNodeWithTag("city-use-Tokyo").performScrollTo().assertExists()
        response = { emptyList() }
        compose.onNodeWithTag("retry-place-search").performScrollTo().performClick()
        awaitTag("place-search-empty")
        compose.onNodeWithTag("place-search-error").assertDoesNotExist()
        compose.onNodeWithTag("city-use-Tokyo").performScrollTo().performClick()
        compose.assertTodayCoordinates("35.67620, 139.65030")
    }

    @Test fun queryChangeDiscardsLateResultsAndRepeatedSubmitStaysSingle() {
        val pending = CompletableDeferred<List<PlaceMatch>>()
        response = { query -> if (query == "Paris") pending.await() else listOf(tokyo) }
        compose.onNodeWithTag("place-search").performTextInput("Paris")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("place-search-loading")
        compose.runOnIdle { model.searchPlaces(); assertEquals(1, calls) }
        compose.onNodeWithTag("place-search").performTextReplacement("東京駅")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-use-${tokyo.id}")
        pending.complete(listOf(paris))
        compose.waitForIdle()
        compose.onNodeWithTag("search-use-${paris.id}").assertDoesNotExist()
        compose.onNodeWithTag("search-use-${tokyo.id}").performClick()
        awaitTag("solar-time")
        compose.assertTodayCoordinates("35.68124, 139.76712")
        assertEquals(2, calls)
        compose.runOnIdle { assertEquals("Asia/Tokyo", model.position?.zoneId) }
    }

    @Test fun zoneFailureKeepsCurrentPlaceAndRetryUsesTheSelectedLocalZone() {
        zoneResponse = { throw IOException("Offline") }
        compose.onNodeWithTag("place-search").performTextInput("Paris")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-use-${paris.id}")
        compose.onNodeWithTag("search-use-${paris.id}").performClick()
        awaitTag("place-zone-error")
        compose.runOnIdle {
            assertEquals(Coordinates.CHAPEL_HILL, model.position?.coordinates)
            assertEquals("America/New_York", model.position?.zoneId)
        }
        zoneResponse = { "Europe/Paris" }
        compose.onNodeWithTag("retry-place-zone").performClick()
        awaitTag("solar-time")
        compose.assertTodayZone("Place zone · Europe/Paris")
        compose.runOnIdle { assertEquals("Europe/Paris", model.position?.zoneId) }
        assertEquals(2, zoneCalls)
    }

    @Test fun cancelledZoneLookupCannotReplaceANewerPlace() {
        val pending = CompletableDeferred<String>()
        zoneResponse = { pending.await() }
        compose.onNodeWithTag("place-search").performTextInput("Paris")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-use-${paris.id}")
        compose.onNodeWithTag("search-use-${paris.id}").performClick()
        awaitTag("place-zone-loading")
        compose.onNodeWithTag("cancel-place-zone").performClick()
        compose.runOnIdle { assertEquals(Coordinates.CHAPEL_HILL, model.position?.coordinates) }
        response = { listOf(tokyo) }
        zoneResponse = { "Asia/Tokyo" }
        compose.onNodeWithTag("place-search").performTextReplacement("Tokyo")
        compose.onNodeWithTag("search-online").performClick()
        awaitTag("search-use-${tokyo.id}")
        compose.onNodeWithTag("search-use-${tokyo.id}").performClick()
        awaitTag("solar-time")
        pending.complete("Europe/Paris")
        compose.runOnIdle {
            assertEquals(tokyo.coordinates, model.position?.coordinates)
            assertEquals("Asia/Tokyo", model.position?.zoneId)
        }
    }

    private fun awaitTag(tag: String) {
        compose.waitUntil(8_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
}
