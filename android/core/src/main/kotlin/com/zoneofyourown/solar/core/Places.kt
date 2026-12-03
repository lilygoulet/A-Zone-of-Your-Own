package com.zoneofyourown.solar.core

import java.time.ZoneId
import java.util.Locale

data class SavedPlace(val id: String, val name: String, val coordinates: Coordinates, val zoneId: String? = null) {
    init {
        require(id.isNotBlank() && name.isNotBlank() && name.length <= 60)
        require(zoneId == null || zoneId in ZoneId.getAvailableZoneIds())
    }
}

data class CityPlace(val name: String, val region: String, val latitude: Double, val longitude: Double,
                     val zoneId: String, val aliases: String = "") {
    val coordinates get() = Coordinates(latitude, longitude)
}

/** Small offline directory of approximate city centers, not an address geocoder. */
object Places {
    const val LIMIT = 20
    val cities = listOf(
        CityPlace("Chapel Hill", "North Carolina, US", 35.9132, -79.0558, "America/New_York", "unc carolina"),
        CityPlace("New York", "US", 40.7128, -74.0060, "America/New_York", "nyc"),
        CityPlace("Los Angeles", "US", 34.0522, -118.2437, "America/Los_Angeles", "california la"),
        CityPlace("Chicago", "US", 41.8781, -87.6298, "America/Chicago"),
        CityPlace("Honolulu", "Hawaii, US", 21.3099, -157.8581, "Pacific/Honolulu"),
        CityPlace("London", "UK", 51.5074, -0.1278, "Europe/London"),
        CityPlace("Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
        CityPlace("Timbuktu", "Mali", 16.7666, -3.0026, "Africa/Bamako"),
        CityPlace("Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        CityPlace("Cape Town", "South Africa", -33.9249, 18.4241, "Africa/Johannesburg"),
        CityPlace("Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata", "new delhi india"),
        CityPlace("Kathmandu", "Nepal", 27.7172, 85.3240, "Asia/Kathmandu"),
        CityPlace("Beijing", "China", 39.9042, 116.4074, "Asia/Shanghai", "北京"),
        CityPlace("Shanghai", "China", 31.2304, 121.4737, "Asia/Shanghai", "上海"),
        CityPlace("Tokyo", "Japan", 35.6762, 139.6503, "Asia/Tokyo"),
        CityPlace("Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        CityPlace("Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
        CityPlace("Auckland", "New Zealand", -36.8509, 174.7645, "Pacific/Auckland"),
    )
    fun search(query: String): List<CityPlace> {
        val words = query.trim().lowercase(Locale.ROOT).split(Regex("\\s+")).filter { it.isNotBlank() }
        return cities.filter { city ->
            val text = "${city.name} ${city.region} ${city.aliases}".lowercase(Locale.ROOT)
            words.all { it in text }
        }
    }
    fun coordinate(value: String): Double? = value.trim().replace('−', '-').replace('＋', '+')
        .toDoubleOrNull()?.takeIf { it.isFinite() }
}
