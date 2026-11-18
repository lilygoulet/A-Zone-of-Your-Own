package com.zoneofyourown.solar

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageTest {
    @Test fun defaultPlaceIsIndependentOfTemporaryLocationAndResetPreservesIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear() }
        val store = PreferencesStore(context)
        val place = SavedPlace("default", "Paris", Coordinates(48.85826, 2.2945), "Europe/Paris")
        store.savePlace(place, makeDefault = true)
        assertEquals(place.id, store.preferences.first().activePlaceId)
        assertEquals(place.id, store.preferences.first().defaultPlaceId)
        store.setLocationMode(LocationMode.SEARCH)
        store.resetDisplayAndClocks()
        assertEquals(place.id, store.preferences.first().defaultPlaceId)
        assertEquals(LocationMode.SEARCH, store.preferences.first().locationMode)
        store.savePlace(place.copy(name = "Paris home"))
        assertEquals("Paris home", store.preferences.first().places.single().name)
        assertEquals(place.id, store.preferences.first().defaultPlaceId)
        assertTrue(runCatching { store.setDefaultPlace("missing") }.isFailure)
        store.savePlace(place, clearDefault = true)
        assertNull(store.preferences.first().defaultPlaceId)
        store.setDefaultPlace(place.id)
        store.clearPlaces()
        assertNull(store.preferences.first().defaultPlaceId)
    }
    @Test fun deletingTheWidgetPlaceClearsItsReferenceAndDisablesTheCard() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear() }
        val store = PreferencesStore(context)
        val place = SavedPlace("widget", "Paris", Coordinates(48.85826, 2.2945), "Europe/Paris")
        store.savePlace(place, forWidget = true)
        store.setLockScreenCard(true)
        store.setLockScreenPlaceName(true)
        store.resetDisplayAndClocks()
        assertEquals(place.id, store.preferences.first().widgetPlaceId)
        assertTrue(store.preferences.first().lockScreenCard)
        store.deletePlace(place.id)
        assertNull(store.preferences.first().widgetPlaceId)
        assertFalse(store.preferences.first().lockScreenCard)
        assertFalse(store.preferences.first().lockScreenPlaceName)
        assertTrue(runCatching { store.setLockScreenCard(true) }.isFailure)
    }

    @Test fun clearPlacesAlsoRemovesWidgetData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear() }
        val store = PreferencesStore(context)
        store.savePlace(SavedPlace("a", "A", Coordinates(0.0, 0.0)), forWidget = true)
        store.setLockScreenCard(true)
        store.clearPlaces()
        assertNull(store.preferences.first().widgetPlaceId)
        assertFalse(store.preferences.first().lockScreenCard)
    }

    @Test fun savingAndSelectingAPlaceIsAtomicAndRepeatSaveUpdatesIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear() }
        val store = PreferencesStore(context)
        val place = SavedPlace("osm:W:1", "Eiffel Tower", Coordinates(48.85826, 2.2945), "Europe/Paris")
        store.savePlace(place, select = true)
        val selected = store.preferences.first()
        assertEquals(place.id, selected.activePlaceId)
        assertEquals(LocationMode.SAVED, selected.locationMode)
        assertEquals(listOf(place), selected.places)
        store.savePlace(place.copy(name = "Paris trip"), select = true)
        assertEquals(1, store.preferences.first().places.size)
        assertEquals("Paris trip", store.preferences.first().places.single().name)
    }

    @Test fun missingOrUnknownThemeMigratesSafelyAndResetKeepsPlaces() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear(); it[stringPreferencesKey("visual_theme")] = "future-theme" }
        val store = PreferencesStore(context)
        assertEquals(VisualTheme.CLASSIC, store.preferences.first().visualTheme)
        assertFalse(store.preferences.first().reducedMotion)
        store.savePlace(SavedPlace("home", "Home", Coordinates.CHAPEL_HILL))
        store.setVisualTheme(VisualTheme.STORYBOOK)
        store.setReducedMotion(true)
        store.setLocationMode(LocationMode.SAVED,"home")
        assertEquals(VisualTheme.STORYBOOK, store.preferences.first().visualTheme)
        assertTrue(store.preferences.first().reducedMotion)
        store.resetDisplayAndClocks()
        val reset = store.preferences.first()
        assertEquals(VisualTheme.CLASSIC, reset.visualTheme)
        assertFalse(reset.reducedMotion)
        assertEquals("home", reset.activePlaceId)
        assertEquals(1, reset.places.size)
    }

    @Test fun malformedPlaceIsSkippedWithoutLosingOtherPlaces() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit {
            it.clear()
            it[stringPreferencesKey("saved_places")] = """[{"id":"bad","name":"Broken","lat":100,"lon":0},{"id":"good","name":"Zero","lat":0,"lon":0}]"""
        }
        val store = PreferencesStore(context)
        assertEquals(listOf("Zero"), store.preferences.first().places.map { it.name })
    }

    @Test fun capacityAndUpdatesAreAtomicAndDefaultsPreserveSavedPlaces() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.clockDataStore.edit { it.clear() }
        val store = PreferencesStore(context)
        repeat(Places.LIMIT) { store.savePlace(SavedPlace("$it", "Place $it", Coordinates(0.0, it.toDouble()))) }
        assertTrue(runCatching { store.savePlace(SavedPlace("overflow", "Extra", Coordinates(0.0, 0.0))) }.isFailure)
        store.savePlace(SavedPlace("0", "Renamed", Coordinates(10.0, 20.0), "Asia/Tokyo"))
        store.setLocationMode(LocationMode.SAVED, "0")
        store.resetDisplayAndClocks()
        val saved = store.preferences.first()
        assertEquals(Places.LIMIT, saved.places.size)
        assertEquals("Renamed", saved.places.first().name)
        assertEquals("0", saved.activePlaceId)
        store.deletePlace("0")
        assertEquals(LocationMode.NONE, store.preferences.first().locationMode)
        assertNull(store.preferences.first().activePlaceId)
        store.clearPlaces()
        assertTrue(store.preferences.first().places.isEmpty())
    }
}
