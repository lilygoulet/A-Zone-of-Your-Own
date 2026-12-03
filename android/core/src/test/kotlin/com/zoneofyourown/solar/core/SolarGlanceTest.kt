package com.zoneofyourown.solar.core

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.util.TimeZone
import kotlin.math.abs

class SolarGlanceTest {
    @Test fun widgetOffsetRoundsWithinThirtySecondsAcrossSeasonsAndLongitudes() {
        for (month in 1..12) for (longitude in listOf(-180.0, -79.0558, 0.0, 2.2945, 85.324, 139.76712, 180.0)) {
            val instant = Instant.parse("2026-${month.toString().padStart(2, '0')}-15T12:00:00Z")
            val solar = SolarCalculator.calculate(instant, longitude)
            val id = SolarGlance.clockZone(instant, longitude)
            val offset = TimeZone.getTimeZone(id).getOffset(instant.toEpochMilli()) / 1000.0
            assertTrue("$id must retain its offset", abs(offset - (solar.longitudeMinutes + solar.equationOfTimeMinutes) * 60) <= 30.001)
        }
    }

    @Test fun solarWidgetDoesNotGainADaylightSavingHour() {
        val before = Instant.parse("2026-03-08T06:59:00Z")
        val after = Instant.parse("2026-03-08T07:01:00Z")
        assertEquals(SolarGlance.clockZone(before, -79.0558), SolarGlance.clockZone(after, -79.0558))
    }
}
