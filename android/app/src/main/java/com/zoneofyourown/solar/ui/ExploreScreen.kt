package com.zoneofyourown.solar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.Seasons
import com.zoneofyourown.solar.core.SolarCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(model: SolarViewModel) {
    val position = model.position ?: return
    val zone = model.exploreZone()
    val date = model.exploreDate
    val readings = remember(date.year, position.coordinates.longitude, zone) {
        Seasons.year(date.year, position.coordinates.longitude, zone)
    }
    val selected = readings[date.dayOfYear - 1]
    val today = SolarCalculator.calculate(model.now, position.coordinates.longitude).apparent.toLocalDate()
    val current = remember(today, position.coordinates.longitude, zone) { Seasons.onDate(today, position.coordinates.longitude, zone) }
    var calendar by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(position.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { model.openLocation() }) { Text("Change") }
        }
        Text("See how the solar clock changes through the year.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        val zoneChoices = buildMap {
            put("Phone time zone", "device")
            if (position.zoneId != null) put("Place time zone", "place")
            put("Home time zone", "home")
            put("UTC", "utc")
        }
        PreferenceMenu("Compare with", zoneChoices.entries.find { it.value == model.exploreZoneId }?.key ?: "Phone time zone", zoneChoices.keys.toList(), "explore-zone") {
            model.exploreZoneId = zoneChoices.getValue(it)
        }
        Text("${zone.id} · civil-time labels", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { calendar = true }, modifier = Modifier.weight(1f).testTag("explore-date")) {
                Text(date.format(DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US)))
            }
            TextButton(onClick = { model.exploreDate = today }, enabled = date != today) { Text("Today") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Seasonal correction", style = MaterialTheme.typography.labelLarge)
                Text(durationText(selected.equationOfTimeMinutes), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium, modifier = Modifier.testTag("explore-correction"))
                Text("Apparent solar time is ${durationText(abs(selected.equationOfTimeMinutes), false)} ${if (selected.equationOfTimeMinutes < 0) "behind" else "ahead of"} mean solar time.", style = MaterialTheme.typography.bodyMedium)
                if (date != today) {
                    val change = selected.equationOfTimeMinutes - current.equationOfTimeMinutes
                    Text("${durationText(abs(change), false)} ${if (change < 0) "less" else "more"} than today’s correction.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        OutlinedCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { model.exploreDate = date.minusYears(1) }, enabled = date.year > 1900, modifier = Modifier.testTag("previous-year").semantics { contentDescription = "Previous year" }) { Text("←") }
                    Text("${date.year} · minutes", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { model.exploreDate = date.plusYears(1) }, enabled = date.year < 2100, modifier = Modifier.testTag("next-year").semantics { contentDescription = "Next year" }) { Text("→") }
                }
                SeasonalChart(readings.map { it.equationOfTimeMinutes }, date.dayOfYear - 1)
                Slider(value = date.dayOfYear.toFloat(), onValueChange = { model.exploreDate = LocalDate.ofYearDay(date.year, it.roundToInt()) },
                    valueRange = 1f..date.lengthOfYear().toFloat(), steps = date.lengthOfYear() - 2,
                    modifier = Modifier.testTag("season-slider").semantics { contentDescription = "Solar date, day ${date.dayOfYear} of ${date.lengthOfYear()}" })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { model.exploreDate = date.minusDays(1) }, enabled = date > LocalDate.of(1900, 1, 1), modifier = Modifier.testTag("previous-day")) { Text("← Previous day") }
                    TextButton(onClick = { model.exploreDate = date.plusDays(1) }, enabled = date < LocalDate.of(2100, 12, 31), modifier = Modifier.testTag("next-day")) { Text("Next day →") }
                }
            }
        }
        SectionLabel("Solar noon on this date")
        Text("${clockText(selected.noon, zone, false)} ${zoneAbbreviation(selected.noon, zone)}", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("explore-noon"))
        Text("${dateText(selected.noon.atZone(zone).toLocalDate())} · ${city(zone)} · approximate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (date != today) Text("Today’s solar noon: ${clockText(current.noon, zone, false)} ${zoneAbbreviation(current.noon, zone)}", style = MaterialTheme.typography.bodyMedium)
        Text("Your solar clock reads 12:00 at solar noon. Civil times above use the selected comparison zone, including its daylight saving rules.", style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider()
        Text("What changes?", style = MaterialTheme.typography.titleMedium)
        Text("Longitude stays fixed at ${durationText(selected.longitudeMinutes)} from UTC. Earth’s tilted axis and uneven orbital speed cause the seasonal correction to change.", style = MaterialTheme.typography.bodyMedium)
        Text("A positive correction puts the solar clock ahead of mean solar time. It does not mean the day has more sunlight. Daylight saving time changes civil clocks, not the solar calculation.", style = MaterialTheme.typography.bodyMedium)
        Text("Approximate NOAA equations, evaluated at solar noon for the selected solar date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (calendar) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), yearRange = 1900..2100)
        DatePickerDialog(onDismissRequest = { calendar = false }, confirmButton = {
            TextButton(onClick = { picker.selectedDateMillis?.let { model.exploreDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }; calendar = false }) { Text("Show date") }
        }, dismissButton = { TextButton(onClick = { calendar = false }) { Text("Cancel") } }) { DatePicker(state = picker) }
    }
}

@Composable
private fun SeasonalChart(values: List<Double>, selected: Int) {
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val description = "Seasonal correction for the year. Selected day: ${durationText(values[selected])}. The slider below changes the date."
    Row(Modifier.height(170.dp)) {
        Column(Modifier.fillMaxHeight().padding(end = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("+20", "0", "−20").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
        Canvas(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = description }) {
            val top = 8.dp.toPx()
            val chartHeight = size.height - 2 * top
            fun point(i: Int) = Offset(i.toFloat() / (values.size - 1) * size.width, top + ((20 - values[i]) / 40).toFloat() * chartHeight)
            for (ratio in listOf(0f, .5f, 1f)) drawLine(grid, Offset(0f, top + chartHeight * ratio), Offset(size.width, top + chartHeight * ratio), 1.dp.toPx())
            val path = Path().apply { values.indices.forEach { i -> val p = point(i); if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
            drawPath(path, line, style = Stroke(2.dp.toPx()))
            val p = point(selected)
            drawLine(line.copy(alpha = .35f), Offset(p.x, top), Offset(p.x, top + chartHeight), 1.dp.toPx())
            drawCircle(line, 5.dp.toPx(), p)
        }
    }
    Row(Modifier.fillMaxWidth().padding(start = 30.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("Jan", "Apr", "Jul", "Oct", "Dec").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
    }
}
