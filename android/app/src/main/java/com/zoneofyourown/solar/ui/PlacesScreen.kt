package com.zoneofyourown.solar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import com.zoneofyourown.solar.location.PlaceMatch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.*
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesScreen(model: SolarViewModel) {
    val focus = LocalFocusManager.current
    val query = model.placeQuery
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val saved = model.preferences.places
    val canAdd = saved.size < Places.LIMIT
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Saved") }, modifier = Modifier.testTag("places-saved-tab"))
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Search") }, modifier = Modifier.testTag("places-search-tab"))
        }
        if (tab == 0) Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Saved places", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { editor = "new" }, enabled = canAdd, modifier = Modifier.testTag("add-place")) { Text("Add place") }
            }
            if (saved.isEmpty()) {
                Text("Save a place to return to it offline.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { tab = 1 }) { Text("Find a place") }
            }
            for (place in saved) {
                var menu by rememberSaveable(place.id) { mutableStateOf(false) }
                ListItem(
                    headlineContent = { Text(place.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(buildList {
                            if (model.position?.savedPlaceId == place.id) add("Current")
                            if (model.preferences.defaultPlaceId == place.id) add("Default")
                            add(place.zoneId?.let { zoneAbbreviation(model.now, ZoneId.of(it)) } ?: "Phone zone fallback")
                        }.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = {
                        Box {
                            IconButton(onClick = { menu = true }, modifier = Modifier.testTag("place-menu-${place.name}")) { Icon(Icons.Default.MoreVert, "Options for ${place.name}") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                val isDefault = model.preferences.defaultPlaceId == place.id
                                DropdownMenuItem(text = { Text(if (isDefault) "Remove default" else "Set as default") }, onClick = { menu = false; model.setDefaultPlace(if (isDefault) null else place.id) }, modifier = Modifier.testTag("default-place-${place.name}"))
                                DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; editor = "saved:${place.id}" }, modifier = Modifier.testTag("edit-place-${place.name}"))
                                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = place.id }, modifier = Modifier.testTag("delete-place-${place.name}"))
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable { model.selectPlace(place) }.testTag("use-place-${place.name}"),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f))
            }
            if (model.position != null && model.position?.mode != LocationMode.SAVED) {
                OutlinedButton(onClick = { editor = "current" }, enabled = canAdd, modifier = Modifier.fillMaxWidth().testTag("save-current-place")) { Text("Save current place") }
            }
            if (model.preferences.defaultPlaceId != null) Text("Your default place opens when the app starts. Viewing another place does not change it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!canAdd) Text("You have 20 saved places. Delete one to make room.", style = MaterialTheme.typography.bodySmall)
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(query, model::changePlaceQuery, label = { Text("Find a place") },
            placeholder = { Text("City, address, or landmark") },
            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); model.searchPlaces() }),
            trailingIcon = {
                if (query.isNotEmpty()) TextButton(onClick = { model.changePlaceQuery("") }, modifier = Modifier.testTag("clear-place-search")) { Text("Clear") }
            }, modifier = Modifier.fillMaxWidth().testTag("place-search"))
        Button(onClick = { focus.clearFocus(); model.searchPlaces() },
            enabled = query.trim().length >= 2 && !model.searchingPlaces,
            modifier = Modifier.fillMaxWidth().testTag("search-online")) {
            Text(if (model.searchingPlaces) "Searching…" else "Search online")
        }
        Text("Search: Photon · Selected coordinates: TimeAPI for time zone. Saved places work offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (model.searchingPlaces) LinearProgressIndicator(Modifier.fillMaxWidth().testTag("place-search-loading"))
        model.placeSearchError?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("place-search-error"))
            TextButton(onClick = model::searchPlaces, modifier = Modifier.testTag("retry-place-search")) { Text("Try again") }
        }
        if (model.searchedPlaces && model.placeResults.isEmpty()) {
            Text("No matches found. Try adding a city or country, or enter coordinates with Add place.", modifier = Modifier.testTag("place-search-empty"))
        }
        if (model.placeResults.isNotEmpty()) {
            Text("Search results", style = MaterialTheme.typography.titleMedium)
            for (result in model.placeResults) {
                SearchResultCard(result, canAdd || saved.any { it.id == result.id },
                    onUse = { model.useSearchResult(result) }, onSave = { model.prepareSearchPlace(result, savePlace = true) })
            }
            val uri = LocalUriHandler.current
            TextButton(onClick = { uri.openUri("https://www.openstreetmap.org/copyright") }) { Text("© OpenStreetMap contributors · Photon ↗") }
        }
        HorizontalDivider()
        Text("City directory", style = MaterialTheme.typography.titleMedium)
        Text("Approximate city centers · available offline", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val cities = Places.search(query)
        if (cities.isEmpty()) Text("City not listed? Add a place using its coordinates.")
        for (entry in cities) {
            OutlinedCard {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.name, fontWeight = FontWeight.Medium)
                    Text(entry.region, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { model.useCity(entry) }, modifier = Modifier.testTag("city-use-${entry.name}")) { Text("Use once") }
                        TextButton(onClick = { editor = "city:${entry.name}" }, enabled = canAdd, modifier = Modifier.testTag("city-save-${entry.name}")) { Text("Save place") }
                    }
                }
            }
        }
        }
    }
    model.pendingSearchPlace?.let { place ->
        AlertDialog(
            onDismissRequest = model::cancelPlaceSelection,
            title = { Text(if (model.resolvingPlaceZone) "Finding local time zone…" else "Time zone unavailable") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(place.name)
                    if (model.resolvingPlaceZone) LinearProgressIndicator(Modifier.fillMaxWidth().testTag("place-zone-loading"))
                    model.placeZoneError?.let { Text(it, modifier = Modifier.testTag("place-zone-error")) }
                }
            },
            confirmButton = {
                if (!model.resolvingPlaceZone) TextButton(onClick = model::retryPlaceZone, modifier = Modifier.testTag("retry-place-zone")) { Text("Try again") }
            },
            dismissButton = { TextButton(onClick = model::cancelPlaceSelection, modifier = Modifier.testTag("cancel-place-zone")) { Text("Cancel") } },
        )
    }
    (editor ?: model.searchPlaceToSave?.let { "search:${it.id}" })?.let { seed ->
        val result = model.searchPlaceToSave?.takeIf { "search:${it.id}" == seed }
        val existing = saved.find { "saved:${it.id}" == seed || it.id == result?.id }
        val city = Places.cities.find { "city:${it.name}" == seed }
        val current = model.position.takeIf { seed == "current" }
        PlaceEditor(model, seed, existing,
            existing?.name ?: result?.name?.take(60) ?: city?.name ?: current?.takeUnless { it.mode == LocationMode.DEVICE }?.label?.removeSuffix(" · Example").orEmpty(),
            result?.coordinates ?: existing?.coordinates ?: city?.coordinates ?: current?.coordinates,
            result?.zoneId ?: existing?.zoneId ?: city?.zoneId ?: current?.zoneId,
            result = result,
        ) { editor = null; model.closeSearchPlaceEditor(); focus.clearFocus() }
    }
    saved.find { it.id == deleting }?.let { place ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete ${place.name}?") },
            text = { Text(if (model.position?.savedPlaceId == place.id) "This also clears your selected location. You can choose another place afterward." else if (model.preferences.defaultPlaceId == place.id) "This also removes your default place." else "Remove this saved name and its coordinates from this device?") },
            confirmButton = { TextButton(onClick = { model.deletePlace(place); deleting = null }, modifier = Modifier.testTag("confirm-delete-place")) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}

@Composable
private fun SearchResultCard(result: PlaceMatch, canSave: Boolean, onUse: () -> Unit, onSave: () -> Unit) {
    OutlinedCard(onClick = onUse, modifier = Modifier.fillMaxWidth().testTag("search-result-${result.id}")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(result.name, style = MaterialTheme.typography.titleMedium)
            if (result.region.isNotBlank()) Text(result.region, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.5f, %.5f", result.coordinates.latitude, result.coordinates.longitude), style = MaterialTheme.typography.bodySmall)
            result.zoneId?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onUse, modifier = Modifier.testTag("search-use-${result.id}")) { Text("Use once") }
                TextButton(onClick = onSave, enabled = canSave, modifier = Modifier.testTag("search-save-${result.id}")) { Text("Save & set default") }
            }
        }
    }
}

@Composable
private fun PlaceEditor(model: SolarViewModel, seed: String, existing: SavedPlace?, initialName: String,
                        coordinates: Coordinates?, zoneId: String?, result: PlaceMatch? = null, dismiss: () -> Unit) {
    var name by rememberSaveable(seed) { mutableStateOf(initialName) }
    var latitude by rememberSaveable(seed) { mutableStateOf(coordinates?.latitude?.toString().orEmpty()) }
    var longitude by rememberSaveable(seed) { mutableStateOf(coordinates?.longitude?.toString().orEmpty()) }
    var zone by rememberSaveable(seed) { mutableStateOf(zoneId.orEmpty()) }
    var makeDefault by rememberSaveable(seed) { mutableStateOf(result != null || seed == "current" || existing?.id == model.preferences.defaultPlaceId && existing != null) }
    var error by rememberSaveable(seed) { mutableStateOf<String?>(null) }
    val id = rememberSaveable(seed) { existing?.id ?: result?.id ?: UUID.randomUUID().toString() }
    val zones = remember { ZoneId.getAvailableZoneIds().sorted() }
    AlertDialog(
        onDismissRequest = { if (!model.savingPlace) dismiss() }, title = { Text(if (existing == null) "Save a place" else "Edit place") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.testTag("place-name"))
                OutlinedTextField(latitude, { latitude = it }, label = { Text("Latitude") }, singleLine = true, readOnly = result != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.testTag("place-latitude"))
                OutlinedTextField(longitude, { longitude = it }, label = { Text("Longitude") }, singleLine = true, readOnly = result != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.testTag("place-longitude"))
                Text("North/east are positive; south/west are negative.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(zone, { zone = it }, label = { Text(if (result != null) "Local time zone" else "Time zone (optional)") }, placeholder = { Text("America/New_York") },
                    singleLine = true, modifier = Modifier.testTag("place-zone"))
                if (zone.isNotBlank() && zone !in zones) {
                    zones.filter { it.replace('_', ' ').contains(zone.trim(), ignoreCase = true) }.take(4).forEach { id ->
                        TextButton(onClick = { zone = id }) { Text(id) }
                    }
                }
                Text("The time zone is for civil-time comparisons. Solar time uses longitude.", style = MaterialTheme.typography.bodySmall)
                if (result != null) Text("Time zone found automatically. Sunrise and sunset use this place’s local time.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth().toggleable(value = makeDefault, role = Role.Checkbox, onValueChange = { makeDefault = it }).testTag("make-default-place"), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = makeDefault, onCheckedChange = null)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text("Set as default place")
                        Text("Open here next time, even after a temporary search.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("place-error")) }
            }
        },
        confirmButton = {
            TextButton(enabled = !model.savingPlace, modifier = Modifier.testTag("save-place"), onClick = {
                val lat = Places.coordinate(latitude); val lon = Places.coordinate(longitude)
                error = when {
                    name.isBlank() -> "Give this place a name."
                    lat == null || lon == null || !Coordinates.isValid(lat, lon) -> "Latitude must be −90 to 90; longitude must be −180 to 180."
                    result != null && zone.isBlank() -> "Keep the detected time zone or select another valid zone."
                    zone.isNotBlank() && zone.trim() !in zones -> "Select a valid time zone, or leave it blank."
                    else -> null
                }
                if (error == null) {
                    val place = SavedPlace(id, name.trim(), Coordinates(lat!!, lon!!), zone.trim().takeIf { it.isNotEmpty() })
                    model.savePlace(place, onSaved = dismiss, usePlace = result != null, makeDefault = makeDefault)
                }
            }) { Text(if (model.savingPlace) "Saving…" else if (makeDefault) "Save & set default" else if (result != null) "Save & use" else "Save place") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !model.savingPlace) { Text("Cancel") } },
    )
}
