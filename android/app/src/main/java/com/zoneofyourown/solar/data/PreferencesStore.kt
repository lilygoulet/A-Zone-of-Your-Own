package com.zoneofyourown.solar.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.ClockSelection
import com.zoneofyourown.solar.core.LocationMode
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
        val large = booleanPreferencesKey("large_text")
        val awake = booleanPreferencesKey("keep_awake")
        val source = stringPreferencesKey("location_mode")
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
                homeZone = ClockSelection(homeZone = values[Keys.homeZone] ?: "Asia/Shanghai").safeHomeZone().id,
                worldZones = values[Keys.worldZones].orEmpty().split('|'),
            ).normalized(),
            seconds = values[Keys.seconds] ?: true,
            appearance = runCatching { Appearance.valueOf(values[Keys.appearance].orEmpty()) }.getOrDefault(Appearance.SYSTEM),
            largeText = values[Keys.large] ?: false,
            keepAwake = values[Keys.awake] ?: false,
            locationMode = runCatching { LocationMode.valueOf(values[Keys.source].orEmpty()) }.getOrDefault(LocationMode.NONE),
        )
    }

    suspend fun saveClocks(selection: ClockSelection) = store.edit { values ->
        values[Keys.local] = selection.local
        values[Keys.utc] = selection.utc
        values[Keys.home] = selection.home
        values[Keys.mean] = selection.mean
        values[Keys.homeZone] = selection.safeHomeZone().id
        values[Keys.worldZones] = selection.normalized().worldZones.joinToString("|")
    }
    suspend fun setSeconds(value: Boolean) { store.edit { it[Keys.seconds] = value } }
    suspend fun setAppearance(value: Appearance) { store.edit { it[Keys.appearance] = value.name } }
    suspend fun setLargeText(value: Boolean) { store.edit { it[Keys.large] = value } }
    suspend fun setKeepAwake(value: Boolean) { store.edit { it[Keys.awake] = value } }
    suspend fun setLocationMode(value: LocationMode) { store.edit { it[Keys.source] = value.name } }
    suspend fun resetDisplayAndClocks() = store.edit {
        val source = it[Keys.source]
        it.clear()
        if (source != null) it[Keys.source] = source
    }
}
