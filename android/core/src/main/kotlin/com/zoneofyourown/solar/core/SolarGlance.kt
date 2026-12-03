package com.zoneofyourown.solar.core

import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** TextClock runs in the host without a service. Its custom zones have minute precision. */
object SolarGlance {
    fun clockZone(instant: Instant, longitude: Double): String {
        val solar = SolarCalculator.calculate(instant, longitude)
        val minutes = (solar.longitudeMinutes + solar.equationOfTimeMinutes).roundToInt()
        return String.format(Locale.US, "GMT%s%02d:%02d", if (minutes < 0) "-" else "+", abs(minutes) / 60, abs(minutes) % 60)
    }
}
