package com.zoneofyourown.solar.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class SolarCalculatorTest {
    @Test fun chapelHillOctoberCorrection() {
        val reading = SolarCalculator.calculate(Instant.parse("2026-10-12T16:00:00Z"), -79.0558)
        assertEquals(-316.2232, reading.longitudeMinutes, 0.00001)
        assertEquals(13.71, reading.equationOfTimeMinutes, 0.2)
    }

    @Test fun eastAndWestUseOppositeLongitudeOffsets() {
        val instant = Instant.parse("2026-06-21T12:00:00Z")
        assertEquals(60.0, SolarCalculator.calculate(instant, 15.0).longitudeMinutes, 0.0)
        assertEquals(-60.0, SolarCalculator.calculate(instant, -15.0).longitudeMinutes, 0.0)
    }

    @Test fun apparentAndMeanDifferOnlyByEquationOfTime() {
        val reading = SolarCalculator.calculate(Instant.parse("2026-10-12T16:00:00Z"), -79.0558)
        val difference = Duration.between(reading.mean, reading.apparent).toMillis() / 60_000.0
        assertEquals(reading.equationOfTimeMinutes, difference, 0.0001)
    }

    @Test fun westLongitudeRollsToPreviousDate() {
        val reading = SolarCalculator.calculate(Instant.parse("2026-10-12T01:00:00Z"), -79.0558)
        assertEquals(LocalDate.of(2026, 10, 11), reading.mean.toLocalDate())
        assertEquals(LocalTime.of(19, 43, 46), reading.mean.toLocalTime().withNano(0))
    }

    @Test fun dstJumpDoesNotJumpSolarTime() {
        val before = Instant.parse("2026-03-08T06:59:00Z")
        val after = Instant.parse("2026-03-08T07:01:00Z")
        val zone = ZoneId.of("America/New_York")
        assertEquals(-5 * 3600, zone.rules.getOffset(before).totalSeconds)
        assertEquals(-4 * 3600, zone.rules.getOffset(after).totalSeconds)
        val a = SolarCalculator.calculate(before, -79.0).apparent
        val b = SolarCalculator.calculate(after, -79.0).apparent
        assertEquals(120.0, Duration.between(a, b).toMillis() / 1000.0, 0.1)
    }

    @Test fun halfAndQuarterHourZonesWork() {
        val instant = Instant.parse("2026-10-12T16:00:00Z")
        assertEquals(330 * 60, ZoneId.of("Asia/Kolkata").rules.getOffset(instant).totalSeconds)
        assertEquals(345 * 60, ZoneId.of("Asia/Kathmandu").rules.getOffset(instant).totalSeconds)
    }

    @Test fun homeClockHasOwnCalendarDate() {
        val instant = Instant.parse("2026-10-15T01:00:00Z")
        assertEquals(LocalDate.of(2026, 10, 14), instant.atZone(ZoneId.of("America/New_York")).toLocalDate())
        assertEquals(LocalDate.of(2026, 10, 15), instant.atZone(ZoneId.of("Asia/Shanghai")).toLocalDate())
    }

    @Test fun leapDayAndSeasonalExtremesAreFinite() {
        for (date in listOf("2028-02-29T12:00:00Z", "2026-03-20T12:00:00Z", "2026-06-21T12:00:00Z", "2026-09-22T12:00:00Z", "2026-12-21T12:00:00Z")) {
            val correction = SolarCalculator.equationOfTime(Instant.parse(date))
            assertTrue(correction.isFinite() && abs(correction) < 20)
        }
    }

    @Test fun manualCoordinateBoundaries() {
        assertTrue(Coordinates.isValid(-90.0, 180.0))
        assertTrue(Coordinates.isValid(90.0, -180.0))
        assertTrue(Coordinates.isValid(0.0, 0.0))
        assertFalse(Coordinates.isValid(Double.NaN, 0.0))
        assertFalse(Coordinates.isValid(91.0, 0.0))
        assertFalse(Coordinates.isValid(0.0, -181.0))
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsInvalidLongitude() {
        SolarCalculator.calculate(Instant.EPOCH, Double.NaN)
    }

    @Test fun nextNoonIsFutureAndSolarClockReadsTwelve() {
        for (longitude in listOf(-180.0, -79.0558, 0.0, 120.0, 180.0)) {
            for (date in listOf("2026-10-12T01:00:00Z", "2026-12-31T23:59:00Z", "2028-02-29T12:00:00Z")) {
                val now = Instant.parse(date)
                val noon = SolarCalculator.nextSolarNoon(now, longitude)
                assertTrue(noon > now && Duration.between(now, noon).toHours() <= 24)
                val solar = SolarCalculator.calculate(noon, longitude).apparent.toLocalTime()
                assertTrue(abs(Duration.between(LocalTime.NOON, solar).toMillis()) < 2)
            }
        }
    }

    @Test fun invalidSavedZoneFallsBackWithoutChangingClocks() {
        val selection = ClockSelection(local = true, homeZone = "Invalid/Zone")
        assertEquals(ZoneId.of("America/New_York"), selection.safeHomeZone())
        assertTrue(selection.local)
        assertEquals(1, selection.count)
    }
}
