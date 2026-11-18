package com.zoneofyourown.solar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zoneofyourown.solar.Screen
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.Appearance
import com.zoneofyourown.solar.core.ClockPreferences
import com.zoneofyourown.solar.core.LocationMode
import com.zoneofyourown.solar.core.SolarCalculator
import com.zoneofyourown.solar.core.SunCalculator
import com.zoneofyourown.solar.core.VisualTheme
import com.zoneofyourown.solar.location.Position
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

@Composable
fun SolarApp(
    model: SolarViewModel,
    requestLocation: () -> Unit,
    openAppSettings: () -> Unit,
    openLocationSettings: () -> Unit,
    setDarkSystemBars: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val awake = model.preferences.keepAwake && model.screen == Screen.TODAY
    DisposableEffect(view, awake) {
        view.keepScreenOn = awake
        onDispose { view.keepScreenOn = false }
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> model.onForeground()
                Lifecycle.Event.ON_STOP -> model.onBackground()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) model.onForeground()
        onDispose { owner.lifecycle.removeObserver(observer); model.onBackground() }
    }
    BackHandler(model.screen in listOf(Screen.LOCATION, Screen.CLOCKS, Screen.PREFERENCES, Screen.EXPLORE, Screen.PLACES, Screen.HELP, Screen.DAY_PREVIEW, Screen.WIDGETS)) { model.back() }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(model.message) {
        model.message?.let { snackbar.showSnackbar(it, withDismissAction = true); model.clearMessage() }
    }
    var quickPlaces by rememberSaveable { mutableStateOf(false) }
    SolarTheme(model.preferences, setDarkSystemBars) {
            Scaffold(
                topBar = {
                    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (model.screen in listOf(Screen.LOCATION, Screen.CLOCKS, Screen.HELP, Screen.DAY_PREVIEW, Screen.WIDGETS)) {
                            IconButton(onClick = model::back, enabled = !model.savingClocks) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                        }
                        if (model.screen == Screen.TODAY && model.position != null) {
                            TextButton(onClick = { quickPlaces = true }, modifier = Modifier.weight(1f).testTag("quick-place-switcher"), contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                                    Text(model.position!!.label.removeSuffix(" · Example"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                    Text(dateText(model.now.atZone(sceneZone(model.position!!)).toLocalDate()), style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Default.KeyboardArrowDown, "Switch place")
                            }
                        } else {
                            Text(
                                when (model.screen) {
                                    Screen.CLOCKS -> "Clock settings"
                                    Screen.PREFERENCES -> "Preferences"
                                    Screen.EXPLORE -> "Explore"
                                    Screen.PLACES -> "Places"
                                    Screen.HELP -> "About solar time"
                                    Screen.WIDGETS -> "Widget & lock screen"
                                    Screen.DAY_PREVIEW -> "Explore the day"
                                    Screen.LOCATION -> "Your location"
                                    else -> "Solar Time"
                                },
                                Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (model.screen == Screen.TODAY && model.position != null) {
                            IconButton(onClick = model::openClocks) { Icon(Icons.Default.Settings, "Clock settings") }
                        }
                    }
                },
                bottomBar = {
                    if (model.screen in listOf(Screen.WELCOME, Screen.TODAY, Screen.PLACES, Screen.EXPLORE, Screen.PREFERENCES)) {
                        AppNavigation(model)
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                        if (!model.loaded) CircularProgressIndicator(Modifier.align(Alignment.Center))
                        else when (model.screen) {
                            Screen.WELCOME -> WelcomeScreen(model, requestLocation)
                            Screen.TODAY -> model.position?.let { TodayScreen(model) }
                                ?: WelcomeScreen(model, requestLocation)
                            Screen.LOCATION -> LocationScreen(model, requestLocation, openAppSettings, openLocationSettings)
                            Screen.CLOCKS -> ClockSettingsScreen(model)
                            Screen.PREFERENCES -> PreferencesScreen(model)
                            Screen.EXPLORE -> ExploreScreen(model)
                            Screen.PLACES -> PlacesScreen(model)
                            Screen.HELP -> HelpScreen()
                            Screen.DAY_PREVIEW -> DayPreviewScreen(model)
                            Screen.WIDGETS -> GlanceScreen(model)
                        }
                    }
                }
            }
        if (quickPlaces) QuickPlaceSheet(model, requestLocation) { quickPlaces = false }
    }
}

@Composable
internal fun AppNavigation(model: SolarViewModel, immersive: Boolean = false, onToday: () -> Unit = model::showToday) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (immersive) Color(0xFFFFE1A3) else MaterialTheme.colorScheme.onSecondaryContainer,
        selectedTextColor = if (immersive) Color(0xFFFFE1A3) else MaterialTheme.colorScheme.onSurface,
        indicatorColor = if (immersive) Color(0xFF314D47) else MaterialTheme.colorScheme.secondaryContainer,
        unselectedIconColor = if (immersive) Color(0xFFD4E0D9) else MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = if (immersive) Color(0xFFD4E0D9) else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    NavigationBar(containerColor = if (immersive) Color(0xFF142F30) else MaterialTheme.colorScheme.surfaceVariant) {
        NavigationBarItem(
            colors = colors,
            selected = model.screen in listOf(Screen.TODAY, Screen.WELCOME),
            onClick = onToday,
            icon = { SunIcon(color = LocalContentColor.current) },
            label = { Text("Today") }, modifier = Modifier.testTag("nav-today"),
        )
        NavigationBarItem(
            colors = colors,
            selected = model.screen == Screen.PLACES, onClick = model::showPlaces,
            icon = { Icon(Icons.Default.Place, null) }, label = { Text("Places") },
            modifier = Modifier.testTag("nav-places"),
        )
        NavigationBarItem(
            colors = colors,
            selected = model.screen == Screen.EXPLORE,
            onClick = model::showExplore, enabled = model.position != null,
            icon = { SeasonIcon() }, label = { Text("Explore") }, modifier = Modifier.testTag("nav-explore"),
        )
        NavigationBarItem(
            colors = colors,
            selected = model.screen == Screen.PREFERENCES,
            onClick = model::showPreferences,
            icon = { PreferenceIcon() }, label = { Text("Preferences") }, modifier = Modifier.testTag("nav-preferences"),
        )
    }
}

@Composable
private fun WelcomeScreen(model: SolarViewModel, requestLocation: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        SunIcon(Modifier.size(80.dp))
        Spacer(Modifier.height(8.dp))
        Text("Local solar time", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Medium)
        Text("Choose a location to get started.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { model.selectExample() }, modifier = Modifier.fillMaxWidth().testTag("choose-example")) { Text("Try Chapel Hill example") }
        OutlinedButton(onClick = requestLocation, modifier = Modifier.fillMaxWidth()) { Text("Use device location") }
        TextButton(onClick = { model.openLocation(manual = true) }) { Text("Enter coordinates") }
    }
}

@Composable
internal fun ClockTime(value: String, maximumSp: Float, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    if (LocalVisualTheme.current == VisualTheme.PIXEL) {
        PixelClock(value, maximumSp, modifier, color)
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        val scale = LocalDensity.current.fontScale
        val size = min(maximumSp, maxWidth.value / (value.length * .64f * scale)).coerceAtLeast(12f)
        Text(value, fontFamily = FontFamily.Monospace, fontSize = size.sp, fontWeight = FontWeight.Normal, maxLines = 1, color = color)
    }
}

internal fun displayClocks(now: Instant, longitude: Double, preferences: ClockPreferences): List<DisplayClock> {
    val zone = ZoneId.systemDefault()
    val solar = SolarCalculator.calculate(now, longitude)
    val clocks = preferences.clocks
    return buildList {
        if (clocks.local) add(DisplayClock("local", "Phone time", now.atZone(zone).toLocalDateTime(), "${city(zone)} · ${zoneAbbreviation(now, zone)}", zone))
        if (clocks.utc) add(DisplayClock("utc", "UTC", now.atOffset(ZoneOffset.UTC).toLocalDateTime(), "Coordinated Universal Time", ZoneOffset.UTC))
        if (clocks.home) {
            val home = clocks.safeHomeZone()
            val dst = if (home.rules.isDaylightSavings(now)) " · DST" else ""
            add(DisplayClock("home", "Home · ${city(home)}", now.atZone(home).toLocalDateTime(), "${zoneAbbreviation(now, home)} · ${offsetText(now, home)}$dst", home))
        }
        for (zoneId in clocks.worldZones) {
            val other = ZoneId.of(zoneId)
            val dst = if (other.rules.isDaylightSavings(now)) " · DST" else ""
            add(DisplayClock("world:$zoneId", city(other), now.atZone(other).toLocalDateTime(), "${zoneAbbreviation(now, other)} · ${offsetText(now, other)}$dst", other))
        }
        if (clocks.mean) add(DisplayClock("mean", "Mean solar", solar.mean, "UTC ${durationText(solar.longitudeMinutes)}"))
    }
}

internal data class DisplayClock(val key: String, val label: String, val time: LocalDateTime, val note: String, val zone: ZoneId? = null)

@Composable
internal fun ComparisonClock(clock: DisplayClock, seconds: Boolean, reference: LocalDate, now: Instant, modifier: Modifier) {
    var details by rememberSaveable(clock.key) { mutableStateOf(false) }
    OutlinedCard(onClick = { details = true }, modifier = modifier.testTag("card-${clock.key}")) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(clock.label, style = MaterialTheme.typography.labelLarge)
            ClockTime(clockText(clock.time, seconds), 28f)
            Text(clock.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (clock.time.toLocalDate() != reference) Text(dateLabel(clock.time.toLocalDate(), reference), style = MaterialTheme.typography.labelSmall)
        }
    }
    if (details) AlertDialog(onDismissRequest = { details = false }, title = { Text(clock.label) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ClockTime(clockText(clock.time, seconds), 36f)
                Text(dateText(clock.time.toLocalDate()) + ", ${clock.time.year}")
                Text(clock.note)
                clock.zone?.let { zone ->
                    Text(if (zone == ZoneOffset.UTC) "UTC+00:00" else zone.id, style = MaterialTheme.typography.bodySmall)
                    Text(if (zone.rules.isDaylightSavings(now)) "Daylight saving time is in effect." else "Daylight saving time is not in effect.")
                    val transition = remember(zone, now.atZone(zone).toLocalDate()) { zone.rules.nextTransition(now) }
                    if (transition != null) Text("Next clock change: ${dateText(transition.instant.atZone(zone).toLocalDate())}, ${transition.instant.atZone(zone).year}. Offset changes from ${transition.offsetBefore} to ${transition.offsetAfter}.", style = MaterialTheme.typography.bodySmall)
                    else Text("This zone has no upcoming clock change in the device’s time-zone rules.", style = MaterialTheme.typography.bodySmall)
                    if (clock.key == "local") Text("Phone time follows your phone’s time zone. Choosing another solar location does not change your phone’s zone.", style = MaterialTheme.typography.bodySmall)
                } ?: Text("Mean solar time uses longitude only: UTC + 4 minutes per degree east. Apparent solar time also applies the seasonal correction. Neither uses daylight saving time.")
            }
        }, confirmButton = { TextButton(onClick = { details = false }, modifier = Modifier.testTag("clock-detail-done")) { Text("Done") } })
}

@Composable
internal fun CalculationRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LocationScreen(model: SolarViewModel, requestLocation: () -> Unit, appSettings: () -> Unit, deviceSettings: () -> Unit) {
    val focus = LocalFocusManager.current
    fun submitCoordinates() {
        model.selectManual()
        if (model.manualError == null) focus.clearFocus()
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        model.position?.let { position ->
            OutlinedCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionLabel("Current location")
                    Text(position.label, fontWeight = FontWeight.Medium)
                    Text(coordinatesText(position), style = MaterialTheme.typography.bodyMedium)
                    if (position.mode == LocationMode.DEVICE) Text(fixText(position, model.locating), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text("Device location is used while the app is open. A place is stored only when you choose to save it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = requestLocation, enabled = !model.locating, modifier = Modifier.fillMaxWidth()) { Text(if (model.locating) "Finding location…" else "Use device location") }
        if (model.locating) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = model::cancelLocation) { Text("Cancel request") }
        }
        model.locationError?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = appSettings) { Text("App settings") }
                TextButton(onClick = deviceSettings) { Text("Location settings") }
            }
        }
        ChoiceRow("Chapel Hill example", "35.91320, −79.05580 · Sample coordinates", Modifier.testTag("choose-example")) { model.selectExample() }
        ChoiceRow("Saved places & cities", "Choose a saved place or an offline city", onClick = model::showPlaces)
        TextButton(onClick = model::toggleManual, contentPadding = PaddingValues(0.dp)) { Text("Enter coordinates manually") }
        if (model.manualExpanded) {
            OutlinedTextField(model.manualName, { model.manualName = it }, label = { Text("Place label (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(model.manualLatitude, { model.manualLatitude = it }, label = { Text("Latitude") }, placeholder = { Text("35.91320") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth().testTag("manual-latitude"))
            OutlinedTextField(model.manualLongitude, { model.manualLongitude = it }, label = { Text("Longitude") }, placeholder = { Text("-79.05580") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submitCoordinates() }), modifier = Modifier.fillMaxWidth().testTag("manual-longitude"))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { model.manualLatitude = flipSign(model.manualLatitude) }) { Text("N / S ±") }
                TextButton(onClick = { model.manualLongitude = flipSign(model.manualLongitude) }) { Text("E / W ±") }
            }
            Text("West and south are negative. Used for this session; save it in Places to keep it.", style = MaterialTheme.typography.bodySmall)
            model.manualError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("manual-error")) }
            Button(onClick = { submitCoordinates() }, modifier = Modifier.fillMaxWidth()) { Text("Use these coordinates") }
        }
    }
}

@Composable
private fun ClockSettingsScreen(model: SolarViewModel) {
    val focus = LocalFocusManager.current
    val draft = model.clockDraft
    val home = draft.safeHomeZone()
    val zoneIds = remember { ZoneId.getAvailableZoneIds().sorted() }
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionLabel("Shown on Today")
                Text("${draft.count} / 4", style = MaterialTheme.typography.bodySmall)
            }
            if (draft.count > 1) {
                OutlinedCard {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("Display order", style = MaterialTheme.typography.labelLarge)
                        draft.orderedKeys().forEachIndexed { index, key ->
                            val label = when (key) {
                                "local" -> "Phone time"; "utc" -> "UTC"; "home" -> "Home · ${city(home)}"
                                "mean" -> "Mean solar"; else -> city(ZoneId.of(key.removePrefix("world:")))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { model.clockDraft = draft.move(key, -1) }, enabled = index > 0, modifier = Modifier.testTag("move-up-$key")) {
                                    Icon(Icons.Default.KeyboardArrowUp, "Move $label up")
                                }
                                IconButton(onClick = { model.clockDraft = draft.move(key, 1) }, enabled = index < draft.count - 1, modifier = Modifier.testTag("move-down-$key")) {
                                    Icon(Icons.Default.KeyboardArrowDown, "Move $label down")
                                }
                            }
                        }
                    }
                }
            }
            SwitchRow("Phone time", "${city(ZoneId.systemDefault())} · ${zoneAbbreviation(model.now, ZoneId.systemDefault())}", draft.local, "clock-local", enabled = draft.local || draft.count < 4) { model.clockDraft = draft.copy(local = it) }
            SwitchRow("UTC", "Coordinated Universal Time", draft.utc, "clock-utc", enabled = draft.utc || draft.count < 4) { model.clockDraft = draft.copy(utc = it) }
            SwitchRow("Home time", if (draft.home) city(home) else "Select a time zone", draft.home, "clock-home", enabled = draft.home || draft.count < 4) { model.clockDraft = draft.copy(home = it) }
            if (draft.home) {
                OutlinedTextField(model.zoneQuery, { model.zoneQuery = it }, label = { Text("Home time zone") }, placeholder = { Text("Search city or time zone") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("zone-search"))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(city(home), fontWeight = FontWeight.Medium)
                        ClockTime(clockText(model.now, home, false), 32f)
                        Text("${offsetText(model.now, home)} · ${dateText(model.now.atZone(home).toLocalDate())}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                val query = model.zoneQuery.trim().lowercase(Locale.ROOT)
                val candidates = if (query.isEmpty()) listOf(home.id, "Asia/Shanghai", "America/New_York", "Europe/London", "Asia/Tokyo", "Asia/Kathmandu").distinct()
                    else zoneIds.filter { it.replace('_', ' ').lowercase(Locale.ROOT).contains(query) || zoneAlias(it).contains(query) }.take(8)
                if (candidates.isEmpty()) Text("No matching time zone.", style = MaterialTheme.typography.bodySmall)
                for (id in candidates) {
                    val zone = ZoneId.of(id)
                    Row(
                        Modifier.fillMaxWidth().testTag("zone-$id").clickable {
                            model.clockDraft = model.clockDraft.copy(homeZone = id)
                            focus.clearFocus()
                        }.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(city(zone), style = MaterialTheme.typography.bodyMedium)
                            Text(id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(clockText(model.now, zone, false), style = MaterialTheme.typography.bodyMedium)
                        if (home.id == id) Icon(Icons.Default.Check, "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
            SwitchRow("Mean solar time", "Without seasonal correction", draft.mean, "clock-mean", enabled = draft.mean || draft.count < 4) { model.clockDraft = draft.copy(mean = it) }
            SectionLabel("World clocks")
            Text(if (draft.count == 4) "All four spaces are in use. Remove a clock to add another." else "Add a city to compare with solar time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            draft.worldZones.forEach { id ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(city(ZoneId.of(id)), style = MaterialTheme.typography.bodyLarge)
                        Text(id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { model.clockDraft = model.clockDraft.copy(worldZones = model.clockDraft.worldZones - id) }, modifier = Modifier.testTag("remove-$id")) { Text("Remove") }
                }
            }
            if (draft.count < 4) {
                OutlinedTextField(model.worldQuery, { model.worldQuery = it }, label = { Text("Find a world clock") }, placeholder = { Text("City or time zone") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth().testTag("world-search"))
                val query = model.worldQuery.trim().lowercase(Locale.ROOT)
                val choices = if (query.isEmpty()) listOf("Europe/London", "Asia/Tokyo", "America/Los_Angeles", "Africa/Bamako")
                    else zoneIds.filter { it.replace('_', ' ').lowercase(Locale.ROOT).contains(query) || zoneAlias(it).contains(query) }.take(12)
                val available = choices.filter { it !in draft.worldZones }
                if (available.isEmpty()) Text("No other matching time zones.", style = MaterialTheme.typography.bodySmall)
                available.forEach { id ->
                    val zone = ZoneId.of(id)
                    TextButton(onClick = {
                        if (model.clockDraft.count < 4) model.clockDraft = model.clockDraft.copy(worldZones = model.clockDraft.worldZones + id)
                        model.worldQuery = ""
                        focus.clearFocus()
                    }, modifier = Modifier.fillMaxWidth().testTag("world-$id")) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text("+ ${city(zone)}")
                            Text(id, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(clockText(model.now, zone, false))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        HorizontalDivider()
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (draft != model.preferences.clocks) "Unsaved changes" else "", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = model::cancelClocks, enabled = !model.savingClocks) { Text("Cancel") }
            }
            Button(onClick = model::saveClocks, enabled = !model.savingClocks, modifier = Modifier.fillMaxWidth().testTag("save-clocks")) { Text(if (model.savingClocks) "Saving…" else "Save clocks") }
        }
    }
}

@Composable
private fun PreferencesScreen(model: SolarViewModel) {
    val preferences = model.preferences
    var resetDialog by rememberSaveable { mutableStateOf(false) }
    var clearPlacesDialog by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text("Saved automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ThemeChoices(preferences.visualTheme, model::setVisualTheme)
        SectionLabel("Display")
        SwitchRow("Show seconds", checked = preferences.seconds, tag = "pref-seconds", onChange = model::setSeconds)
        PreferenceMenu("Appearance", when (preferences.appearance) { Appearance.SYSTEM -> "Match device"; Appearance.LIGHT -> "Light"; Appearance.DARK -> "Dark" },
            listOf("Match device", "Light", "Dark"), "pref-appearance") { value -> model.setAppearance(when (value) { "Light" -> Appearance.LIGHT; "Dark" -> Appearance.DARK; else -> Appearance.SYSTEM }) }
        PreferenceMenu("Text size", if (preferences.largeText) "Larger" else "Standard", listOf("Standard", "Larger"), "pref-text-size") { model.setLargeText(it == "Larger") }
        SwitchRow("Keep screen awake", "While Today is open", preferences.keepAwake, "pref-awake", onChange = model::setKeepAwake)
        SwitchRow("Reduce motion", "Instant sky transitions", preferences.reducedMotion, "pref-reduced-motion", onChange = model::setReducedMotion)
        ChoiceRow("Widget & lock screen", "A clock outside the app", Modifier.testTag("open-widgets"), model::showWidgets)
        SectionLabel("Location")
        ChoiceRow(model.position?.label ?: "Choose a location", model.position?.let(::sourceLabel) ?: "Example, device, or manual", Modifier.testTag("manage-location")) { model.openLocation() }
        Text("Saved places stay on this device. Device location is never saved automatically.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ChoiceRow("Clock settings", "${preferences.clocks.count} selected", onClick = model::openClocks)
        ChoiceRow("Saved places", "${preferences.places.size} ${if (preferences.places.size == 1) "place" else "places"}", onClick = model::showPlaces)
        ChoiceRow("About solar time", "How the clocks work · privacy · help", Modifier.testTag("open-help"), model::showHelp)
        Text("Calculated on your phone. No account or app backend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (preferences.places.isNotEmpty()) TextButton(onClick = { clearPlacesDialog = true }, modifier = Modifier.testTag("clear-places")) { Text("Clear saved places", color = MaterialTheme.colorScheme.error) }
        TextButton(onClick = { resetDialog = true }) { Text("Restore default preferences", color = MaterialTheme.colorScheme.error) }
    }
    if (clearPlacesDialog) AlertDialog(onDismissRequest = { clearPlacesDialog = false }, title = { Text("Clear saved places?") },
        text = { Text("Delete all saved place names and coordinates from this device. Widgets will be cleared and the lock screen card turned off. If a saved place is selected, you’ll need to choose a location again.") },
        confirmButton = { TextButton(onClick = { model.clearSavedPlaces(); clearPlacesDialog = false }, modifier = Modifier.testTag("confirm-clear-places")) { Text("Clear places") } },
        dismissButton = { TextButton(onClick = { clearPlacesDialog = false }) { Text("Cancel") } })
    if (resetDialog) AlertDialog(
        onDismissRequest = { resetDialog = false }, title = { Text("Restore defaults?") },
        text = { Text("Reset clock and display choices? Your current location will stay selected.") },
        confirmButton = { TextButton(onClick = { model.restoreDefaults(); resetDialog = false }) { Text("Restore defaults") } },
        dismissButton = { TextButton(onClick = { resetDialog = false }) { Text("Cancel") } },
    )
}

@Composable
internal fun PreferenceMenu(label: String, selected: String, options: List<String>, tag: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.testTag(tag)) { Text("$selected ▾") }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { expanded = false; onSelect(option) }) }
            }
        }
    }
}

internal fun sourceLabel(position: Position): String = when {
    position.isStale() -> "Stale device fix"
    position.mode == LocationMode.EXAMPLE -> "Example location"
    position.mode == LocationMode.MANUAL -> "Manual location"
    position.mode == LocationMode.SAVED -> "Saved place"
    position.mode == LocationMode.SEARCH -> "Search result"
    position.cached -> "Last known location"
    else -> "Device location"
}
internal fun coordinatesText(position: Position): String = String.format(Locale.US, "%.5f, %.5f", position.coordinates.latitude, position.coordinates.longitude)
internal fun fixText(position: Position, loading: Boolean): String =
    "${if (position.isStale()) "Stale" else if (position.cached) "Last known" else "Updated"} · ${ageText(position.ageSeconds())} ago" +
        (position.accuracyMeters?.let { " · ±${it.toInt()} m" } ?: "") + if (loading) " · refreshing" else ""
private fun zoneAlias(id: String): String = when (id) {
    "Africa/Bamako" -> "timbuktu mali"
    "Asia/Shanghai" -> "beijing china"
    "America/New_York" -> "chapel hill north carolina eastern"
    "Asia/Kolkata", "Asia/Calcutta" -> "india mumbai delhi"
    "Asia/Kathmandu", "Asia/Katmandu" -> "nepal kathmandu"
    else -> ""
}

private fun flipSign(value: String): String = if (value.trim().startsWith("-")) value.trim().removePrefix("-") else "-${value.trim()}"

private fun ageText(seconds: Long): String = when {
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60}m"
    seconds < 86400 -> "${seconds / 3600}h"
    else -> "${seconds / 86400}d"
}
