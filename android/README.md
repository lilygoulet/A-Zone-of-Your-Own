# Android app

Native Kotlin app for **A Zone of Your Own**. The UI uses Jetpack Compose. Clock choices and display preferences are saved with DataStore. Device location uses Google’s Fused Location Provider, with Android LocationManager as a fallback on phones without working Play services.

## What works

- Live local solar time in 24-hour format, with the coordinates used in the calculation.
- Device location, the Chapel Hill example, manual coordinates, and an offline directory of city centers.
- Saved places with names, coordinates, optional time zones, editing, deletion, and restoration after reopening.
- Approximate or precise location permission, retry, cancellation, and links to system settings.
- Current, cached, and stale location labels. Active requests stop when the app goes into the background.
- Up to four comparison clocks: local time, UTC, home time, mean solar time, or searchable world time zones. Home and world clocks use date-specific DST rules.
- Clock settings with Save/Cancel and display ordering. Tap a comparison clock for its full date, DST status, and next clock change.
- Separate Preferences for seconds, appearance, text size, keeping Today awake, and clearing saved places.
- Explore: select a date, move through an annual correction chart, and compare solar noon across seasons using phone, place, home, or UTC time.
- In-app help covering the calculation, privacy, offline use, accuracy, and location recovery.
- Phone, landscape, and larger-text layouts with a bounded content width on larger screens.
- Approximate next solar noon and an explanation of the seasonal correction.

Android 8.0 (API 26) or newer is required. On phones without Play services, device location uses the available Android network/GPS providers. A GPS-only phone may need precise permission. Example and manual coordinates work offline. No account, backend, API key, or paid service is needed.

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

The wrapper downloads the pinned Gradle version and checks its SHA-256 checksum. The debug APK is for development; release signing has not been configured.

## Download the GitHub build

1. Open the repository’s **Actions** tab.
2. Select **Android**, then the latest successful run for this branch.
3. Under **Artifacts**, download **solar-time-debug-apk** and unzip it.
4. Install `app-debug.apk` using `adb install -r` or Android Studio’s device tools.

The workflow also runs the native UI tests on an API 35 emulator and uploads test reports and screenshots. If it fails, open the failed step to read the error. You must be signed in to GitHub to download artifacts from this private repository.

Build and test results are recorded in [VALIDATION.md](VALIDATION.md).

## Common setup problems

- **SDK location not found:** open the `android` folder in Android Studio and let it create `local.properties`. Do not commit that file.
- **Java/Gradle error:** check that the Gradle JDK is 17 and use this project’s Gradle wrapper.
- **INSTALL_FAILED_UPDATE_INCOMPATIBLE:** an earlier APK used a different debug signing key. Uninstall the old app on the test phone, then install again. Uninstalling clears its saved preferences.
- **No device fix:** check location permission, the phone’s Location setting, and Google Play services. Example and manual coordinates remain available.

## Demo workflows

**1. Find local solar time**

Choose the Chapel Hill example. Show the running solar clock, coordinates, and example label. Open the time-difference explanation and point out the longitude offset, seasonal correction, and next solar noon. Tap the location-source chip to change the source or inspect a device fix.

**2. Set up clocks and preferences**

Tap the gear on Today. Enable Local time, UTC, and Home time. Search for Shanghai, select it, and tap **Save clocks**. Scroll to compare the times and dates. Open the bottom **Preferences** tab and change seconds, appearance, or text size. Close and reopen the app to check that those choices remain saved.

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

Android tests cover location and clock workflows, saved-place creation/editing/deletion, clock ordering and details, seasonal navigation, world-clock limits, preference restoration, Save/Cancel, invalid inputs, and landscape with larger text. Storage tests also check malformed records, the saved-place limit, and clearing the active place. Start an emulator or connect a test device, then run:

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

The solar-hour track represents clock hours. It does not predict sunrise, sunset, or the Sun’s altitude. Lock-screen widgets, cloud sync, Moon/planet views, and Play Store release signing are not included in this version.

## Design and scope

See [DESIGN.md](DESIGN.md) for screen responsibilities, state rules, and the remaining device checks. This is a native Android app, not a WebView wrapper. The debug APK is suitable for team testing. Physical-phone GPS checks and release signing are still required before a production release.
