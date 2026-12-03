package com.zoneofyourown.solar.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.sin

/** Approximate apparent solar-longitude crossings, converted to the selected place's date.
 * NOAA solar-calculator longitude equations: https://gml.noaa.gov/grad/solcalc/main.js
 * UTC is used in place of dynamical time; intended for seasonal date previews, not ephemerides.
 */
object Solstices {
    fun instant(year: Int, june: Boolean): Instant {
        require(year in 1900..2100)
        var lo = LocalDate.of(year, if (june) 6 else 12, 1).atStartOfDay().toInstant(ZoneOffset.UTC).epochSecond
        var hi = lo + 31 * 86_400L
        val target = if (june) 90.0 else 270.0
        while (hi - lo > 1) {
            val mid = lo + (hi - lo) / 2
            val error = (longitude(mid) - target + 540.0) % 360.0 - 180.0
            if (error < 0) lo = mid else hi = mid
        }
        return Instant.ofEpochSecond(hi)
    }

    fun date(year: Int, summer: Boolean, latitude: Double, zone: ZoneId): LocalDate =
        instant(year, june = summer == (latitude >= 0)).atZone(zone).toLocalDate()

    private fun longitude(seconds: Long): Double {
        val t = (seconds / 86_400.0 + 2_440_587.5 - 2_451_545.0) / 36_525.0
        val meanLongitude = 280.46646 + t * (36_000.76983 + t * .0003032)
        val anomaly = Math.toRadians(357.52911 + t * (35_999.05029 - .0001537 * t))
        val center = sin(anomaly) * (1.914602 - t * (.004817 + .000014 * t)) +
            sin(2 * anomaly) * (.019993 - .000101 * t) + sin(3 * anomaly) * .000289
        val apparent = meanLongitude + center - .00569 - .00478 * sin(Math.toRadians(125.04 - 1934.136 * t))
        return (apparent % 360.0 + 360.0) % 360.0
    }
}
