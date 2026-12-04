package com.zoneofyourown.solar

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zoneofyourown.solar.core.VisualTheme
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
import com.zoneofyourown.solar.location.PlaceMatch
import com.zoneofyourown.solar.location.PlaceSearchClient
import com.zoneofyourown.solar.location.PlaceSearchException
import com.zoneofyourown.solar.location.PhotonPlaceSearchClient
import com.zoneofyourown.solar.location.PlaceTimeZoneClient
import com.zoneofyourown.solar.location.TimeApiPlaceTimeZoneClient
import com.zoneofyourown.solar.glance.GlanceController
import java.util.UUID
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Screen { WELCOME, TODAY, PLACES, EXPLORE, LOCATION, CLOCKS, PREFERENCES, HELP, DAY_PREVIEW, WIDGETS }

class SolarViewModel @JvmOverloads constructor(
    application: Application,
    private val placeSearchClient: PlaceSearchClient = PhotonPlaceSearchClient(),
    private val placeTimeZoneClient: PlaceTimeZoneClient = TimeApiPlaceTimeZoneClient(),
) : AndroidViewModel(application) {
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
    var exploreZoneId by mutableStateOf("place")
    var savingPlace by mutableStateOf(false); private set
    var placeQuery by mutableStateOf(""); private set
    var placeResults by mutableStateOf<List<PlaceMatch>>(emptyList()); private set
    var searchingPlaces by mutableStateOf(false); private set
    var placeSearchError by mutableStateOf<String?>(null); private set
    var searchedPlaces by mutableStateOf(false); private set
    private var placeSearchJob: Job? = null
    private var placeSearchRevision = 0
    var pendingSearchPlace by mutableStateOf<PlaceMatch?>(null); private set
    var searchPlaceToSave by mutableStateOf<PlaceMatch?>(null); private set
    var resolvingPlaceZone by mutableStateOf(false); private set
    var placeZoneError by mutableStateOf<String?>(null); private set
    private var placeZoneJob: Job? = null
    private var placeZoneRevision = 0
    private var saveSearchSelection = false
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
    private var pendingWidgetOpen = false

    init {
        viewModelScope.launch {
            store.preferences.collect { saved ->
                preferences = saved
                if (!loaded) {
                    loaded = true
                    val default = saved.places.find { it.id == saved.defaultPlaceId }
                    if (default != null) selectPlace(default, persist = false)
                    else if (saved.locationMode == LocationMode.EXAMPLE) selectExample(persist = false)
                    else if (saved.locationMode == LocationMode.SAVED) {
                        saved.places.find { it.id == saved.activePlaceId }?.let { selectPlace(it, persist = false) }
                    }
                    else if (saved.locationMode == LocationMode.DEVICE) {
                        deviceSelected = true
                        screen = Screen.LOCATION
                        if (foreground) refreshDevice()
                    }
                    if (pendingWidgetOpen) { pendingWidgetOpen = false; openWidgetPlace() }
                }
                refreshGlance()
            }
        }
    }

    fun onForeground() {
        if (foreground) return
        foreground = true
        ticker = viewModelScope.launch { while (isActive) { now = Instant.now(); delay(1_000) } }
        if (loaded && deviceSelected) refreshDevice()
        refreshGlance()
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
    fun changePlaceQuery(value: String) {
        cancelPlaceSelection()
        placeSearchRevision++
        placeSearchJob?.cancel()
        placeQuery = value.take(200)
        placeResults = emptyList()
        placeSearchError = null
        searchingPlaces = false
        searchedPlaces = false
    }
    fun searchPlaces() {
        val query = placeQuery.trim()
        if (query.length < 2 || searchingPlaces) return
        val revision = ++placeSearchRevision
        searchingPlaces = true
        placeSearchError = null
        placeResults = emptyList()
        searchedPlaces = false
        placeSearchJob = viewModelScope.launch {
            try {
                val results = placeSearchClient.search(query)
                if (revision == placeSearchRevision) {
                    placeResults = results
                    searchedPlaces = true
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (revision == placeSearchRevision) {
                    placeSearchError = if (error is PlaceSearchException) error.message
                        else "Couldn’t reach place search. Check your connection and try again."
                }
            } finally {
                if (revision == placeSearchRevision) searchingPlaces = false
            }
        }
    }
    fun useSearchResult(place: PlaceMatch) = prepareSearchPlace(place, savePlace = false)

    fun prepareSearchPlace(place: PlaceMatch, savePlace: Boolean) {
        cancelPlaceSelection()
        pendingSearchPlace = place
        saveSearchSelection = savePlace
        resolveSearchPlaceZone()
    }

    fun retryPlaceZone() {
        if (!resolvingPlaceZone && pendingSearchPlace != null) resolveSearchPlaceZone()
    }

    fun cancelPlaceSelection() {
        placeZoneRevision++
        placeZoneJob?.cancel()
        placeZoneJob = null
        pendingSearchPlace = null
        resolvingPlaceZone = false
        placeZoneError = null
    }

    fun closeSearchPlaceEditor() { searchPlaceToSave = null }

    private fun resolveSearchPlaceZone() {
        val place = pendingSearchPlace ?: return
        val revision = ++placeZoneRevision
        resolvingPlaceZone = true
        placeZoneError = null
        placeZoneJob = viewModelScope.launch {
            try {
                val saved = preferences.places.find { it.id == place.id && it.coordinates == place.coordinates }
                val zone = saved?.zoneId ?: place.zoneId ?: placeTimeZoneClient.resolve(place.coordinates)
                require(zone in ZoneId.getAvailableZoneIds())
                if (revision != placeZoneRevision) return@launch
                val resolved = place.copy(zoneId = zone)
                placeResults = placeResults.map { if (it.id == place.id) resolved else it }
                pendingSearchPlace = null
                if (saveSearchSelection) searchPlaceToSave = resolved else activateSearchPlace(resolved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (revision == placeZoneRevision) {
                    placeZoneError = "Couldn’t find this place’s time zone. Check your connection and try again. Your current place hasn’t changed."
                }
            } finally {
                if (revision == placeZoneRevision) resolvingPlaceZone = false
            }
        }
    }

    private fun activateSearchPlace(place: PlaceMatch) {
        stopRequests()
        deviceSelected = false
        position = Position(place.coordinates, LocationMode.SEARCH, place.name, zoneId = place.zoneId)
        locationError = null
        finishLocationSelection()
        save { store.setLocationMode(LocationMode.SEARCH) }
    }
    fun selectPlace(place: SavedPlace, persist: Boolean = true) {
        stopRequests(); deviceSelected = false
        position = Position(place.coordinates, LocationMode.SAVED, place.name, savedPlaceId = place.id, zoneId = place.zoneId)
        locationError = null
        finishLocationSelection()
        if (persist) save { store.setLocationMode(LocationMode.SAVED, place.id) }
    }
    fun setDefaultPlace(id: String?) = save { store.setDefaultPlace(id) }
    fun savePlace(place: SavedPlace, onSaved: () -> Unit, usePlace: Boolean = false, makeDefault: Boolean = false) {
        if (savingPlace) return
        savingPlace = true
        viewModelScope.launch {
            try {
                store.savePlace(place, select = usePlace, makeDefault = makeDefault, clearDefault = preferences.defaultPlaceId == place.id && !makeDefault)
                if (usePlace || makeDefault) selectPlace(place, persist = false)
                else if (position?.savedPlaceId == place.id) position = position?.copy(label = place.name, coordinates = place.coordinates, zoneId = place.zoneId)
                onSaved()
                if (makeDefault) message = "${place.name} is your default place."
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "Couldn’t save this place. Please try again." }
            finally { savingPlace = false }
        }
    }
    fun deletePlace(place: SavedPlace) = save {
        store.deletePlace(place.id)
        if (position?.savedPlaceId == place.id) position = null
    }
    fun saveCurrentAsDefault() {
        val current = position ?: return
        val existing = preferences.places.find { it.id == current.savedPlaceId || (it.coordinates == current.coordinates && it.zoneId == current.zoneId) }
        val place = existing ?: SavedPlace(UUID.randomUUID().toString(), current.label.removeSuffix(" · Example").take(60), current.coordinates, current.zoneId ?: current.takeIf { it.mode == LocationMode.DEVICE }?.let { ZoneId.systemDefault().id })
        savePlace(place, onSaved = {}, usePlace = true, makeDefault = true)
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
        if (!explored) { exploreDate = now.atZone(position!!.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()).toLocalDate(); explored = true }
        screen = Screen.EXPLORE
    }
    fun exploreZone(): ZoneId = when (exploreZoneId) {
        "place" -> position?.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
        "home" -> preferences.clocks.safeHomeZone()
        "utc" -> java.time.ZoneOffset.UTC
        else -> ZoneId.systemDefault()
    }
    fun showDayPreview() { if (position != null) screen = Screen.DAY_PREVIEW }
    fun showPlaces() { screen = Screen.PLACES }
    fun showHelp() { screen = Screen.HELP }
    fun showPreferences() { screen = Screen.PREFERENCES }
    fun showWidgets() { screen = Screen.WIDGETS }
    fun openWidgetPlace() {
        if (!loaded) { pendingWidgetOpen = true; return }
        val place = preferences.places.find { it.id == preferences.widgetPlaceId }
        if (place == null) showWidgets() else selectPlace(place)
    }
    fun setWidgetPlace(id: String) = save { store.setWidgetPlace(id) }
    fun setLockScreenCard(value: Boolean) = save { store.setLockScreenCard(value) }
    fun setLockScreenPlaceName(value: Boolean) = save { store.setLockScreenPlaceName(value) }
    fun saveCurrentForWidget() {
        val current = position ?: return
        if (savingPlace) return
        val existing = preferences.places.find { it.id == current.savedPlaceId }
        if (existing != null) { setWidgetPlace(existing.id); return }
        savingPlace = true
        viewModelScope.launch {
            try {
                val place = SavedPlace(UUID.randomUUID().toString(), current.label.removeSuffix(" · Example").take(60), current.coordinates, current.zoneId ?: current.takeIf { it.mode == LocationMode.DEVICE }?.let { ZoneId.systemDefault().id })
                store.savePlace(place, forWidget = true)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { message = "Couldn’t save this place. Check your saved-place limit and try again." }
            finally { savingPlace = false }
        }
    }
    private fun refreshGlance() {
        viewModelScope.launch {
            try { GlanceController.refresh(getApplication()) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { android.util.Log.w("SolarWidget", "Widget refresh unavailable") }
        }
    }
    fun back() {
        if (savingClocks) return
        when (screen) {
            Screen.CLOCKS -> cancelClocks()
            Screen.LOCATION -> {
                if (position?.mode != LocationMode.DEVICE) { stopRequests(); deviceSelected = false }
                screen = if (position != null) locationReturn.takeUnless { it == Screen.WELCOME } ?: Screen.TODAY else Screen.WELCOME
            }
            Screen.HELP -> showPreferences()
            Screen.WIDGETS -> showPreferences()
            Screen.PREFERENCES, Screen.EXPLORE, Screen.PLACES, Screen.DAY_PREVIEW -> showToday()
            else -> Unit
        }
    }
    fun setSeconds(value: Boolean) = save { store.setSeconds(value) }
    fun setAppearance(value: Appearance) = save { store.setAppearance(value) }
    fun setVisualTheme(value: VisualTheme) = save { store.setVisualTheme(value) }
    fun setReducedMotion(value: Boolean) = save { store.setReducedMotion(value) }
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
