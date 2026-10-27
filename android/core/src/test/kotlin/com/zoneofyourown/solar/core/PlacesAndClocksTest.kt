package com.zoneofyourown.solar.core

import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PlacesAndClocksTest {
    @Test fun clockOrderSurvivesRemovalAndNewClocksAppend() {
        val original = ClockSelection(local = true, utc = true, home = true).move("home", -1).move("home", -1)
        assertEquals(listOf("home", "local", "utc"), original.orderedKeys())
        val changed = original.copy(local = false, mean = true).normalized()
        assertEquals(listOf("home", "utc", "mean"), changed.order)
        assertEquals(changed, changed.move("home", -1))
        assertEquals(changed, changed.move("mean", 1))
    }

    @Test fun invalidAndDuplicateOrderEntriesNeverHideEnabledClocks() {
        val selection = ClockSelection(utc = true, mean = true, worldZones = listOf("Asia/Tokyo"), order = listOf("missing", "utc", "utc"))
        assertEquals(listOf("utc", "world:Asia/Tokyo", "mean"), selection.normalized().order)
    }

    @Test fun citiesHaveValidCoordinatesAndNamedZones() {
        Places.cities.forEach {
            assertTrue(Coordinates.isValid(it.latitude, it.longitude))
            assertNotNull(ZoneId.of(it.zoneId))
        }
        assertEquals("Chapel Hill", Places.search("north carolina").single().name)
        assertEquals("Beijing", Places.search("北京").single().name)
        assertTrue(Places.search("unlisted imaginary place").isEmpty())
    }

    @Test fun coordinateInputSupportsPastedMinusAndRejectsNonFiniteNumbers() {
        assertEquals(-79.0558, Places.coordinate(" −79.0558 ")!!, 0.0)
        assertEquals(0.0, Places.coordinate("0")!!, 0.0)
        assertNull(Places.coordinate("NaN"))
        assertNull(Places.coordinate("Infinity"))
        assertNull(Places.coordinate("35,91"))
    }

    @Test(expected = IllegalArgumentException::class) fun savedPlaceRejectsInvalidZone() {
        SavedPlace("one", "Home", Coordinates.CHAPEL_HILL, "Missing/Zone")
    }

    @Test(expected = IllegalArgumentException::class) fun savedPlaceRequiresName() {
        SavedPlace("one", "", Coordinates.CHAPEL_HILL)
    }
}
