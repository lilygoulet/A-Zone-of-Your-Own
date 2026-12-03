package com.zoneofyourown.solar.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.*

data class SunPosition(val elevation: Double, val azimuth: Double) {
    val aboveHorizon: Boolean get() = elevation >= SunCalculator.RISE_ELEVATION
}

enum class DaylightState { RISES_AND_SETS, ALL_DAY, ALL_NIGHT, TRANSITION }
data class SunSample(val instant: Instant, val elevation: Double)
data class SunDay(
    val date: LocalDate, val zone: ZoneId, val start: Instant, val end: Instant,
    val sunrise: Instant?, val sunset: Instant?, val noon: Instant?,
    val daylight: Duration, val state: DaylightState, val samples: List<SunSample>,
) {
    val minutes: Long get() = Duration.between(start, end).toMinutes()
    fun fraction(instant: Instant): Float =
        (Duration.between(start, instant).toMillis().toDouble() / Duration.between(start, end).toMillis()).toFloat().coerceIn(0f, 1f)
}

/** NOAA fractional-year approximation. Elevation is geometric, azimuth clockwise from north.
 * Sunrise uses -0.833 degrees for the solar disk and standard refraction; terrain is not modeled.
 * https://gml.noaa.gov/grad/solcalc/solareqns.PDF
 */
object SunCalculator {
    const val RISE_ELEVATION = -0.833

    fun position(instant: Instant, coordinates: Coordinates): SunPosition {
        val utc = instant.atOffset(ZoneOffset.UTC)
        val hour = utc.toLocalTime().toNanoOfDay() / 3_600_000_000_000.0
        val gamma = 2 * PI / utc.toLocalDate().lengthOfYear() * (utc.dayOfYear - 1 + (hour - 12) / 24)
        val declination = .006918 - .399912 * cos(gamma) + .070257 * sin(gamma) -
            .006758 * cos(2 * gamma) + .000907 * sin(2 * gamma) -
            .002697 * cos(3 * gamma) + .00148 * sin(3 * gamma)
        val solarMinutes = hour * 60 + coordinates.longitude * 4 + SolarCalculator.equationOfTime(instant)
        val angle = Math.toRadians(solarMinutes / 4 - 180)
        val latitude = Math.toRadians(coordinates.latitude)
        val elevation = asin((sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(angle)).coerceIn(-1.0, 1.0))
        val azimuth = (Math.toDegrees(atan2(sin(angle), cos(angle) * sin(latitude) - tan(declination) * cos(latitude))) + 180 + 360) % 360
        return SunPosition(Math.toDegrees(elevation), azimuth)
    }

    /** Events and daylight within the selected civil date, including 23/25-hour DST days. */
    fun day(date: LocalDate, coordinates: Coordinates, zone: ZoneId): SunDay {
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        require(end > start) { "This calendar date does not exist in the selected time zone." }
        val samples = mutableListOf<SunSample>()
        var at = start
        while (at < end) {
            samples += SunSample(at, position(at, coordinates).elevation)
            at = minOf(at.plusSeconds(300), end)
        }
        samples += SunSample(end, position(end, coordinates).elevation)
        var sunrise: Instant? = null
        var sunset: Instant? = null
        var lightStart: Instant? = start.takeIf { samples.first().elevation >= RISE_ELEVATION }
        var lightMillis = 0L
        for ((a, b) in samples.zipWithNext()) {
            val rising = a.elevation < RISE_ELEVATION && b.elevation >= RISE_ELEVATION
            val setting = a.elevation >= RISE_ELEVATION && b.elevation < RISE_ELEVATION
            if (!rising && !setting) continue
            var lo = a.instant.toEpochMilli()
            var hi = b.instant.toEpochMilli()
            while (hi - lo > 250) {
                val mid = lo + (hi - lo) / 2
                val above = position(Instant.ofEpochMilli(mid), coordinates).aboveHorizon
                if (above == rising) hi = mid else lo = mid
            }
            val event = Instant.ofEpochMilli(lo + (hi - lo) / 2)
            if (rising) { sunrise = sunrise ?: event; lightStart = event }
            else {
                sunset = sunset ?: event
                lightStart?.let { lightMillis += Duration.between(it, event).toMillis() }
                lightStart = null
            }
        }
        lightStart?.let { lightMillis += Duration.between(it, end).toMillis() }
        val state = when {
            sunrise != null && sunset != null -> DaylightState.RISES_AND_SETS
            sunrise != null || sunset != null -> DaylightState.TRANSITION
            samples.first().elevation >= RISE_ELEVATION -> DaylightState.ALL_DAY
            else -> DaylightState.ALL_NIGHT
        }
        val noon = SolarCalculator.nextSolarNoon(start.minusMillis(1), coordinates.longitude).takeIf { it < end }
        return SunDay(date, zone, start, end, sunrise, sunset, noon,
            Duration.ofMillis(lightMillis.coerceIn(0, Duration.between(start, end).toMillis())), state, samples)
    }
}
