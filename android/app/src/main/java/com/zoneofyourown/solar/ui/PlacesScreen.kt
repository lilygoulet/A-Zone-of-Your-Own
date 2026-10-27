package com.zoneofyourown.solar.ui

import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.*
import java.time.ZoneId
import java.util.Locale
import java.util.UUID

@Composable
fun PlacesScreen(model: SolarViewModel) {
    val focus = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by rememberSaveable { mutableStateOf<String?>(null) }
    val saved = model.preferences.places
    val canAdd = saved.size < Places.LIMIT
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(query, { query = it }, label = { Text("Find a place") },
            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.fillMaxWidth().testTag("place-search"))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Saved places", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { editor = "new" }, enabled = canAdd, modifier = Modifier.testTag("add-place")) { Text("Add place") }
        }
        if (saved.isEmpty()) Text("Save a place to return to its solar time. Saved coordinates stay on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val matches = saved.filter { it.name.contains(query.trim(), ignoreCase = true) }
        if (saved.isNotEmpty() && matches.isEmpty()) Text("No saved places match.", style = MaterialTheme.typography.bodySmall)
        for (place in matches) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(place.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (model.position?.savedPlaceId == place.id) Text("Current", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(String.format(Locale.US, "%.5f, %.5f", place.coordinates.latitude, place.coordinates.longitude), style = MaterialTheme.typography.bodySmall)
                    place.zoneId?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = { model.selectPlace(place) }, modifier = Modifier.testTag("use-place-${place.name}")) { Text("Use place") }
                        TextButton(onClick = { editor = "saved:${place.id}" }, modifier = Modifier.testTag("edit-place-${place.name}")) { Text("Edit") }
                        TextButton(onClick = { deleting = place.id }, modifier = Modifier.testTag("delete-place-${place.name}")) { Text("Delete") }
                    }
                }
            }
        }
        if (model.position != null && model.position?.mode != LocationMode.SAVED) {
            OutlinedButton(onClick = { editor = "current" }, enabled = canAdd, modifier = Modifier.fillMaxWidth().testTag("save-current-place")) { Text("Save current location") }
        }
        if (!canAdd) Text("You have 20 saved places. Delete one to make room.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    editor?.let { seed ->
        val existing = saved.find { "saved:${it.id}" == seed }
        val city = Places.cities.find { "city:${it.name}" == seed }
        val current = model.position.takeIf { seed == "current" }
        PlaceEditor(model, seed, existing,
            existing?.name ?: city?.name ?: current?.takeUnless { it.mode == LocationMode.DEVICE }?.label?.removeSuffix(" · Example").orEmpty(),
            existing?.coordinates ?: city?.coordinates ?: current?.coordinates,
            existing?.zoneId ?: city?.zoneId ?: current?.zoneId,
        ) { editor = null; focus.clearFocus() }
    }
    saved.find { it.id == deleting }?.let { place ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete ${place.name}?") },
            text = { Text(if (model.position?.savedPlaceId == place.id) "This also clears your selected location. You can choose another place afterward." else "Remove this saved name and its coordinates from this device?") },
            confirmButton = { TextButton(onClick = { model.deletePlace(place); deleting = null }, modifier = Modifier.testTag("confirm-delete-place")) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}

@Composable
private fun PlaceEditor(model: SolarViewModel, seed: String, existing: SavedPlace?, initialName: String,
                        coordinates: Coordinates?, zoneId: String?, dismiss: () -> Unit) {
    var name by rememberSaveable(seed) { mutableStateOf(initialName) }
    var latitude by rememberSaveable(seed) { mutableStateOf(coordinates?.latitude?.toString().orEmpty()) }
    var longitude by rememberSaveable(seed) { mutableStateOf(coordinates?.longitude?.toString().orEmpty()) }
    var zone by rememberSaveable(seed) { mutableStateOf(zoneId.orEmpty()) }
    var error by rememberSaveable(seed) { mutableStateOf<String?>(null) }
    val id = rememberSaveable(seed) { existing?.id ?: UUID.randomUUID().toString() }
    val zones = remember { ZoneId.getAvailableZoneIds().sorted() }
    AlertDialog(
        onDismissRequest = { if (!model.savingPlace) dismiss() }, title = { Text(if (existing == null) "Save a place" else "Edit place") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.testTag("place-name"))
                OutlinedTextField(latitude, { latitude = it }, label = { Text("Latitude") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.testTag("place-latitude"))
                OutlinedTextField(longitude, { longitude = it }, label = { Text("Longitude") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.testTag("place-longitude"))
                Text("North/east are positive; south/west are negative.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(zone, { zone = it }, label = { Text("Time zone (optional)") }, placeholder = { Text("America/New_York") },
                    singleLine = true, modifier = Modifier.testTag("place-zone"))
                if (zone.isNotBlank() && zone !in zones) {
                    zones.filter { it.replace('_', ' ').contains(zone.trim(), ignoreCase = true) }.take(4).forEach { id ->
                        TextButton(onClick = { zone = id }) { Text(id) }
                    }
                }
                Text("The time zone is for civil-time comparisons. Solar time uses longitude.", style = MaterialTheme.typography.bodySmall)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("place-error")) }
            }
        },
        confirmButton = {
            TextButton(enabled = !model.savingPlace, modifier = Modifier.testTag("save-place"), onClick = {
                val lat = Places.coordinate(latitude); val lon = Places.coordinate(longitude)
                error = when {
                    name.isBlank() -> "Give this place a name."
                    lat == null || lon == null || !Coordinates.isValid(lat, lon) -> "Latitude must be −90 to 90; longitude must be −180 to 180."
                    zone.isNotBlank() && zone.trim() !in zones -> "Select a valid time zone, or leave it blank."
                    else -> null
                }
                if (error == null) model.savePlace(SavedPlace(id, name.trim(), Coordinates(lat!!, lon!!), zone.trim().takeIf { it.isNotEmpty() }), dismiss)
            }) { Text(if (model.savingPlace) "Saving…" else "Save place") }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !model.savingPlace) { Text("Cancel") } },
    )
}
