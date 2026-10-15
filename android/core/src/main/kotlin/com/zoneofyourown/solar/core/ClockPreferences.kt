package com.zoneofyourown.solar.core

import java.time.ZoneId

enum class Appearance { SYSTEM, LIGHT, DARK }
enum class LocationMode { NONE, EXAMPLE, MANUAL, DEVICE }

data class ClockSelection(
    val local: Boolean = false,
    val utc: Boolean = false,
    val home: Boolean = false,
    val mean: Boolean = false,
    val homeZone: String = "Asia/Shanghai",
) {
    val count: Int get() = listOf(local, utc, home, mean).count { it }
    fun safeHomeZone(): ZoneId = runCatching { ZoneId.of(homeZone) }.getOrDefault(ZoneId.of("Asia/Shanghai"))
}

data class ClockPreferences(
    val clocks: ClockSelection = ClockSelection(),
    val seconds: Boolean = true,
    val appearance: Appearance = Appearance.SYSTEM,
    val largeText: Boolean = false,
    val locationMode: LocationMode = LocationMode.NONE,
)
