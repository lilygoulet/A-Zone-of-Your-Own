package com.zoneofyourown.solar.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zoneofyourown.solar.SolarViewModel
import com.zoneofyourown.solar.core.Places
import com.zoneofyourown.solar.core.SolarGlance
import com.zoneofyourown.solar.glance.GlanceController
import java.time.ZoneId
import java.util.Locale

@Composable
fun GlanceScreen(model: SolarViewModel) {
    val context = LocalContext.current
    val preferences = model.preferences
    val place = preferences.places.find { it.id == preferences.widgetPlaceId }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    var allowed by remember { mutableStateOf(GlanceController.canNotify(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = GlanceController.canNotify(context)
        if (granted) model.setLockScreenCard(true)
        else notice = "Notifications are off. You can enable them in Android notification settings."
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = GlanceController.canNotify(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    fun notificationSettings() {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionLabel("Place")
        if (place != null) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(place.name, Modifier.weight(1f).testTag("widget-place-name"), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { choosing = true }) { Text("Change") }
                    }
                    Text("Solar time ≈", style = MaterialTheme.typography.labelMedium)
                    ClockTime(clockText(model.now, ZoneId.of(SolarGlance.clockZone(model.now, place.coordinates.longitude)), false), 40f)
                    val zone = place.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
                    Text("${if (place.zoneId == null) "Phone time" else "Local time"} · ${clockText(model.now, zone, false)} ${zoneAbbreviation(model.now, zone)}")
                    if (place.zoneId == null) Text("This place has no time zone. Sunrise and sunset use phone time.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Text("Choose a saved place for your widget and lock screen card.")
            if (preferences.places.isNotEmpty()) Button(onClick = { choosing = true }, modifier = Modifier.testTag("choose-widget-place")) { Text("Choose saved place") }
        }
        val current = model.position
        if (current != null && place?.coordinates != current.coordinates) {
            val savedCurrent = preferences.places.any { it.id == current.savedPlaceId }
            OutlinedButton(onClick = model::saveCurrentForWidget,
                enabled = !model.savingPlace && (savedCurrent || preferences.places.size < Places.LIMIT),
                modifier = Modifier.fillMaxWidth().testTag("widget-use-current")) {
                Text(if (model.savingPlace) "Saving…" else if (savedCurrent) "Use ${current.label}" else "Save ${current.label.removeSuffix(" · Example")} for widgets")
            }
            if (!savedCurrent && preferences.places.size >= Places.LIMIT) Text("Delete a saved place to make room, or choose one you already saved.", style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = model::showPlaces) { Text("Find or manage places") }
        Text("Uses a fixed saved place. No background GPS tracking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        SectionLabel("Home screen")
        Button(onClick = {
            notice = if (place != null && runCatching { GlanceController.requestPin(context, place, preferences) }.getOrDefault(false)) "Confirm Add in the Android widget prompt."
                else "Long-press your home screen, choose Widgets, then Solar Time."
        }, enabled = place != null, modifier = Modifier.fillMaxWidth().testTag("pin-widget")) { Text("Add home screen widget") }
        Text("Matches your app theme. Long-press the widget to resize it.", style = MaterialTheme.typography.bodySmall)
        Text("On supported phones, you can also add Solar Time from the lock screen’s widget picker.", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        SectionLabel("Lock screen")
        SwitchRow("Clock card", "A quiet notification. Tap to open this place.", preferences.lockScreenCard, "lock-card", enabled = place != null) { enabled ->
            notice = null
            if (!enabled) model.setLockScreenCard(false)
            else if (allowed) model.setLockScreenCard(true)
            else if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else notificationSettings()
        }
        SwitchRow("Show place name", "Off keeps the place name out of the notification.", preferences.lockScreenPlaceName, "lock-place-name", enabled = place != null, onChange = model::setLockScreenPlaceName)
        if (preferences.lockScreenCard && !allowed) Text("Android is blocking this notification. Enable it in settings to show the card.", color = MaterialTheme.colorScheme.error)
        Text("Android controls lock screen visibility. Allow Solar Time and silent notifications in your lock screen settings. Tap Hide on the card, or turn it off here, to remove it.", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = ::notificationSettings, modifier = Modifier.testTag("notification-settings")) { Text("Android notification settings") }
        Text("The outside-app solar clock is approximate: its offset is rounded to a minute and refreshed periodically. Open the app for seconds. No internet is needed for these clocks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        notice?.let { Text(it, modifier = Modifier.testTag("widget-notice")) }
    }
    if (choosing) AlertDialog(onDismissRequest = { choosing = false }, title = { Text("Widget place") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                for (saved in preferences.places) Row(Modifier.fillMaxWidth().clickable { model.setWidgetPlace(saved.id); choosing = false }
                    .padding(vertical = 8.dp).testTag("widget-select-${saved.id}"), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = saved.id == preferences.widgetPlaceId, onClick = null)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(saved.name)
                        Text(saved.zoneId ?: "Phone zone fallback", style = MaterialTheme.typography.bodySmall)
                        Text(String.format(Locale.US, "%.3f, %.3f", saved.coordinates.latitude, saved.coordinates.longitude), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { choosing = false }) { Text("Cancel") } })
}
