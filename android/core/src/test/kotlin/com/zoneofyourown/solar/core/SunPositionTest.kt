package com.zoneofyourown.solar.core

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SunPositionTest {
    private val chapel = Coordinates.CHAPEL_HILL
    private val ny = ZoneId.of("America/New_York")

    @Test fun independentNrelReferenceIsWithinApproximationTolerance() {
        // NREL SPA report, Appendix A example: 2003-10-17 12:30:30 MST, 39.742476 N, 105.1786 W.
        // Reference apparent zenith 50.11162°, azimuth 194.34024°. Allow 0.6° for this simpler model/refraction.
        val sun = SunCalculator.position(Instant.parse("2003-10-17T19:30:30Z"), Coordinates(39.742476, -105.1786))
        assertEquals(39.88838, sun.elevation, .6)
        assertEquals(194.34024, sun.azimuth, .6)
    }
    @Test fun chapelHillSummerDayHasOrderedEventsAndLongerDaylight() {
        val summer = SunCalculator.day(LocalDate.of(2026, 6, 21), chapel, ny)
        val winter = SunCalculator.day(LocalDate.of(2026, 12, 21), chapel, ny)
        assertEquals(DaylightState.RISES_AND_SETS, summer.state)
        assertTrue(summer.sunrise!! < summer.noon && summer.noon!! < summer.sunset)
        assertTrue(summer.daylight.toMinutes() in 860..890)
        assertTrue(winter.daylight.toMinutes() in 570..600)
        assertTrue(summer.daylight > winter.daylight)
        for (day in listOf(summer, winter)) for (event in listOf(day.sunrise!!, day.sunset!!)) {
            assertEquals(SunCalculator.RISE_ELEVATION, SunCalculator.position(event, chapel).elevation, .01)
            assertEquals(day.date, event.atZone(ny).toLocalDate())
        }
    }
    @Test fun polarDaysHaveNoInventedSunriseOrSunset() {
        val tromso = Coordinates(69.6492, 18.9553)
        val zone = ZoneId.of("Europe/Oslo")
        val summer = SunCalculator.day(LocalDate.of(2026, 6, 21), tromso, zone)
        val winter = SunCalculator.day(LocalDate.of(2026, 12, 21), tromso, zone)
        assertEquals(DaylightState.ALL_DAY, summer.state)
        assertEquals(Duration.ofHours(24), summer.daylight)
        assertEquals(DaylightState.ALL_NIGHT, winter.state)
        assertEquals(Duration.ZERO, winter.daylight)
        for (day in listOf(summer, winter)) { assertNull(day.sunrise); assertNull(day.sunset) }
    }
    @Test fun civilDayAccountsForDaylightSavingAndDateLine() {
        assertEquals(1380L, SunCalculator.day(LocalDate.of(2026, 3, 8), chapel, ny).minutes)
        assertEquals(1500L, SunCalculator.day(LocalDate.of(2026, 11, 1), chapel, ny).minutes)
        val date = LocalDate.of(2026, 2, 1)
        val zone = ZoneId.of("Pacific/Kiritimati")
        val day = SunCalculator.day(date, Coordinates(1.8721, -157.4278), zone)
        assertEquals(date, day.sunrise!!.atZone(zone).toLocalDate())
        assertEquals(date, day.sunset!!.atZone(zone).toLocalDate())
        assertTrue(day.daylight.toMinutes() in 700..750)
    }
    @Test fun southernHemisphereSeasonsAreReversed() {
        val sydney = Coordinates(-33.8688, 151.2093)
        val zone = ZoneId.of("Australia/Sydney")
        val june = SunCalculator.day(LocalDate.of(2026, 6, 21), sydney, zone)
        val december = SunCalculator.day(LocalDate.of(2026, 12, 21), sydney, zone)
        assertTrue(december.daylight > june.daylight)
    }
    @Test fun polesLeapDayAndLongitudeBoundariesRemainFinite() {
        for (lat in listOf(-90.0, 0.0, 90.0)) for (lon in listOf(-180.0, 0.0, 180.0)) {
            val sun = SunCalculator.position(Instant.parse("2028-02-29T12:00:00Z"), Coordinates(lat, lon))
            assertTrue(sun.elevation.isFinite() && sun.elevation in -90.0..90.0)
            assertTrue(sun.azimuth.isFinite() && sun.azimuth >= 0 && sun.azimuth < 360)
        }
    }
    @Test fun nightSunIsBelowHorizonAndFractionsAreBounded() {
        val day = SunCalculator.day(LocalDate.of(2026, 6, 21), chapel, ny)
        assertFalse(SunCalculator.position(day.start, chapel).aboveHorizon)
        assertEquals(0f, day.fraction(day.start.minusSeconds(1)), 0f)
        assertEquals(1f, day.fraction(day.end.plusSeconds(1)), 0f)
    }

    @Test fun parisPreviewUsesTheSelectedDatesDstRules() {
        val zone = ZoneId.of("Europe/Paris")
        val coordinates = Coordinates(48.85826, 2.2945)
        val summer = SunCalculator.day(LocalDate.of(2026, 6, 21), coordinates, zone)
        val winter = SunCalculator.day(LocalDate.of(2026, 12, 21), coordinates, zone)
        assertEquals(7200, summer.sunrise!!.atZone(zone).offset.totalSeconds)
        assertEquals(3600, winter.sunrise!!.atZone(zone).offset.totalSeconds)
        assertEquals(5, summer.sunrise!!.atZone(zone).hour)
        assertEquals(8, winter.sunrise!!.atZone(zone).hour)
        assertEquals(1380L, SunCalculator.day(LocalDate.of(2026, 3, 29), coordinates, zone).minutes)
        assertEquals(1500L, SunCalculator.day(LocalDate.of(2026, 10, 25), coordinates, zone).minutes)
    }

    @Test fun tokyoDayUsesItsOwnDateEvenWhenThePhonesDayDiffers() {
        val instant = Instant.parse("2026-11-18T22:30:00Z")
        val zone = ZoneId.of("Asia/Tokyo")
        val date = instant.atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2026, 11, 19), date)
        assertEquals(LocalDate.of(2026, 11, 18), instant.atZone(ny).toLocalDate())
        val day = SunCalculator.day(date, Coordinates(35.68124, 139.76712), zone)
        assertEquals(date, day.sunrise!!.atZone(zone).toLocalDate())
        assertEquals(date, day.sunset!!.atZone(zone).toLocalDate())
        assertTrue(day.sunrise!!.atZone(zone).hour in 5..7)
        assertTrue(day.sunset!!.atZone(zone).hour in 16..18)
    }
}
