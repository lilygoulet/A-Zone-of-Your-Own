# Android app

## Release 1.0.1

The 1.0.1 release updates device-location time-zone labels, keeps the phone zone when saving device locations, and defaults Home time to America/New_York. It uses the same release key as 1.0.0. Version code: 15. For setup, tests, signing and updates, start with [BUILDING.md](BUILDING.md). The release keystore and its passwords are distributed separately; neither belongs in this repository. See [RELEASE-1.0.1.md](RELEASE-1.0.1.md) for verification and remaining client acceptance checks.

## Storybook Sun visibility (0.8.1)

The Sun scales to the scene card instead of the portrait artwork, with a brighter rim and glow. Its vertical position covers more of the sky as its calculated elevation increases. The dark overlay over the upper sky has been removed. Solar calculations, saved places, widget settings and navigation are unchanged.

## Places, Today, and Explore (0.8.0)

- **Places → Saved:** tap a row to switch immediately. The three-dot menu contains Edit, Delete, Set as default, and Remove default. Search has its own tab and never filters saved rows.
- **Places → Search:** search online or use the offline city directory. Use once makes a temporary selection. Save & set default opens a review form with the detected coordinates and time zone; leave Set as default place checked to reopen there on the next app launch. You can also save a temporary search from Today or its Details sheet.
- **Today:** all three themes use the same place switcher, clock settings, solar/local clocks, Sun scene, horizon times, Details, and Explore day controls. Coordinates, source status and the calculation live in Details. Storybook retains its illustrated landscape; daily preview uses the same screen as the other themes, including sunrise/noon/sunset/night jumps.
- **Explore:** Today, Summer solstice and Winter solstice compare daylight duration and peak Sun height. Seasons follow the selected place’s hemisphere (near the equator, the buttons use June/December names). Estimates use the place’s local calendar and zone. The expandable clock-correction section retains the annual graph and comparison-zone selector. Changing that selector affects civil clock labels, not the place’s daylight calculation.

A default place is independent of the current location and widget location. Choosing another place, an example, GPS, or a temporary result does not replace it. On a cold launch, the default takes priority; without one, the existing last-saved-place/example/device restoration applies. Removing a default leaves its saved row; deleting the row or clearing saved places also clears the default. Restoring display preferences preserves it. Names, coordinates and IANA zones stay in the existing on-device DataStore.

Solstice dates are estimated by finding 90°/270° apparent solar-longitude crossings with the [NOAA solar-calculator equations](https://gml.noaa.gov/grad/solcalc/main.js), then converting to the place’s zone. They are intended for seasonal previews, not precise ephemerides. Regression checks compare the 2026 instants to the [USNO Universal Time table](https://aa.usno.navy.mil/calculated/seasons?dst=false&year=2026&tz=0). Sun heights and horizon events retain the existing approximate NOAA model; terrain and weather are not modeled.


Native Kotlin app for **A Zone of Your Own**. The UI uses Jetpack Compose. Clock choices and display preferences are saved with DataStore. Device location uses Google’s Fused Location Provider, with Android LocationManager as a fallback on phones without working Play services.

## What works

- Live local solar time in 24-hour format, with the coordinates used in the calculation.
- Device location, the Chapel Hill example, manual coordinates, and an offline directory of city centers.
- Online place search for cities, addresses and landmarks through Photon / OpenStreetMap. Select a result to use its coordinates, or save it for offline use.
- Saved places with names, coordinates, optional time zones, editing, deletion, and restoration after reopening.
- Approximate or precise location permission, retry, cancellation, and links to system settings.
- Current, cached, and stale location labels. Active requests stop when the app goes into the background.
- Up to four comparison clocks: local time, UTC, home time, mean solar time, or searchable world time zones. Home and world clocks use date-specific DST rules.
- Clock settings with Save/Cancel and display ordering. Tap a comparison clock for its full date, DST status, and next clock change.
- Separate Preferences for seconds, appearance, text size, keeping Today awake, and clearing saved places.
- Explore: select a date, move through an annual correction chart, and compare solar noon across seasons using phone, place, home, or UTC time.
- In-app help covering the calculation, privacy, offline use, accuracy, and location recovery.
- Phone, landscape, and larger-text layouts with a bounded content width on larger screens.
- A live Sun scene with estimated elevation, sunrise, solar noon, sunset, and daylight duration.
- Daily preview: scrub time, jump to horizon events, choose a date, and return to Now without changing the live clock.
- Classic, Storybook, and Pixel Sky themes, independent light/dark appearance, and reduced motion. Pixel Sky includes pixel clocks, stepped panels and grid-drawn Sun scenery.
- Quick place switching from the location name on Today.
- Storybook landscape with changing light inside the shared Sun scene; comparison clocks remain below the common Today controls.

Android 8.0 (API 26) or newer is required. On phones without Play services, device location uses the available Android network/GPS providers. A GPS-only phone may need precise permission. Example and manual coordinates work offline. No account, backend, API key, or paid service is needed.

## Home comparison, widget and lock screen (0.7.0)

Today shows apparent solar time and the selected place’s civil time together. The difference uses that place’s named zone, including the rules for the displayed date. Daily preview compares both clocks at the preview instant. For device location, the phone zone is labeled Local time. For other coordinates without a known zone, the fallback explicitly says Phone time. The optional comparison clock previously labeled Local time is now Phone time; its behavior and saved setting are unchanged.

1. Open **Preferences → Widget & lock screen**.
2. Choose a saved place, or tap **Save [current place] for widgets**. This explicitly saves its fixed coordinates. Choosing another place in Today does not change the widget’s place.
3. Tap **Add home screen widget**, then confirm in the system prompt. If the launcher does not support pin requests, long-press the home screen and choose **Widgets → Solar Time**. All widget instances use the same selected place. New widgets start at 4 × 2 cells. Wide cards show solar and local clocks side by side with dated sunrise/sunset; narrow cards stack the clocks and omit the events. The card follows the app’s Classic, Storybook or Pixel Sky theme and its light/dark appearance. Long-press to resize; an existing widget keeps its launcher allocation after an app update.
4. To use a notification on the lock screen, enable **Clock card**. Android 13+ requests notification permission. Android settings must also allow lock-screen and silent notifications. **Show place name** is off by default. The time itself is intentionally public when the card is enabled; coordinates are never shown.
5. Tap the widget or card to open the chosen place in Today. Normal unlocking is required when the phone is secured. Tap **Hide**, dismiss the card, or turn it off in Preferences to remove it.
6. Editing the saved place updates the outside-app display. Deleting it, or clearing saved places, clears widget content and disables the notification. Restore default display preferences preserves widget configuration.

The project specifications identify the client phone as **Moto G 2022**, but its exact Android version is not recorded. Home-screen widgets and the notification route are the compatibility targets. Direct lock-screen widget placement is only available if the installed Android/OEM lock-screen host supports it; the app cannot add itself there or guarantee a recommendation. No system lock-screen widget picker is present on the current API 35 phone emulator.

Outside-app solar time uses Android `TextClock` with a solar UTC offset rounded to the nearest minute. Rounding is within 30 seconds at refresh time; the equation of time continues to change, and Android may delay correction refresh while idle. The display is labeled approximate and omits seconds. Civil time uses the saved named zone directly. Hosts tick these clocks while the app is closed; correction and dated sunrise/sunset text refresh on widget updates, time changes, app/configuration changes, and a non-waking inexact interval. Refresh is requested about every 30 minutes, not guaranteed. Tap ↻ or open the app for a fresh calculation. No background GPS, foreground service, exact alarm permission, or internet request is used.

- [Android lock-screen widget availability](https://android-developers.googleblog.com/2025/03/widgets-on-lock-screen-faq.html)
- [Widget update limits](https://developer.android.com/develop/ui/views/appwidgets/advanced)
- [Notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)

## Search for a place (0.6.1)

1. Open **Places → Search**, type a city, address or landmark, then tap **Search online** or the keyboard's Search key. Adding a city or country helps distinguish similar names. Chinese place names are supported where the map contains them.
2. Check the result's region and coordinates. Tap **Use once**. The app finds its local time zone, then opens its solar clock.
3. To keep it, choose **Save & set default**, review the name and automatically filled time zone, then save. It becomes the current place and opens after a cold start. Uncheck **Set as default place** if you only want to save it. Selecting the same map result again edits its existing saved record.
4. New searches need internet access. Saved places, the bundled city directory and manual coordinates work offline. Up to 20 places can be saved.

After you select a Photon result, TimeAPI resolves its coordinates to a named time zone such as `Europe/Paris`. Today, sunrise/sunset and daily previews use that zone and the date-specific daylight saving rules from Android. The app does not reuse today's UTC offset for other dates. If lookup fails, **Try again** retries; **Cancel** keeps the current place. Saving keeps coordinates and zone together for offline reuse. The save dialog allows a manual zone override if needed. Manually entered coordinates and older saved places without a zone still use the labeled phone zone until a zone is supplied. Device fixes are not sent for automatic zone lookup.

Search runs only on submission, with an in-memory cache of 20 queries, serialized requests and a minimum one-second request interval. Editing the query cancels the previous search and clears old matches. Timeouts, empty results and service errors keep the existing selected location available.

Search sends the typed text to `https://photon.komoot.io/api/`. Selecting an online result sends only its coordinates to `https://timeapi.io/api/v1/timezone/coordinate`. Both services receive the connection's IP address. Device fixes and the saved-place list are not sent. Lookup requests have 8-second connection/read timeouts; successful zones are cached for up to 40 coordinate pairs in memory and stored with explicitly saved places. Query/result/lookup cache data is cleared with the app process. Saved zones are reused without an additional lookup. Service coverage and availability are not guaranteed; retry or use a saved/bundled place if either service is unavailable. The public server is suitable for modest project use and may throttle requests or become unavailable. Map coverage and address matching vary. For wider deployment, configure an appropriately provisioned Photon instance or another geocoder.

- [TimeAPI documentation](https://timeapi.io/swagger/index.html)
- [Photon API](https://github.com/komoot/photon/blob/master/docs/api-v1.md)
- [Public server terms](https://photon.komoot.io/)
- [OpenStreetMap attribution](https://www.openstreetmap.org/copyright)

## Get the code

Until this pull request is merged, use the `android/native-app` branch:

```sh
git clone https://github.com/lilygoulet/A-Zone-of-Your-Own.git
cd A-Zone-of-Your-Own
git switch android/native-app
```

If you already cloned the repository, run `git fetch origin`, then `git switch android/native-app`.

## Open in Android Studio

1. Install Android Studio from [developer.android.com/studio](https://developer.android.com/studio).
2. Open Android Studio and choose **Open**. Select the repository’s **android** folder, which contains `settings.gradle.kts`.
3. Open **Settings → Build, Execution, Deployment → Build Tools → Gradle**. Set **Gradle JDK** to **17**. If it is missing, use **Download JDK** and choose Temurin 17.
4. Open **Tools → SDK Manager**. Under **SDK Platforms**, install **Android 16 / API 36**. Under **SDK Tools**, install **Android SDK Platform-Tools** and **Build-Tools 35.0.0**. Enable **Show Package Details** to select that Build-Tools version.
5. Click **Sync Project with Gradle Files** and wait for dependencies to finish downloading. Use the versions already pinned in the project for the first build.
6. Select the **app** run configuration.

The first sync requires internet access. Android Studio creates `local.properties` with your SDK path; that file is ignored by Git.

## Run on an emulator

1. Open **Tools → Device Manager → Create Virtual Device**.
2. Choose a phone and install a **Google APIs** system image for API 35 or 36. Use an image that matches your computer’s architecture.
3. Start the emulator, select it in Android Studio, and click **Run**.
4. In the app, choose **Try Chapel Hill example** for a repeatable demo.
5. To test device location, open the emulator’s **Extended Controls → Location**, enter a point, and send it. Then choose **Use device location** in the app and grant access. Emulator location is simulated.

## Run on the team’s phone

1. On the phone, open **Settings → About phone** and tap **Build number** seven times.
2. Open **Developer options** and enable **USB debugging**.
3. Connect the phone with a data-capable USB cable. Accept the USB debugging prompt on the phone.
4. Select the phone in Android Studio and click **Run**.
5. For live location, turn on the phone’s Location setting and allow location access when the app asks. Approximate access is supported.

If the phone does not appear, check the cable, the USB debugging prompt, and `adb devices` in Android Studio’s Terminal.

## Build from a terminal

Use JDK 17 and an installed Android SDK. Run these commands from the **android** folder:

```sh
./gradlew :core:test :app:assembleDebug :app:lintDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

The installable debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

To install it on a connected device:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The wrapper downloads the pinned Gradle version and checks its SHA-256 checksum. The debug APK is for development. For a signed release, follow [BUILDING.md](BUILDING.md); credentials stay outside the repository.

## Download the GitHub build

1. Open the repository’s **Actions** tab.
2. Select **Android**, then the latest successful run for this branch.
3. Under **Artifacts**, download **solar-time-debug-apk** and unzip it.
4. Install `app-debug.apk` using `adb install -r` or Android Studio’s device tools.

The workflow also runs the native UI tests on an API 35 emulator and uploads test reports and screenshots. If it fails, open the failed step to read the error. You must be signed in to GitHub to download artifacts from this private repository.

Build and test results are recorded in [VALIDATION.md](VALIDATION.md).

## Common setup problems

- **The emulator shows an older app:** stop it, then choose **Cold Boot Now** from its Device Manager menu. A Quick Boot snapshot can restore an older installation. Build this branch and run the app again, or install the newly built APK with `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk` from the `android` folder. Replace `SERIAL` with the intended device from `adb devices`. Check **Preferences → About solar time** for version **1.0.1**. Do not use Wipe Data to update: it removes saved places and preferences. An in-place update with the same signing key preserves them. If a widget is missing, add it again from **Preferences → Widget & lock screen**.
- **SDK location not found:** open the `android` folder in Android Studio and let it create `local.properties`. Do not commit that file.
- **Java/Gradle error:** check that the Gradle JDK is 17 and use this project’s Gradle wrapper.
- **INSTALL_FAILED_UPDATE_INCOMPATIBLE:** an earlier APK used a different debug signing key. Uninstall the old app on the test phone, then install again. Uninstalling clears its saved preferences.
- **No device fix:** check location permission, the phone’s Location setting, and Google Play services. Example and manual coordinates remain available.

## Demo workflows

**1. Find local solar time**

Choose the Chapel Hill example. Show the running solar clock, coordinates, and example label. Open the time-difference explanation and point out the longitude offset, seasonal correction, and today’s Sun path. Tap the location-source chip to change the source or inspect a device fix.

**Sun scene and daily preview (version 0.4)**

Tap the sky on Today. Drag the time slider, or tap Sunrise, Noon, or Sunset. Use the arrows or calendar to choose another date. The badge changes from Live to Preview. Tap **Now** to follow the current time again; Back returns to Today. Preview time never changes the phone clock or comparison clocks. In landscape, the sky stays beside the time controls.

Horizon times use the saved place’s time zone, or the phone’s zone when none is known. The zone is labeled. A polar day/night may have no sunrise or sunset, so those shortcuts are disabled. A DST day can contain 23 or 25 hours; the slider follows elapsed time and shows the offset alongside the civil clock.

**Themes and quick switching (version 0.4)**

In Preferences, tap a theme thumbnail: Classic, Storybook, or Pixel Sky. Appearance (device/light/dark) is separate. Reduce motion makes sky transitions immediate. These choices survive reopening. Tap the place name on Today to select a saved place, return to the Chapel Hill example, request device location, or open Places. Dismissing the sheet changes nothing.

**Storybook theme (current layout)**

Choose **Preferences → Storybook**, then return to Today. The illustrated sky, hills and cabin change with the calculated solar conditions inside the Sun scene. The place switcher, clock, horizon times, Details and Explore day controls remain in the same positions as Classic and Pixel Sky.

Tap **Explore day** or the Sun scene to open the shared preview. Use the slider, Sunrise/Noon/Sunset/Night shortcuts or a date. **Now** resumes live time; Back returns to Today. Rotation keeps the preview selection. All scenery is illustrative.


**Your clocks** opens the existing comparison clocks, which always remain live. Tap a card for its details; use the gear to change clocks. **About the Sun** shows the displayed sky’s elevation, direction, horizon times and daylight. The time-difference link explains the displayed instant against the phone zone. Place/source and coordinates remain visible. Landscape uses two scrolling columns; larger text and short screens can scroll. Reduce motion removes the scene transitions, and there is no continuous animation loop.

**2. Set up clocks and preferences**

Tap the gear on Today. Enable Phone time, UTC, and Home time. Search for Shanghai, select it, and tap **Save clocks**. Scroll to compare the times and dates. Open the bottom **Preferences** tab and change seconds, appearance, or text size. Close and reopen the app to check that those choices remain saved.

Clock settings uses a draft: Cancel and Back discard unfinished changes. Preferences saves immediately. The nonpersonal example selection is remembered. Device and manual coordinates are not persisted; device mode requests a new fix when the app returns, and manual mode asks for coordinates again after a fresh launch.

**3. Compare seasons**

Open **Explore**. Use the date button for a calendar, drag the chart slider, or move one day at a time. The large value is apparent solar time minus mean solar time. Below it, solar noon is shown in the selected civil time zone: phone, place (when known), home, or UTC. A daylight saving change can move that civil time by an hour without an hour-long jump in the seasonal correction. Return to **Today** for the live clock; exploring a date never changes the device clock or active coordinates.

**4. Save and revisit a place**

Open **Places** and search for a city. **Use once** opens its solar clock without storing its coordinates. **Save place** lets you name it and optionally set a civil time zone. You can also add coordinates manually or save the current location. Select **Use place** on a saved card to make it the active location; it will be restored after reopening. Edit and Delete are on the same card.

**5. Arrange and inspect clocks**

Open the gear, choose at least two clocks, and use the up/down controls under **Display order**. Save, then tap a clock card to inspect its full date, named zone, DST status and next clock change. Cancel discards unfinished ordering and selection changes.

**6. Manage preferences and saved data**

Open **Preferences**. Restore default preferences resets clocks and display options while retaining saved places. Clear saved places is a separate confirmed action. About solar time explains the time model and recovery steps.

**World clocks:** in Clock settings, search under **World clocks**, add a city, and save. All comparison clocks share four slots. Remove or switch off a clock to free a slot. Search “Timbuktu” to find its zone, Africa/Bamako.

## Tests

The pure Kotlin `core` module contains calculation and time-zone tests:

```sh
./gradlew :core:test
```

Android tests cover location and clock workflows, saved-place creation/editing/deletion, clock ordering and details, seasonal navigation, world-clock limits, preference restoration, Save/Cancel, invalid inputs, and landscape with larger text. They also cover daily time scrubbing, date changes, Now, theme persistence and quick place switching. Storybook tests cover the shared preview, rotation, clock details, place switching and disabled horizon shortcuts for polar winter. Experience tests cover separate Saved/Search views, default-place restoration, three-theme home controls and seasonal comparisons in both hemispheres. Storage tests check malformed records, the saved-place limit, clearing the active place, and migration from preferences without theme keys. Start an emulator or connect a test device, then run:

```sh
./gradlew :app:connectedDebugAndroidTest
```

The UI tests reset the app’s stored preferences before each test. Use an emulator or a device reserved for testing.

Before the class demo, check these on the actual phone:

- Allow precise location, then repeat with approximate access.
- Deny access and recover through App settings.
- Turn device Location off and back on.
- Background and reopen the app; confirm location updates resume.
- Try manual or example coordinates in airplane mode.
- Check readable text at 130% system font size and in landscape.
- Move or simulate a new position; confirm the displayed coordinates match the calculation.

## Files

- `app/`: Compose screens, ViewModel, DataStore, and device location.
- `core/`: solar calculations and clock models without Android dependencies.
- `gradle/wrapper/`: pinned Gradle wrapper.
- `../.github/workflows/android.yml`: build, lint, tests, and APK upload.

## Data and calculation notes

Device fixes and one-time manual/city coordinates are kept in memory. Coordinates are stored locally only when you explicitly save a place. Saved places can be edited, deleted individually, or cleared in Preferences. No location history is automatically recorded, and there is no app backend. Android backups are disabled. Google Play services and the operating system may use their own positioning services.

The app reads the device’s UTC instant and uses [NOAA’s approximate solar equations](https://gml.noaa.gov/grad/solcalc/solareqns.PDF). The device clock must be set correctly. Civil clocks use Android’s named time-zone rules; the local clock follows the phone’s selected zone, even when example or manual coordinates are elsewhere.

The Sun scene plots estimated geometric elevation through a civil day. Sunrise/sunset use a solar-center elevation of −0.833° for standard refraction and disk size. The landscape is decorative; the view is not a compass, weather report, or terrain model. All calculations run locally. The core tests include an independent NREL reference position with a 0.6° tolerance for the simpler NOAA model, plus horizon, polar, hemisphere, date-line and DST cases. This is not a global accuracy certification. Lock-screen widgets, cloud sync, Moon/planet views, and Play Store release signing are not included in this version.

## Design and scope

See [DESIGN.md](DESIGN.md) for screen responsibilities, state rules, and the remaining device checks. This is a native Android app, not a WebView wrapper. The debug APK is suitable for team testing. Physical-phone GPS checks and release signing are still required before a production release.
