package com.zoneofyourown.solar.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class SeasonalComparison(
    val date: LocalDate,
    val noon: Instant,
    val equationOfTimeMinutes: Double,
    val longitudeMinutes: Double,
    val civilOffsetMinutes: Double,
) {
    val solarMinusCivilMinutes: Double get() = longitudeMinutes + equationOfTimeMinutes - civilOffsetMinutes
}

/** Each selected date denotes a solar date, evaluated at that location's solar noon. */
object Seasons {
    fun onDate(date: LocalDate, longitude: Double, displayZone: ZoneId): SeasonalComparison {
        require(longitude.isFinite() && longitude in -180.0..180.0)
        val meanMidnight = date.atStartOfDay().toInstant(ZoneOffset.UTC).minusSeconds((longitude * 240).toLong())
        val noon = SolarCalculator.nextSolarNoon(meanMidnight, longitude)
        return SeasonalComparison(date, noon, SolarCalculator.equationOfTime(noon), longitude * 4,
            displayZone.rules.getOffset(noon).totalSeconds / 60.0)
    }

    fun year(year: Int, longitude: Double, zone: ZoneId): List<SeasonalComparison> {
        val first = LocalDate.of(year, 1, 1)
        return (0 until first.lengthOfYear()).map { onDate(first.plusDays(it.toLong()), longitude, zone) }
    }
}
