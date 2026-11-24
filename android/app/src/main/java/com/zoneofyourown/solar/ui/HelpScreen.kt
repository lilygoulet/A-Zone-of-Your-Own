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
        Text("Version 0.8.1 · Android", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HelpItem("Finding a place", "In Places → Search, enter a city, address, or landmark and tap Search online. Add a region or country for similar names. Tap a result or Use once for a temporary visit, or choose Save & set default to save and reopen there next time. Saved places have their own tab; search text never filters them. Tap a saved row to switch; its menu contains Edit, Delete and Set as default. Results come from Photon and OpenStreetMap, whose coverage varies. Coordinates and the local time zone are filled in automatically when you choose a search result. Sunrise, sunset and daily previews use that place’s time zone, including daylight saving changes. If time zone lookup fails, retry or cancel; your current place stays unchanged. Search text and results are kept in memory for this session. One-time results are cleared when the app process ends. A chosen default opens on the next launch, even after a temporary visit. Without a default, a last selected saved place or example can still be restored.")
        HelpItem("What does the solar clock show?", "Local apparent solar time follows the Sun at the selected longitude. At solar noon it reads 12:00. Tap the Sun scene to preview a day without changing the live clock.")
        HelpItem("Themes and the home screen", "Classic, Storybook and Pixel Sky use the same controls. Tap the place at the top to switch, the gear for clock settings, and the scene or Explore day for the daily preview. Details contains coordinates, location source and the calculation. Storybook keeps its illustrated landscape; Pixel Sky keeps its pixel graphics. Themes also update your home-screen widget.")
        HelpItem("Comparing seasons", "Explore offers Today, Summer solstice and Winter solstice, with daylight duration and peak Sun elevation. Seasons follow the place’s hemisphere. Solstice dates are approximate and converted to its local calendar. A high Sun makes shorter shadows; a lower Sun makes longer ones. Daylight is measured in hours, while the equation of time is a minutes-scale correction to the solar clock. Open Clock correction through the year for the detailed chart and civil-zone comparison.")
        HelpItem("What does the Sun scene show?", "The curve plots estimated Sun elevation through the selected civil day. Tap it to drag through time, jump to sunrise/noon/sunset, or choose a date. Now returns to live time. Search results and named places use their detected or saved time zone; other coordinates use your phone zone, labeled on screen. Latitude and season affect the path and daylight duration. Polar day/night can have no sunrise or sunset. Scenery is decorative, not a compass, weather report, or terrain model.")
        HelpItem("What am I comparing?", "Today shows solar time beside the selected place’s local civil time, and the difference uses that same place’s zone. Sunrise and sunset also use it. If a place has no zone, Phone time is labeled as the fallback. The separate Phone time comparison clock always follows your device’s zone. Solar time = UTC + longitude × 4 minutes + the equation of time. Civil time may apply daylight saving time; solar time does not.")
        HelpItem("What is the seasonal correction?", "The equation of time accounts for Earth’s tilted axis and uneven orbital speed. Positive means apparent solar time is ahead of mean solar time. It does not describe the length of daylight. Explore compares this correction across dates.")
        HelpItem("Phone, home, and world clocks", "Phone time follows your phone’s selected time zone, even if you explore a different place. Home and world clocks follow their own named time zones and daylight saving rules. Tap a clock to see its full date, offset, and next clock change. Mean solar time applies only the longitude offset.")
        HelpItem("How accurate is it?", "The app uses approximate NOAA equations and the device clock. An incorrect phone clock or longitude produces an incorrect result. Latitude affects the Sun path and horizon times, but does not enter the solar-clock calculation. Sunrise and sunset are estimates using a level horizon and standard refraction; actual visibility depends on terrain and atmosphere. A one-degree longitude error changes solar time by four minutes. This is an educational clock, not an astronomical timing instrument.")
        HelpItem("Location isn’t working", "Check Android’s Location setting and the app’s location permission. Approximate access works; a GPS-only phone without Play services may need precise access. A stale or cached fix is labeled. Use the offline city directory, a saved place, or manual coordinates while waiting for a new fix.")
        HelpItem("What is saved or shared?", "Clock choices, appearance, and places you explicitly save are stored in the app’s private storage. Device fixes and one-time coordinates are not saved as a history. Search online sends the text you submit to Photon, which also receives the connection’s IP address. The search request contains no device location, saved places, or account ID. Choosing an online result sends that result’s coordinates to TimeAPI to find its time zone; TimeAPI also receives the connection’s IP address. Device fixes are not sent to TimeAPI. Time zones are cached in memory and kept with places you explicitly save. Saved places can be deleted under Places or cleared in Preferences. Android backups are disabled. The app has no account, ads, analytics, or app backend. Android and Google’s location provider may use their own positioning services.")
        HelpItem("Widget and lock screen", "Open Preferences → Widget & lock screen. Choose a saved place or explicitly save the current place, then Add home screen widget. The launcher asks you to confirm. The widget follows your app theme and appearance. Long-press it to resize. You can also long-press the home screen and choose Widgets → Solar Time. Compatible systems offer a lock-screen widget picker; this is controlled by Android and the manufacturer. For other phones, enable Clock card for a quiet notification. Allow notifications and lock-screen/silent notification display in Android settings. Place names are hidden from the card by default; Show place name is optional. Tap the widget or card to open its saved place, unlocking normally if required. Hide or dismiss the card turns it off. Deleting the selected saved place clears widget content and disables the card. All widgets share the chosen fixed place and do not track GPS. The outside-app solar clock rounds its offset to the nearest minute and refreshes the correction periodically; it is approximate, especially if Android delays refresh while idle. The clock itself keeps ticking in the host. Sunrise/sunset labels include their calculation date; use ↻ to refresh. No foreground service, exact alarms, or network access are needed.")
        HelpItem("What works offline?", "Solar calculations, the city directory, saved places, and world clocks work offline. Finding and selecting new online places requires internet access and available Photon and TimeAPI services. Saved time zones and the bundled city directory need no lookup. You can always enter coordinates manually. Device location depends on the available GPS/network providers. Civil-time rules come from Android’s time-zone database and can become outdated if the device is not updated.")
        TextButton(onClick = { uri.openUri("https://gml.noaa.gov/grad/solcalc/solareqns.PDF") }) { Text("NOAA calculation reference ↗") }
        TextButton(onClick = { uri.openUri("https://timeapi.io/") }) { Text("Time zone lookup · TimeAPI ↗") }
        TextButton(onClick = { uri.openUri("https://www.openstreetmap.org/copyright") }) { Text("Search data © OpenStreetMap contributors ↗") }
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
