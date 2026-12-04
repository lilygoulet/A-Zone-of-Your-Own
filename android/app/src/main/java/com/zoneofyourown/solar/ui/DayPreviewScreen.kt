package com.zoneofyourown.solar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.location.Position
import java.time.*
import java.util.Locale
import kotlin.math.roundToLong

internal fun sceneZone(position: Position): ZoneId = position.zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
// With the device's own location, the phone's time zone is the local time zone:
// Android updates it automatically (network time zone) when the user travels.
internal fun usesPhoneZoneAsLocal(position: Position): Boolean = position.zoneId == null && position.mode == LocationMode.DEVICE
internal fun civilTimeLabel(position: Position): String = when {
    position.zoneId != null || usesPhoneZoneAsLocal(position) -> "Local time"
    else -> "Phone time (place zone unknown)"
}
internal fun sceneZoneLabel(position: Position, zone: ZoneId): String = when {
    position.zoneId != null -> "Place zone · ${zone.id}"
    usesPhoneZoneAsLocal(position) -> "Local zone (from phone) · ${zone.id}"
    else -> "Phone zone · ${zone.id}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPreviewScreen(model: SolarViewModel) {
    val position=model.position ?: return
    val zone=sceneZone(position)
    // null follows the real clock. Scrubbing changes only this screen, never device time or Today.
    var selectedMillis by rememberSaveable(position.coordinates,zone.id) { mutableStateOf<Long?>(null) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    val instant=selectedMillis?.let(Instant::ofEpochMilli) ?: model.now
    val date=instant.atZone(zone).toLocalDate()
    val day=remember(date,position.coordinates,zone) { SunCalculator.day(date,position.coordinates,zone) }
    val solar=SolarCalculator.calculate(instant,position.coordinates.longitude)
    val sun=SunCalculator.position(instant,position.coordinates)
    fun chooseDate(target: LocalDate) {
        selectedMillis=target.atTime(instant.atZone(zone).toLocalTime()).atZone(zone).toInstant().toEpochMilli()
    }
    val liveControls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(if(selectedMillis==null) "Live" else "Preview",Modifier.weight(1f).testTag("day-mode"),
                color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelLarge)
            TextButton(onClick={selectedMillis=null},modifier=Modifier.testTag("day-now")) { Text("Now") }
        }
    }
    val dateControls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick={chooseDate(date.minusDays(1))},modifier=Modifier.semantics { contentDescription = "Previous day" }.testTag("day-previous")) { Text("‹",style=MaterialTheme.typography.headlineMedium) }
            TextButton(onClick={showCalendar=true},modifier=Modifier.testTag("day-date")) { Text("${dateText(date)}, ${date.year}") }
            IconButton(onClick={chooseDate(date.plusDays(1))},modifier=Modifier.semantics { contentDescription = "Next day" }.testTag("day-next")) { Text("›",style=MaterialTheme.typography.headlineMedium) }
        }
    }
    val timeReadings: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Solar time",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                ClockTime(clockText(solar.apparent.plusNanos(1_000_000),false),32f,Modifier.testTag("preview-solar-time"))
                if(solar.apparent.toLocalDate()!=date) Text(dateText(solar.apparent.toLocalDate()),style=MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f)) {
                Text("Civil time · ${zoneAbbreviation(instant,zone)}",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                ClockTime(clockText(instant,zone,false),32f,Modifier.testTag("preview-civil-time"))
                Text(offsetText(instant,zone),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    val timeControls: @Composable () -> Unit = {
        Column {
            Slider(value=(Duration.between(day.start,instant).seconds/60f).coerceIn(0f,day.minutes-1f),
                onValueChange={selectedMillis=day.start.plusSeconds(it.roundToLong()*60).toEpochMilli()},
                valueRange=0f..(day.minutes-1f),modifier=Modifier.semantics { contentDescription = "Time of day"; stateDescription = "${clockText(instant,zone,false)} ${zoneAbbreviation(instant,zone)} ${offsetText(instant,zone)}" }.testTag("day-slider"))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text(clockText(day.start,zone,false),style=MaterialTheme.typography.labelSmall)
                Text("Drag to explore",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text("23:59",style=MaterialTheme.typography.labelSmall)
            }
        }
        // Presets are also accessible alternatives to dragging the slider.
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for((label,event) in listOf("Sunrise" to day.sunrise,"Noon" to day.noon,"Sunset" to day.sunset, "Night" to day.date.atTime(21, 0).atZone(day.zone).toInstant())) {
                OutlinedButton(onClick={selectedMillis=event?.toEpochMilli()},enabled=event!=null,
                    shape=if(LocalVisualTheme.current==VisualTheme.PIXEL) PixelPanelShape else androidx.compose.foundation.shape.RoundedCornerShape(50),
                    modifier=Modifier.weight(1f).testTag("day-jump-${label.lowercase(Locale.US)}"),contentPadding=PaddingValues(horizontal=4.dp,vertical=8.dp)) { Text(label) }
            }
        }
    }
    val details: @Composable () -> Unit = {
        Text(sceneZoneLabel(position,zone),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        SunEvents(day)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Daylight",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(daylightText(day),style=MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f)) {
                Text("Sun elevation",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format(Locale.US,"%.1f°",sun.elevation),style=MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f)) {
                Text("Direction",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${direction(sun.azimuth)} · ${sun.azimuth.toInt()}°",style=MaterialTheme.typography.titleMedium)
            }
        }
        if(day.minutes!=1440L) Text("This civil day is ${day.minutes/60} hours because the zone’s clock changes. The slider follows elapsed time.",style=MaterialTheme.typography.bodySmall)
        Text("Estimated Sun path and horizon times. Landscape is illustrative; terrain and weather are not modeled.",
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Previewing leaves your live clock unchanged.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > 590.dp && maxHeight < 500.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=8.dp), horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(position.label,style=MaterialTheme.typography.titleMedium)
                    SunScene(day,instant,position.coordinates,model.preferences.reducedMotion,Modifier.height(140.dp))
                    timeReadings()
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    liveControls()
                    dateControls()
                    timeControls()
                    details()
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=8.dp),
                verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text(position.label,style=MaterialTheme.typography.titleMedium)
                liveControls()
                dateControls()
                SunScene(day,instant,position.coordinates,model.preferences.reducedMotion)
                timeReadings()
                timeControls()
                details()
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    if(showCalendar) {
        val state=rememberDatePickerState(initialSelectedDateMillis=date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),yearRange=2000..2100)
        DatePickerDialog(onDismissRequest={showCalendar=false},
            confirmButton={ TextButton(onClick={state.selectedDateMillis?.let { chooseDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) };showCalendar=false}){Text("Choose date")} },
            dismissButton={ TextButton(onClick={showCalendar=false}){Text("Cancel")} }) { DatePicker(state) }
    }
}
