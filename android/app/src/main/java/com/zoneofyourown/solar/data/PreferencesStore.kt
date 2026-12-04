package com.zoneofyourown.solar.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoneofyourown.solar.core.VisualTheme
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.ClockSelection
import com.zoneofyourown.solar.core.LocationMode
import com.zoneofyourown.solar.core.Coordinates
import com.zoneofyourown.solar.core.Places
import com.zoneofyourown.solar.core.SavedPlace
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

val Context.clockDataStore by preferencesDataStore(
    name = "clock_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class PreferencesStore(context: Context) {
    private val store = context.applicationContext.clockDataStore
    private object Keys {
        val local = booleanPreferencesKey("clock_local")
        val utc = booleanPreferencesKey("clock_utc")
        val home = booleanPreferencesKey("clock_home")
        val mean = booleanPreferencesKey("clock_mean")
        val homeZone = stringPreferencesKey("home_zone")
        val worldZones = stringPreferencesKey("world_zones")
        val seconds = booleanPreferencesKey("seconds")
        val appearance = stringPreferencesKey("appearance")
        val theme = stringPreferencesKey("visual_theme")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val large = booleanPreferencesKey("large_text")
        val awake = booleanPreferencesKey("keep_awake")
        val source = stringPreferencesKey("location_mode")
        val order = stringPreferencesKey("clock_order")
        val places = stringPreferencesKey("saved_places")
        val activePlace = stringPreferencesKey("active_place")
        val defaultPlace = stringPreferencesKey("default_place")
        val widgetPlace = stringPreferencesKey("widget_place")
        val lockCard = booleanPreferencesKey("lock_screen_card")
        val lockName = booleanPreferencesKey("lock_screen_place_name")
    }

    val preferences = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { values ->
        ClockPreferences(
            clocks = ClockSelection(
                local = values[Keys.local] ?: false,
                utc = values[Keys.utc] ?: false,
                home = values[Keys.home] ?: false,
                mean = values[Keys.mean] ?: false,
                homeZone = ClockSelection(homeZone = values[Keys.homeZone] ?: "America/New_York").safeHomeZone().id,
                worldZones = values[Keys.worldZones].orEmpty().split('|'),
                order = values[Keys.order].orEmpty().split('|'),
            ).normalized(),
            seconds = values[Keys.seconds] ?: true,
            appearance = runCatching { Appearance.valueOf(values[Keys.appearance].orEmpty()) }.getOrDefault(Appearance.SYSTEM),
            visualTheme = runCatching { VisualTheme.valueOf(values[Keys.theme].orEmpty()) }.getOrDefault(VisualTheme.CLASSIC),
            reducedMotion = values[Keys.reducedMotion] ?: false,
            largeText = values[Keys.large] ?: false,
            keepAwake = values[Keys.awake] ?: false,
            locationMode = runCatching { LocationMode.valueOf(values[Keys.source].orEmpty()) }.getOrDefault(LocationMode.NONE),
            places = decodePlaces(values[Keys.places]),
            activePlaceId = values[Keys.activePlace],
            defaultPlaceId = values[Keys.defaultPlace]?.takeIf { id -> decodePlaces(values[Keys.places]).any { it.id == id } },
            widgetPlaceId = values[Keys.widgetPlace],
            lockScreenCard = values[Keys.lockCard] ?: false,
            lockScreenPlaceName = values[Keys.lockName] ?: false,
        )
    }

    suspend fun saveClocks(selection: ClockSelection) = store.edit { values ->
        values[Keys.local] = selection.local
        values[Keys.utc] = selection.utc
        values[Keys.home] = selection.home
        values[Keys.mean] = selection.mean
        values[Keys.homeZone] = selection.safeHomeZone().id
        values[Keys.worldZones] = selection.normalized().worldZones.joinToString("|")
        values[Keys.order] = selection.orderedKeys().joinToString("|")
    }
    suspend fun setSeconds(value: Boolean) { store.edit { it[Keys.seconds] = value } }
    suspend fun setAppearance(value: Appearance) { store.edit { it[Keys.appearance] = value.name } }
    suspend fun setVisualTheme(value: VisualTheme) { store.edit { it[Keys.theme] = value.name } }
    suspend fun setReducedMotion(value: Boolean) { store.edit { it[Keys.reducedMotion] = value } }
    suspend fun setLargeText(value: Boolean) { store.edit { it[Keys.large] = value } }
    suspend fun setKeepAwake(value: Boolean) { store.edit { it[Keys.awake] = value } }
    suspend fun setWidgetPlace(id: String) = store.edit {
        require(decodePlaces(it[Keys.places]).any { place -> place.id == id })
        it[Keys.widgetPlace] = id
    }
    suspend fun setLockScreenCard(value: Boolean) = store.edit {
        if (value) require(decodePlaces(it[Keys.places]).any { place -> place.id == it[Keys.widgetPlace] })
        it[Keys.lockCard] = value
    }
    suspend fun setLockScreenPlaceName(value: Boolean) { store.edit { it[Keys.lockName] = value } }
    suspend fun setLocationMode(value: LocationMode, placeId: String? = null) { store.edit {
        it[Keys.source] = value.name
        if (placeId == null) it.remove(Keys.activePlace) else it[Keys.activePlace] = placeId
    } }
    suspend fun setDefaultPlace(id: String?) = store.edit {
        if (id == null) it.remove(Keys.defaultPlace) else {
            require(decodePlaces(it[Keys.places]).any { place -> place.id == id })
            it[Keys.defaultPlace] = id
        }
    }
    suspend fun savePlace(place: SavedPlace, select: Boolean = false, forWidget: Boolean = false, makeDefault: Boolean = false, clearDefault: Boolean = false) = store.edit {
        val places = decodePlaces(it[Keys.places]).toMutableList()
        val index = places.indexOfFirst { saved -> saved.id == place.id }
        if (index >= 0) places[index] = place else {
            require(places.size < Places.LIMIT) { "Saved place limit reached" }
            places.add(place)
        }
        it[Keys.places] = encodePlaces(places)
        if (forWidget) it[Keys.widgetPlace] = place.id
        if (makeDefault) it[Keys.defaultPlace] = place.id
        else if (clearDefault && it[Keys.defaultPlace] == place.id) it.remove(Keys.defaultPlace)
        if (select || makeDefault) {
            it[Keys.source] = LocationMode.SAVED.name
            it[Keys.activePlace] = place.id
        }
    }
    suspend fun deletePlace(id: String) = store.edit {
        it[Keys.places] = encodePlaces(decodePlaces(it[Keys.places]).filterNot { place -> place.id == id })
        if (it[Keys.activePlace] == id) { it.remove(Keys.activePlace); it[Keys.source] = LocationMode.NONE.name }
        if (it[Keys.defaultPlace] == id) it.remove(Keys.defaultPlace)
        if (it[Keys.widgetPlace] == id) { it.remove(Keys.widgetPlace); it[Keys.lockCard] = false; it[Keys.lockName] = false }
    }
    suspend fun clearPlaces() = store.edit {
        it.remove(Keys.places); it.remove(Keys.activePlace)
        it.remove(Keys.defaultPlace)
        it.remove(Keys.widgetPlace); it[Keys.lockCard] = false; it[Keys.lockName] = false
        if (it[Keys.source] == LocationMode.SAVED.name) it[Keys.source] = LocationMode.NONE.name
    }
    suspend fun resetDisplayAndClocks() = store.edit {
        val source = it[Keys.source]
        val places = it[Keys.places]
        val active = it[Keys.activePlace]
        val default = it[Keys.defaultPlace]
        val widget = it[Keys.widgetPlace]
        val card = it[Keys.lockCard]
        val name = it[Keys.lockName]
        it.clear()
        if (source != null) it[Keys.source] = source
        if (places != null) it[Keys.places] = places
        if (active != null) it[Keys.activePlace] = active
        if (default != null) it[Keys.defaultPlace] = default
        if (widget != null) it[Keys.widgetPlace] = widget
        if (card != null) it[Keys.lockCard] = card
        if (name != null) it[Keys.lockName] = name
    }

    private fun decodePlaces(raw: String?): List<SavedPlace> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull { index -> runCatching {
            val item = array.getJSONObject(index)
            SavedPlace(item.getString("id"), item.getString("name"),
                Coordinates(item.getDouble("lat"), item.getDouble("lon")),
                item.optString("zone").takeIf { it.isNotBlank() })
        }.getOrNull() }.distinctBy { it.id }.take(Places.LIMIT)
    }.getOrDefault(emptyList())

    private fun encodePlaces(places: List<SavedPlace>): String = JSONArray().apply {
        places.forEach { place -> put(JSONObject().apply {
            put("id", place.id); put("name", place.name)
            put("lat", place.coordinates.latitude); put("lon", place.coordinates.longitude)
            place.zoneId?.let { put("zone", it) }
        }) }
    }.toString()
}
