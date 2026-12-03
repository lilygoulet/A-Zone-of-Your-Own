package com.zoneofyourown.solar.core

import org.junit.Assert.*
import org.junit.Test
import java.time.*
import kotlin.math.abs

class SolsticesTest {
    @Test fun estimated2026InstantsAgreeWithUsnoToWithinFifteenMinutes() {
        // USNO Universal Time table: https://aa.usno.navy.mil/calculated/seasons?year=2026&tz=0&dst=false
        assertTrue(abs(Duration.between(Instant.parse("2026-06-21T08:24:00Z"), Solstices.instant(2026, true)).toMinutes()) <= 15)
        assertTrue(abs(Duration.between(Instant.parse("2026-12-21T20:50:00Z"), Solstices.instant(2026, false)).toMinutes()) <= 15)
    }
    @Test fun southernSummerAndLocalCalendarDatesAreHandled() {
        assertEquals(LocalDate.of(2026, 6, 21), Solstices.date(2026, true, 35.9, ZoneId.of("America/New_York")))
        assertEquals(LocalDate.of(2026, 12, 22), Solstices.date(2026, true, -33.9, ZoneId.of("Australia/Sydney")))
        assertEquals(LocalDate.of(2026, 6, 21), Solstices.date(2026, false, -33.9, ZoneId.of("Australia/Sydney")))
    }
    @Test fun summerHasMoreDaylightInBothHemispheresAndPolarNightStaysExplicit() {
        for ((coordinates, zone) in listOf(Coordinates.CHAPEL_HILL to ZoneId.of("America/New_York"), Coordinates(-33.9, 151.2) to ZoneId.of("Australia/Sydney"))) {
            val summer = SunCalculator.day(Solstices.date(2026, true, coordinates.latitude, zone), coordinates, zone)
            val winter = SunCalculator.day(Solstices.date(2026, false, coordinates.latitude, zone), coordinates, zone)
            assertTrue(summer.daylight > winter.daylight)
            assertTrue(summer.samples.maxOf { it.elevation } > winter.samples.maxOf { it.elevation })
        }
        val polar = SunCalculator.day(LocalDate.of(2026,12,21), Coordinates(90.0, 0.0), ZoneOffset.UTC)
        assertEquals(DaylightState.ALL_NIGHT, polar.state)
        assertEquals(Duration.ZERO, polar.daylight)
        assertTrue(polar.samples.maxOf { it.elevation } < 0)
    }
}
