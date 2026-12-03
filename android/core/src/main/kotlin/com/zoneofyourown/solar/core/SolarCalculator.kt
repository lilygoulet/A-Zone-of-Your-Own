package com.zoneofyourown.solar.core

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

data class Coordinates(val latitude: Double, val longitude: Double) {
    init { require(isValid(latitude, longitude)) { "Invalid coordinates" } }
    companion object {
        val CHAPEL_HILL = Coordinates(35.91320, -79.05580)
        fun isValid(latitude: Double, longitude: Double): Boolean =
            latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0
    }
}

data class SolarReading(
    val apparent: LocalDateTime,
    val mean: LocalDateTime,
    val longitudeMinutes: Double,
    val equationOfTimeMinutes: Double,
)

/** NOAA's approximate equations; east longitude is positive. All inputs use UTC. */
object SolarCalculator {
    fun equationOfTime(instant: Instant): Double {
        val utc = instant.atOffset(ZoneOffset.UTC)
        val hour = utc.toLocalTime().toNanoOfDay() / 3_600_000_000_000.0
        val gamma = 2 * PI / utc.toLocalDate().lengthOfYear() * (utc.dayOfYear - 1 + (hour - 12) / 24)
        return 229.18 * (0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
            0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma))
    }

    fun calculate(instant: Instant, longitude: Double): SolarReading {
        require(longitude.isFinite() && longitude in -180.0..180.0)
        val longitudeMinutes = longitude * 4
        val correction = equationOfTime(instant)
        fun shifted(minutes: Double) = LocalDateTime.ofInstant(
            instant.plusNanos((minutes * 60_000_000_000).roundToLong()), ZoneOffset.UTC,
        )
        return SolarReading(shifted(longitudeMinutes + correction), shifted(longitudeMinutes), longitudeMinutes, correction)
    }

    fun nextSolarNoon(instant: Instant, longitude: Double): Instant {
        val solarDate = calculate(instant, longitude).apparent.toLocalDate()
        fun solve(target: Instant): Instant {
            var candidate = target.minusNanos((longitude * 240_000_000_000).roundToLong())
            repeat(5) {
                candidate = target.minusNanos(((longitude * 4 + equationOfTime(candidate)) * 60_000_000_000).roundToLong())
            }
            return candidate
        }
        val target = solarDate.atTime(12, 0).toInstant(ZoneOffset.UTC)
        val today = solve(target)
        return if (today > instant) today else solve(target.plusSeconds(86_400))
    }
}
