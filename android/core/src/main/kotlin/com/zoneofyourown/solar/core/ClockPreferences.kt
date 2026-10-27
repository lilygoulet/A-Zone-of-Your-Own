package com.zoneofyourown.solar.core

import java.time.ZoneId

enum class Appearance { SYSTEM, LIGHT, DARK }
enum class LocationMode { NONE, EXAMPLE, MANUAL, DEVICE, SAVED }

data class ClockSelection(
    val local: Boolean = false,
    val utc: Boolean = false,
    val home: Boolean = false,
    val mean: Boolean = false,
    val homeZone: String = "Asia/Shanghai",
    val worldZones: List<String> = emptyList(),
    val order: List<String> = emptyList(),
) {
    val count: Int get() = listOf(local, utc, home, mean).count { it } + worldZones.size
    fun safeHomeZone(): ZoneId = runCatching { ZoneId.of(homeZone) }.getOrDefault(ZoneId.of("Asia/Shanghai"))
    fun normalized(): ClockSelection {
        val fixed = listOf(local, utc, home, mean).count { it }
        val result = copy(homeZone = safeHomeZone().id, worldZones = worldZones
            .filter { it in ZoneId.getAvailableZoneIds() }.distinct().take(4 - fixed))
        return result.copy(order = result.orderedKeys())
    }
    fun orderedKeys(): List<String> {
        val enabled = buildList {
            if (local) add("local")
            if (utc) add("utc")
            if (home) add("home")
            worldZones.forEach { add("world:$it") }
            if (mean) add("mean")
        }
        return (order.filter { it in enabled } + enabled).distinct()
    }
    fun move(key: String, direction: Int): ClockSelection {
        val keys = orderedKeys().toMutableList()
        val index = keys.indexOf(key)
        val next = index + direction
        if (index < 0 || next !in keys.indices) return this
        keys.add(next, keys.removeAt(index))
        return copy(order = keys)
    }
}

data class ClockPreferences(
    val clocks: ClockSelection = ClockSelection(),
    val seconds: Boolean = true,
    val appearance: Appearance = Appearance.SYSTEM,
    val largeText: Boolean = false,
    val keepAwake: Boolean = false,
    val locationMode: LocationMode = LocationMode.NONE,
    val places: List<SavedPlace> = emptyList(),
    val activePlaceId: String? = null,
)
