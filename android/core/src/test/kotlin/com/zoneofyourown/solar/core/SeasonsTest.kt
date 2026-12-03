package com.zoneofyourown.solar.core

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class SeasonsTest {
    private val eastern = ZoneId.of("America/New_York")

    @Test fun selectedSolarDateStaysCorrectAtDateLineAndLeapDay() {
        for (longitude in listOf(-180.0, -79.0558, 0.0, 180.0)) {
            for (date in listOf(LocalDate.of(2028, 2, 29), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31))) {
                val day = Seasons.onDate(date, longitude, eastern)
                val solar = SolarCalculator.calculate(day.noon, longitude)
                assertEquals(date, solar.apparent.toLocalDate())
                assertTrue(kotlin.math.abs(Duration.between(LocalTime.NOON, solar.apparent.toLocalTime()).toMillis()) < 2)
            }
        }
    }

    @Test fun annualCorrectionHasExpectedRangeAndLeapYearLength() {
        val year = Seasons.year(2028, -79.0558, eastern)
        assertEquals(366, year.size)
        assertEquals(LocalDate.of(2028, 12, 31), year.last().date)
        assertEquals(-14.2, year.minOf { it.equationOfTimeMinutes }, .5)
        assertEquals(16.4, year.maxOf { it.equationOfTimeMinutes }, .5)
    }

    @Test fun changingDisplayZoneDoesNotChangeTheSunCalculation() {
        val date = LocalDate.of(2026, 10, 5)
        val a = Seasons.onDate(date, -79.0558, eastern)
        val b = Seasons.onDate(date, -79.0558, ZoneOffset.UTC)
        assertEquals(a.noon, b.noon)
        assertEquals(a.equationOfTimeMinutes, b.equationOfTimeMinutes, 0.0)
        assertEquals(-240.0, a.civilOffsetMinutes, 0.0)
        assertEquals(240.0, a.solarMinusCivilMinutes - b.solarMinusCivilMinutes, 0.0)
    }

    @Test fun daylightSavingChangesCivilNoonButNotSeasonalCorrectionByAnHour() {
        val before = Seasons.onDate(LocalDate.of(2026, 3, 7), -79.0558, eastern)
        val after = Seasons.onDate(LocalDate.of(2026, 3, 8), -79.0558, eastern)
        assertEquals(60.0, after.civilOffsetMinutes - before.civilOffsetMinutes, 0.0)
        assertTrue(kotlin.math.abs(after.equationOfTimeMinutes - before.equationOfTimeMinutes) < 1)
    }

    @Test fun storedWorldClocksAreValidatedAndStayWithinFourSlots() {
        val selection = ClockSelection(local = true, utc = true,
            worldZones = listOf("Invalid/Place", "Asia/Tokyo", "Asia/Tokyo", "Europe/London", "Asia/Shanghai")).normalized()
        assertEquals(listOf("Asia/Tokyo", "Europe/London"), selection.worldZones)
        assertEquals(4, selection.count)
        assertEquals(0, selection.copy(home = true, mean = true).normalized().worldZones.size)
    }
}
