package com.zoneofyourown.solar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.*
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.abs

/** Every theme shares the same controls and reading order. Only the visual treatment changes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayScreen(model: SolarViewModel) {
    val position = model.position ?: return
    val preferences = model.preferences
    val canSaveCurrent = preferences.places.size < Places.LIMIT || preferences.places.any { it.coordinates == position.coordinates && it.zoneId == position.zoneId }
    val now = model.now
    val zone = sceneZone(position)
    val date = now.atZone(zone).toLocalDate()
    val day = remember(date, position.coordinates, zone) { SunCalculator.day(date, position.coordinates, zone) }
    val solar = SolarCalculator.calculate(now, position.coordinates.longitude)
    val delta = solar.longitudeMinutes + solar.equationOfTimeMinutes - zone.rules.getOffset(now).totalSeconds / 60.0
    var details by rememberSaveable(position.coordinates) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = if (preferences.visualTheme == VisualTheme.PIXEL) PixelPanelShape else MaterialTheme.shapes.large,
            border = if (preferences.visualTheme == VisualTheme.PIXEL) BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = .4f)) else null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Local solar time", style = MaterialTheme.typography.labelLarge)
                ClockTime(clockText(solar.apparent, preferences.seconds), 52f, Modifier.testTag("solar-time"))
                if (solar.apparent.toLocalDate() != date) Text(dateLabel(solar.apparent.toLocalDate(), date), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${civilTimeLabel(position)} · ${zoneAbbreviation(now, zone)}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    Text(clockText(now, zone, false), Modifier.testTag("local-civil-time"), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        SunScene(day, now, position.coordinates, preferences.reducedMotion, Modifier.height(160.dp), onClick = model::showDayPreview)
        Column(Modifier.testTag("today-sun-events"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SunEvents(day)
            Text("${daylightText(day)} daylight · ${if (position.zoneId == null) "Phone zone" else zoneAbbreviation(now, zone)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { details = true }, modifier = Modifier.weight(1f).testTag("today-details")) { Text("Details") }
            Button(onClick = model::showDayPreview, modifier = Modifier.weight(1f).testTag("today-preview")) { Text("Explore day") }
        }
        if (position.mode == LocationMode.DEVICE && (position.isStale() || model.locationError != null)) {
            TextButton(onClick = { model.openLocation() }) { Text("Location needs attention") }
        }
        if (position.mode == LocationMode.SEARCH) {
            TextButton(onClick = model::saveCurrentAsDefault, enabled = !model.savingPlace && canSaveCurrent,
                modifier = Modifier.fillMaxWidth().testTag("save-current-default")) { Text(if (model.savingPlace) "Saving…" else "Save & set default") }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Your clocks", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = model::openClocks) { Text(if (preferences.clocks.count == 0) "Add" else "Edit") }
        }
        val cards = displayClocks(now, position.coordinates.longitude, preferences)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth < 360.dp || LocalDensity.current.fontScale > 1.25f) 1 else 2
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (row in cards.sortedBy { preferences.clocks.orderedKeys().indexOf(it.key) }.chunked(columns)) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (card in row) ComparisonClock(card, preferences.seconds, date, now, Modifier.weight(1f))
                    if (row.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
        TextButton(onClick = model::showExplore, modifier = Modifier.testTag("today-seasons")) { Text("Compare seasons →") }
    }
    if (details) ModalBottomSheet(onDismissRequest = { details = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Place & time details", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { details = false }, modifier = Modifier.testTag("today-details-done")) { Text("Done") }
            }
            Text(position.label, style = MaterialTheme.typography.titleMedium)
            Text(coordinatesText(position), Modifier.testTag("coordinates"))
            Text(sceneZoneLabel(position, zone), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { details = false; model.openLocation() }, modifier = Modifier.testTag("location-source"), contentPadding = PaddingValues(0.dp)) { Text(sourceLabel(position)) }
            if (position.mode == LocationMode.DEVICE) Text(fixText(position, model.locating), style = MaterialTheme.typography.bodySmall)
            if (position.mode == LocationMode.SEARCH || position.mode == LocationMode.MANUAL) Text("Temporary place. Save it to return without searching again.", style = MaterialTheme.typography.bodySmall)
            if (position.savedPlaceId != null && position.savedPlaceId == preferences.defaultPlaceId) Text("Default place · opens when the app starts", style = MaterialTheme.typography.labelMedium)
            else Button(onClick = model::saveCurrentAsDefault, enabled = !model.savingPlace && canSaveCurrent, modifier = Modifier.fillMaxWidth().testTag("details-save-default")) { Text(if (model.savingPlace) "Saving…" else "Save & set default") }
            HorizontalDivider()
            Text("${durationText(abs(delta), false)} ${if (delta < 0) "behind" else "ahead of"} ${civilTimeLabel(position).lowercase(Locale.US)} · ${zoneAbbreviation(now, zone)}", Modifier.testTag("explain-difference"))
            CalculationRow("UTC", clockText(now, ZoneOffset.UTC, true))
            CalculationRow("Longitude offset", durationText(solar.longitudeMinutes))
            CalculationRow("Seasonal correction", durationText(solar.equationOfTimeMinutes))
            Text("Solar time = UTC + longitude offset + seasonal correction.", style = MaterialTheme.typography.bodyMedium)
            Text("At solar noon the solar clock reads 12:00. Daylight saving changes civil time, not solar time. The correction shifts the clock by minutes; it is not the number of daylight hours.", style = MaterialTheme.typography.bodySmall)
            Text("Sun paths and horizon times are estimates. Terrain and weather are not modeled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { details = false; model.showExplore() }) { Text("Compare seasons →") }
            Spacer(Modifier.height(12.dp))
        }
    }
}
