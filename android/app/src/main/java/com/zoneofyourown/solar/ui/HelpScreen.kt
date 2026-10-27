package com.zoneofyourown.solar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

@Composable
fun HelpScreen() {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("A Zone of Your Own", style = MaterialTheme.typography.headlineSmall)
        Text("Version 0.3.0 · Android", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HelpItem("What does the solar clock show?", "Local apparent solar time follows the Sun at the selected longitude. At solar noon it reads 12:00. The daily track marks clock hours; it is not a sunrise/sunset forecast.")
        HelpItem("Why is it different from my phone?", "Solar time = UTC + longitude × 4 minutes + the equation of time. Your phone uses a civil time zone and may apply daylight saving time. Comparing against UTC and comparing against your phone are two different offsets.")
        HelpItem("What is the seasonal correction?", "The equation of time accounts for Earth’s tilted axis and uneven orbital speed. Positive means apparent solar time is ahead of mean solar time. It does not describe the length of daylight. Explore compares this correction across dates.")
        HelpItem("Local, home, and world clocks", "Local time follows your phone’s selected time zone, even if you explore a different place. Home and world clocks follow their own named time zones and daylight saving rules. Tap a clock to see its full date, offset, and next clock change. Mean solar time applies only the longitude offset.")
        HelpItem("How accurate is it?", "The app uses approximate NOAA equations and the device clock. An incorrect phone clock or longitude produces an incorrect result. Latitude is displayed, but does not enter the solar-clock calculation. A one-degree longitude error changes solar time by four minutes. This is an educational clock, not an astronomical timing instrument.")
        HelpItem("Location isn’t working", "Check Android’s Location setting and the app’s location permission. Approximate access works; a GPS-only phone without Play services may need precise access. A stale or cached fix is labeled. Use the offline city directory, a saved place, or manual coordinates while waiting for a new fix.")
        HelpItem("What is saved or shared?", "Clock choices, appearance, and places you explicitly save are stored in the app’s private storage. Device fixes and one-time manual coordinates are not saved as a history. Saved places can be deleted under Places or cleared in Preferences. Android backups are disabled. The app has no account, ads, analytics, or app backend. Android and Google’s location provider may use their own positioning services.")
        HelpItem("What works offline?", "Solar calculations, the city directory, saved places, and world clocks work offline. Device location depends on the available GPS/network providers. Civil-time rules come from Android’s time-zone database and can become outdated if the device is not updated.")
        TextButton(onClick = { uri.openUri("https://gml.noaa.gov/grad/solcalc/solareqns.PDF") }) { Text("NOAA calculation reference ↗") }
    }
}

@Composable
private fun HelpItem(title: String, body: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    OutlinedCard(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(if (expanded) "−" else "+")
            }
            if (expanded) Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
