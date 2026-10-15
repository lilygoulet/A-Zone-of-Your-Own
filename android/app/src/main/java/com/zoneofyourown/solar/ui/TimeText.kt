package com.zoneofyourown.solar.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

fun clockText(time: LocalDateTime, seconds: Boolean): String = time.format(DateTimeFormatter.ofPattern(if (seconds) "HH:mm:ss" else "HH:mm", Locale.US))
fun clockText(instant: Instant, zone: ZoneId, seconds: Boolean): String = clockText(instant.atZone(zone).toLocalDateTime(), seconds)
fun dateText(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
fun dateLabel(date: LocalDate, reference: LocalDate): String = when (date) {
    reference.plusDays(1) -> "Tomorrow · ${dateText(date)}"
    reference.minusDays(1) -> "Yesterday · ${dateText(date)}"
    else -> dateText(date)
}
fun city(zone: ZoneId): String = zone.id.substringAfterLast('/').replace('_', ' ')
fun zoneAbbreviation(instant: Instant, zone: ZoneId): String = DateTimeFormatter.ofPattern("z", Locale.US).format(instant.atZone(zone))
fun offsetText(instant: Instant, zone: ZoneId): String {
    val seconds = zone.rules.getOffset(instant).totalSeconds
    return "UTC${if (seconds < 0) "−" else "+"}${String.format(Locale.US, "%02d:%02d", abs(seconds) / 3600, abs(seconds) % 3600 / 60)}"
}
fun durationText(minutes: Double, signed: Boolean = true): String {
    val seconds = (abs(minutes) * 60).roundToLong()
    val hours = seconds / 3600
    val rest = "${seconds % 3600 / 60}m ${String.format(Locale.US, "%02d", seconds % 60)}s"
    return (if (!signed) "" else if (minutes < 0) "−" else "+") + (if (hours > 0) "${hours}h " else "") + rest
}
