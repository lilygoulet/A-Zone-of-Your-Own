# Validation

## Version 0.3 — October 27, 2026

The version 0.3 debug build passed the following checks locally on an Android 15 / API 35 Google APIs ARM64 emulator:

- 23 core tests: passed; no failures or skipped tests.
- 14 Android tests (12 UI workflows and 2 storage tests): passed; no failures or skipped tests.
- Debug APK and UI-test APK: built successfully with JDK 17 and the pinned Gradle wrapper.
- Android lint: 0 errors, 16 warnings, 1 hint. Dependency, resource, compatibility and style warnings remain.
- Thirteen emulator screenshots reviewed, including Today, Places, clock details, Explore, Preferences, confirmation dialogs and larger-text landscape layout.

The added checks cover creating, editing, selecting, restoring and deleting saved places; invalid inputs; clock ordering and details; seasonal date retention; a simulated denied-location replacement; preference reset without losing places; clearing saved places; malformed stored records; and the 20-place storage limit. The earlier workflows remain covered.

Testing found that success snackbars could cover tappable content. Those unnecessary messages were removed, and the complete test suite passed again after the fix and final theme adjustments.

Commands run from `android`, with a dedicated test emulator selected through `ANDROID_SERIAL`:

```sh
./gradlew :core:test :app:assembleDebug :app:lintDebug :app:connectedDebugAndroidTest \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

The local test results do not verify a physical GPS fix, actual permission-dialog behavior on every phone, the LocationManager fallback on a phone without Play services, or production release signing. The physical-device checklist below still applies. GitHub Actions runs separately; check its result before using an Actions artifact.

## Version 0.2 — October 26, 2026

[Android run #14](https://github.com/lilygoulet/A-Zone-of-Your-Own/actions/runs/40379408733) passed for app commit `73d4163` on October 26, 2026:

- 17 core tests: passed; no failures or ignored tests.
- 6 Compose UI tests on Android 15 / API 35: passed; no failures or skipped tests.
- Debug APK and UI-test APK: built successfully.
- Android lint: 0 errors, 17 warnings, 1 hint. Warnings concern newer dependencies/target SDK, backup-attribute compatibility, icon resources, and Kotlin style.
- Emulator screenshots reviewed for the main clock, seasonal chart, comparison clocks, and larger-text landscape layout. Content is scrollable when it exceeds the screen height.

The checks cover example/manual coordinates, Save/Cancel, preference and world-clock restoration, the four-clock limit, seasonal date navigation, and rotation with larger text. They do not prove a real GPS fix or the LocationManager fallback on a physical phone.

Download `solar-time-debug-apk` from the linked run's Artifacts section, unzip it, and install `app-debug.apk`. The source is on `android/native-app`. Later documentation-only commits do not change the tested application code.

Artifact SHA-256 values:

- APK archive: `59bf83140ff8619a2d0479374df3521661df7136f503e0f3bf37839fe669c1bc`
- Reports archive: `5f91001e57e35cce9d6693e59b5d2330f9451a3d90c1b1eecb9912f5adce9ccf`

The October 15 results below apply to the previous version.

## Previous automated checks

[Android run #8](https://github.com/lilygoulet/A-Zone-of-Your-Own/actions/runs/38703622464) passed for commit `acb7e3e` on October 15, 2026:

- 12 core tests: passed, none skipped.
- 3 Compose UI tests on Android 15 / API 35: passed, none skipped.
- Debug APK, test APK, and Android lint: completed. Lint reported no errors; dependency-update and style warnings remain.

These checks cover example/manual coordinates, the calculation explanation, clock Save/Cancel, and saved home-zone, seconds, and appearance choices after activity relaunch. They do not verify a physical GPS fix.

The GitHub **Android** workflow runs the core unit tests, builds the debug APK, runs Android lint, and executes the UI tests on an API 35 emulator. Reports, screenshots, and the APK are attached to the workflow run. Check the run result; the presence of a workflow file alone is not a passing result.

The Compose UI tests can be executed with `./gradlew :app:connectedDebugAndroidTest` on a running emulator or connected test phone.

## Physical-device checks

The repository does not yet contain measured results from the client’s Moto G phone. Before calling the native app ready for handoff, record the phone model, Android version, app commit, and the result of each check below.

| Check | Expected result | Phone result |
|---|---|---|
| Precise permission | Solar time uses the accepted device coordinates | Not recorded |
| Approximate permission | App works; reported accuracy remains visible | Not recorded |
| Permission denied/revoked | Recovery screen; no fake/current location label | Not recorded |
| Location disabled | Useful message and Location settings action | Not recorded |
| Old cached fix | Last-known/stale label and fix age | Not recorded |
| Background/resume | Requests stop in background and resume in foreground | Not recorded |
| Airplane mode, manual/example | Clocks keep updating from device time | Not recorded |
| Move to new longitude | Coordinates and solar calculation update together | Not recorded |
| Reopen app | Clock/display choices restored; no stored device coordinates | Not recorded |
| 130% font / landscape | Required time, labels, and controls remain readable | Not recorded |
| Device time/zone change | Clocks reflect the new values on refresh | Not recorded |

Calculation tolerance, device-clock error, and location uncertainty are separate. The NOAA approximation is not a certified time source.
