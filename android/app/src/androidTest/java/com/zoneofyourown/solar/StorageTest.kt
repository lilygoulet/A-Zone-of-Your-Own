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
