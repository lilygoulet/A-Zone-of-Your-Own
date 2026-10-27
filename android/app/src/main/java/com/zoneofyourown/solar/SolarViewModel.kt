package com.zoneofyourown.solar

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.ClockSelection
import com.zoneofyourown.solar.core.Coordinates
import com.zoneofyourown.solar.core.LocationMode
import com.zoneofyourown.solar.core.Places
import com.zoneofyourown.solar.core.SavedPlace
import com.zoneofyourown.solar.core.CityPlace
import com.zoneofyourown.solar.data.PreferencesStore
import com.zoneofyourown.solar.location.DeviceLocation
import com.zoneofyourown.solar.location.Position
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Screen { WELCOME, TODAY, PLACES, EXPLORE, LOCATION, CLOCKS, PREFERENCES, HELP }

class SolarViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PreferencesStore(application)
    private val device = DeviceLocation(application)
    var preferences by mutableStateOf(ClockPreferences()); private set
    var loaded by mutableStateOf(false); private set
    var screen by mutableStateOf(Screen.WELCOME); private set
    var position by mutableStateOf<Position?>(null); private set
    var now by mutableStateOf(Instant.now()); private set
    var locating by mutableStateOf(false); private set
    var locationError by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var savingClocks by mutableStateOf(false); private set
    var clockDraft by mutableStateOf(ClockSelection())
    var zoneQuery by mutableStateOf("")
    var worldQuery by mutableStateOf("")
    var exploreDate by mutableStateOf(LocalDate.now())
    var exploreZoneId by mutableStateOf("device")
    var savingPlace by mutableStateOf(false); private set
    var manualName by mutableStateOf("")
    var manualLatitude by mutableStateOf("")
    var manualLongitude by mutableStateOf("")
    var manualError by mutableStateOf<String?>(null); private set
    var manualExpanded by mutableStateOf(false)
    private var locationReturn = Screen.WELCOME
    private var clocksReturn = Screen.TODAY
    private var foreground = false
    private var deviceSelected = false
    private var ticker: Job? = null
    private var watchdog: Job? = null
    private var explored = false

    init {
        viewModelScope.launch {
            store.preferences.collect { saved ->
                preferences = saved
                if (!loaded) {
                    loaded = true
                    if (saved.locationMode == LocationMode.EXAMPLE) selectExample(persist = false)
                    else if (saved.locationMode == LocationMode.SAVED) {
                        saved.places.find { it.id == saved.activePlaceId }?.let { selectPlace(it, persist = false) }
                    }
                    else if (saved.locationMode == LocationMode.DEVICE) {
                        deviceSelected = true
                        screen = Screen.LOCATION
                        if (foreground) refreshDevice()
                    }
                }
            }
        }
    }

    fun onForeground() {
        if (foreground) return
        foreground = true
        ticker = viewModelScope.launch { while (isActive) { now = Instant.now(); delay(1_000) } }
        if (loaded && deviceSelected) refreshDevice()
    }
    fun onBackground() {
        foreground = false
        ticker?.cancel(); ticker = null
        watchdog?.cancel(); watchdog = null
        device.stop()
        locating = false
    }
    fun hasLocationPermission() = device.hasPermission()
    fun openLocation(manual: Boolean = false) {
        locationReturn = if (screen in listOf(Screen.PREFERENCES, Screen.EXPLORE, Screen.PLACES)) screen else if (position != null) Screen.TODAY else Screen.WELCOME
        manualExpanded = manual
        if (position?.mode == LocationMode.MANUAL) {
            manualName = position!!.label
            manualLatitude = position!!.coordinates.latitude.toString()
            manualLongitude = position!!.coordinates.longitude.toString()
        }
        manualError = null
        screen = Screen.LOCATION
    }
    fun selectExample(persist: Boolean = true) {
        stopRequests()
        deviceSelected = false
        position = Position(Coordinates.CHAPEL_HILL, LocationMode.EXAMPLE, "Chapel Hill · Example", zoneId = "America/New_York")
        locationError = null
        finishLocationSelection()
        if (persist) save { store.setLocationMode(LocationMode.EXAMPLE) }
    }
    fun selectManual() {
        val latitude = Places.coordinate(manualLatitude)
        val longitude = Places.coordinate(manualLongitude)
        if (latitude == null || longitude == null || !Coordinates.isValid(latitude, longitude)) {
            manualError = "Latitude must be −90 to 90; longitude must be −180 to 180."
            return
        }
        stopRequests(); deviceSelected = false
        position = Position(Coordinates(latitude, longitude), LocationMode.MANUAL, manualName.trim().ifEmpty { "Custom location" })
        manualError = null; locationError = null
        finishLocationSelection()
        save { store.setLocationMode(LocationMode.MANUAL) }
    }
    fun selectDevice() {
        manualExpanded = false
        deviceSelected = true
        refreshDevice()
    }
    fun permissionDenied() {
        locating = false
        deviceSelected = true
        locationError = "Location access wasn’t granted. Use App settings to enable it, or choose example or manual coordinates."
        screen = Screen.LOCATION
    }
    fun refreshDevice() {
        if (!foreground) return
        if (!device.hasPermission()) {
            device.stop()
            permissionDenied()
            return
        }
        locating = true; locationError = null
        watchdog?.cancel()
        watchdog = viewModelScope.launch {
            delay(18_000)
            if (locating) {
                locating = false
                locationError = "No fresh location yet. Retry, or choose another source."
            }
        }
        device.start(onFix = { fix ->
            // A slow cached response must not replace a newer fix.
            val previous = position
            if (previous?.mode == LocationMode.DEVICE && fix.observedElapsedNanos < previous.observedElapsedNanos) return@start
            position = fix
            if (previous?.mode != LocationMode.DEVICE) save { store.setLocationMode(LocationMode.DEVICE) }
            if (!fix.cached && !fix.isStale()) { locating = false; locationError = null; watchdog?.cancel() }
            // Refreshing must not pull someone out of a form they are editing.
            if (screen == Screen.LOCATION && !manualExpanded && previous?.mode != LocationMode.DEVICE) finishLocationSelection()
        }, onError = { error -> locating = false; locationError = error; watchdog?.cancel() })
    }
    fun cancelLocation() { stopRequests(); deviceSelected = position?.mode == LocationMode.DEVICE; locationError = null }
    fun toggleManual() {
        manualExpanded = !manualExpanded
        if (manualExpanded) cancelLocation()
    }
    private fun finishLocationSelection() {
        screen = if (screen == Screen.LOCATION && locationReturn == Screen.EXPLORE) Screen.EXPLORE else Screen.TODAY
    }
    fun useCity(city: CityPlace) {
        stopRequests(); deviceSelected = false
        position = Position(city.coordinates, LocationMode.MANUAL, city.name, zoneId = city.zoneId)
        locationError = null
        finishLocationSelection()
        save { store.setLocationMode(LocationMode.MANUAL) }
    }
    fun selectPlace(place: SavedPlace, persist: Boolean = true) {
        stopRequests(); deviceSelected = false
        position = Position(place.coordinates, LocationMode.SAVED, place.name, savedPlaceId = place.id, zoneId = place.zoneId)
        locationError = null
        finishLocationSelection()
        if (persist) save { store.setLocationMode(LocationMode.SAVED, place.id) }
    }
    fun savePlace(place: SavedPlace, onSaved: () -> Unit) {
        if (savingPlace) return
        savingPlace = true
        viewModelScope.launch {
            try {
                store.savePlace(place)
                if (position?.savedPlaceId == place.id) position = position?.copy(label = place.name, coordinates = place.coordinates, zoneId = place.zoneId)
                onSaved()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "Couldn’t save this place. Please try again." }
            finally { savingPlace = false }
        }
    }
    fun deletePlace(place: SavedPlace) = save {
        store.deletePlace(place.id)
        if (position?.savedPlaceId == place.id) position = null
    }
    fun clearSavedPlaces() = save {
        store.clearPlaces()
        if (position?.mode == LocationMode.SAVED) position = null
    }
    private fun stopRequests() { device.stop(); watchdog?.cancel(); locating = false }
    fun openClocks() {
        clocksReturn = if (screen == Screen.PREFERENCES) Screen.PREFERENCES else Screen.TODAY
        clockDraft = preferences.clocks
        zoneQuery = ""
        worldQuery = ""
        screen = Screen.CLOCKS
    }
    fun cancelClocks() { if (!savingClocks) screen = clocksReturn }
    fun saveClocks() {
        if (savingClocks) return
        savingClocks = true
        val selection = clockDraft.normalized()
        viewModelScope.launch {
            try {
                store.saveClocks(selection)
                screen = Screen.TODAY
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "Couldn’t save clocks. Please try again." }
            finally { savingClocks = false }
        }
    }
    fun showToday() { screen = if (position == null) Screen.WELCOME else Screen.TODAY }
    fun showExplore() {
        if (position == null) { openLocation(); return }
        if (!explored) { exploreDate = com.zoneofyourown.solar.core.SolarCalculator.calculate(now, position!!.coordinates.longitude).apparent.toLocalDate(); explored = true }
        screen = Screen.EXPLORE
    }
    fun exploreZone(): ZoneId = when (exploreZoneId) {
        "place" -> position?.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
        "home" -> preferences.clocks.safeHomeZone()
        "utc" -> java.time.ZoneOffset.UTC
        else -> ZoneId.systemDefault()
    }
    fun showPlaces() { screen = Screen.PLACES }
    fun showHelp() { screen = Screen.HELP }
    fun showPreferences() { screen = Screen.PREFERENCES }
    fun back() {
        if (savingClocks) return
        when (screen) {
            Screen.CLOCKS -> cancelClocks()
            Screen.LOCATION -> {
                if (position?.mode != LocationMode.DEVICE) { stopRequests(); deviceSelected = false }
                screen = if (position != null) locationReturn.takeUnless { it == Screen.WELCOME } ?: Screen.TODAY else Screen.WELCOME
            }
            Screen.HELP -> showPreferences()
            Screen.PREFERENCES, Screen.EXPLORE, Screen.PLACES -> showToday()
            else -> Unit
        }
    }
    fun setSeconds(value: Boolean) = save { store.setSeconds(value) }
    fun setAppearance(value: Appearance) = save { store.setAppearance(value) }
    fun setLargeText(value: Boolean) = save { store.setLargeText(value) }
    fun setKeepAwake(value: Boolean) = save { store.setKeepAwake(value) }
    fun restoreDefaults() = save { store.resetDisplayAndClocks() }
    fun clearMessage() { message = null }
    private fun save(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "Couldn’t save preferences. Please try again." }
        }
    }
    override fun onCleared() { device.stop(); super.onCleared() }
}
