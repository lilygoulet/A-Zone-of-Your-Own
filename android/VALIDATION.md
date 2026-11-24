# Validation

## Version 0.8.1 — Storybook Sun visibility (November 24, 2026)

This patch changes the Storybook Sun's size, glow and vertical placement, removes the upper sky overlay, and updates the app version to 0.8.1 (version code 13). It does not change calculations or persistence.

Publication checks used JDK 17.0.21 and the pinned Gradle wrapper and Android SDK:

```sh
./gradlew --offline :core:test :app:assembleDebug :app:lintDebug
```

- The command completed successfully. Gradle reused up-to-date unit-test, APK and lint outputs; this was not a fresh execution of every test.
- The core report contains **37 passing tests**, with no failures, errors or skips. Lint reports **0 errors, 6 warnings and 1 hint**.
- The generated APK metadata identifies version **0.8.1**, version code **13**.
- Android instrumentation tests were not rerun for this visual patch; the 0.8.0 results below remain the most recent full workflow coverage.

The local build log is `android-runtime/logs/github-upload-2026-11-24.log` outside the repository. GitHub Actions results are separate from these local checks.

## Version 0.8.0 — places, home and seasonal comparisons (November 18, 2026)

Publication follow-up: removed the Storybook scene caption “Illustrated sky”. APK build and lint passed again after this text-only change; calculation and interaction tests were not repeated.

Environment: Android 15 / API 35 Google APIs ARM64 emulator (`Solar_Time_Website_Test`, emulator-5584), JDK 17.0.21, pinned Gradle wrapper and existing debug signing key. Tests ran only on the disposable emulator.

- **37 core tests passed**, including approximate 2026 solstice instants against the USNO table (15-minute tolerance), local solstice dates, southern-hemisphere seasons, daylight/elevation comparisons and polar winter.
- **54 Android test cases verified:** the complete run passed 53; the remaining Preferences reset test clicked beneath a temporary save-confirmation snackbar. The test now dismisses that snackbar before continuing and passed on its targeted rerun. No runtime workaround was added for this test. The complete-suite log and targeted report are archived separately.
- Android coverage includes Saved/Search isolation, compact-row menus, editing/deleting, saving a search result as default, default restoration after activity relaunch, three-theme home control visibility, details sheets, season shortcuts in both hemispheres, existing date/clock/preview flows, persistence, provider errors, widgets and notifications.
- APK build and final lint passed: **0 errors, 6 existing warnings, 1 hint**. After the test run, Kotlin indentation and the comparison table's exact half-degree equator boundary label were corrected; APK build and lint were repeated. No calculation, storage or navigation logic changed after those tests.
- A real process check on the test emulator saved Chapel Hill as default, temporarily selected Tokyo, force-stopped the app and reopened it. Chapel Hill restored automatically, with coordinates and local zone intact.
- The user's emulator (emulator-5582) was updated in place. Pixel Sky, four existing saved places, widget configuration and notification preference were retained. Screenshot review covered the home screen, saved list and both solstice comparisons. Chapel Hill's app estimates were 14h 36m / 77.5° in June and 9h 43m / 30.7° in December; these are observed outputs, not independent accuracy benchmarks.

To repeat the automated checks from `android` with an Android 15 test emulator running:

```sh
ANDROID_SERIAL=emulator-5584 ./gradlew --offline :core:test :app:assembleDebug :app:connectedDebugAndroidTest :app:lintDebug -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

The tests clear preferences. Use a dedicated emulator, not a personal installation. Omit `--offline` on a fresh development setup until dependencies have been downloaded. Set `JAVA_HOME`, `ANDROID_HOME` and the intended test serial for your machine.

Manual checks:

1. Save at least two places. In Places → Search, type Tokyo, then switch to Saved. Both saved places remain visible; their overflow menus contain default, edit and delete actions. Tap a row to switch location.
2. On Today, verify the place, solar/local clocks, Sun scene and horizon times. Open Details for coordinates and calculation. Repeat in Classic, Storybook and Pixel Sky: the same controls remain in the same positions.
3. Open Explore for Chapel Hill. Compare Today, Summer solstice and Winter solstice; summer has longer daylight and greater peak elevation. Repeat for Sydney: summer uses December and winter June. Scroll below the comparison for the daylight-versus-clock-correction explanation.
4. Use Save & set default on a place. Select another place using Use once, terminate the app process and reopen it. The default returns; a temporary selection never changes the default. Remove the default through the saved-place menu when this startup behavior is unwanted.

Artifacts are in `output/android-v0.8.0`. Physical Moto G acceptance, long-duration battery behavior and global search/time-zone provider coverage remain pending. Solstice dates, Sun heights and horizon times are approximate; terrain and weather are not modeled.

## Version 0.7.1 — compact themed widgets (November 18, 2026)

Built with the existing JDK 17 / Gradle wrapper / Android SDK and debug signing key. Targeted verification used the separate Android 15 / API 35 Google APIs ARM64 emulator (`Solar_Time_Website_Test`, emulator-5584).

- All **10 widget and UI tests passed** (`GlanceViewsTest`, `GlanceWorkflowTest`). They cover native RemoteViews inflation for three themes, both appearances, matched system appearance, typeface selection, readable text contrast, independent solar/civil clocks, compact layouts at standard and 1.3 system font scale, and the shallow layout at 150 dp width. Existing notification privacy, widget navigation, polar-night and configuration workflows still pass.
- APK build and lint passed with **0 errors**. Six warnings remain (five pre-existing warnings plus one redundant layout-container warning); see the archived report for exact locations.
- In the user’s API 35 emulator, the existing widget updated in place after selecting Classic, Storybook and Pixel Sky. The actual launcher widget was resized from three rows to two, with both clocks and dated events visible. The original Classic theme was restored afterward; saved places and the enabled notification were retained.
- Launcher allocation is controlled by Android. Existing widgets retain their grid size after an app update; long-press and resize to use the smaller card. The native pin preview confirmed 4 × 2 cells for new widgets. Host layouts may round dimensions differently. Physical Moto G and other launchers remain unverified.

Logs, native screenshots, test reports and the APK are in `output/android-v0.7.1` in the local project workspace. Run the same targeted Gradle command shown in the 0.7.0 section below; use a disposable test device because workflow tests reset preferences.


## Version 0.7.0 — November 18, 2026

The home comparison, native widget and optional lock-screen notification were validated on the dedicated Android 15 / API 35 Google APIs ARM64 emulator, using JDK 17 and the pinned Gradle wrapper.

- All 34 core tests passed, including minute-offset rounding across seasons/longitudes and solar-time continuity through DST.
- All 44 Android tests passed in the full run. Coverage includes local-time comparison in Classic, Storybook and Pixel Sky; separate Phone time labeling; cold widget-intent navigation; notification enable/name/hide; widget and notification RemoteViews inflation; polar-night and empty states; and clearing widget/card state when a saved place is removed.
- After extracting Android resources and adjusting responsive widget sizing/pin previews, the 6 affected widget/UI tests passed again. The final icon-only adjustment was followed by another successful APK build and lint check. Lint has 0 errors and 5 existing warnings.
- The initial full run found two test issues: ActivityScenario stopped tracking lifecycle events after the app correctly replaced its launch Intent; and a pre-existing test clicked a scrolled-off explanation control after the new row changed its position. The harness restores its original Intent identity after asserting the notification navigation, and the explanation test scrolls to its control. The subsequent full suite passed.

Manual system-host checks used public sample places. Android’s pin confirmation added the actual widget to the Pixel launcher. Its responsive large layout showed Paris solar/local clocks and date-labeled sunrise/sunset; tapping the widget opened Paris in Today. The optional silent notification appeared in the drawer and on the swipe lock screen when Android’s silent-notification setting was enabled. Its collapsed view hid the place name. After killing the test app process with its debug UID, `pidof` confirmed it was absent; the lock-screen solar clock advanced from 15:33 to 15:34, and tapping it started the app at Paris. Revoking POST_NOTIFICATIONS removed the card; the app showed the blocked-notification explanation and settings link. The final pin preview showed Paris and its local clocks. No direct lock-screen widget host is present on this emulator, so that host cannot be claimed tested.

Full check (run only on a dedicated test emulator; tests clear app preferences):

```sh
ANDROID_SERIAL=emulator-5584 ./gradlew --offline :core:test :app:assembleDebug :app:lintDebug :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

Affected UI/layout follow-up:

```sh
ANDROID_SERIAL=emulator-5584 ./gradlew --offline :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.zoneofyourown.solar.GlanceViewsTest,com.zoneofyourown.solar.GlanceWorkflowTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

The full-run log, final targeted reports, APK and screenshots are kept in the local workspace under `output/android-v0.7.0`. The project specification names a Moto G 2022, but its exact installed Android version is unrecorded. Physical Moto G display/notification behavior, secure PIN/biometric unlock, direct lock-screen widget hosts, and prolonged OEM battery management still require device checks. Periodic refresh is inexact and cannot be promised during idle or force-stop. Solar widget/card time is deliberately approximate; the app remains the reference for its second display.

## Version 0.6.1 — November 18, 2026

Automatic local time-zone lookup was checked on the dedicated Android 15 / API 35 Google APIs ARM64 emulator with JDK 17 and the pinned Gradle wrapper.

- 32 core tests passed; 36 Android tests passed. There were no failures or skips.
- Coverage includes automatic zone assignment on Use place and Save & use, displayed Paris sunrise/sunset times, saved-place restoration, failed lookup and retry without replacing the current place, cancelling a lookup before selecting another place, invalid provider responses, date-specific Paris DST offsets, Tokyo local dates and a quarter-hour offset.
- The APK built successfully. Lint reported 0 errors and 5 warnings. After the test run, Help text was updated to describe TimeAPI/privacy and the APK and lint checks were run again; runtime logic did not change.
- A real Android search for Eiffel Tower Paris resolved Europe/Paris without manual entry. The screen showed local sunrise 08:03, solar noon 12:36 and sunset 17:08 on November 18, 2026. These are observed app estimates, not independent astronomical reference values.
- The real Save dialog automatically filled Europe/Paris. After saving, enabling airplane mode on the test emulator and restarting the process, the app restored the saved coordinates, time zone and horizon times. Airplane mode was then disabled.
- Host-side live provider checks returned America/New_York for Chapel Hill, Asia/Shanghai for Hangzhou, Asia/Tokyo for Tokyo, Asia/Kathmandu for Kathmandu and Pacific/Kiritimati for Kiritimati. These samples do not establish exhaustive global boundary accuracy or uptime.

The network UI tests inject search and time-zone clients, so automated regression tests do not depend on public-service availability. Re-run the command in the 0.6.0 section on a disposable test emulator. The new tests are `PlaceTimeZoneTest`, additions to `PlaceSearchWorkflowTest`, and additions to `SunPositionTest`.

Build, reports and live screenshots are in `output/android-v0.6.1` in the local workspace. This feature automatically resolves selected online search results; existing manual/device coordinates and older saved places without a zone still use the labeled phone zone. Physical-phone acceptance and worldwide timezone-boundary validation remain pending.

## Version 0.6.0 — November 18, 2026

Global place search was checked on the dedicated Android 15 / API 35 Google APIs ARM64 emulator using JDK 17 and the pinned Gradle wrapper.

- 30 core tests passed, with no failures or skipped tests.
- 31 Android tests passed, with no failures or skipped tests. This includes all 23 previous tests and 8 new parser, search workflow and storage tests.
- The debug APK built successfully. Android lint reported 0 errors and 5 warnings concerning backup compatibility, SDK checks, unused resources, the launcher icon and Kotlin style.
- New checks cover GeoJSON longitude/latitude order, Chinese address text, zero coordinates, malformed records, duplicate map IDs, identical names in different regions, explicit submission, cancellation of obsolete requests, error/retry/empty states, offline directory fallback, save-and-select atomicity and restoration after restart.

The deterministic UI tests inject a controlled search client. A separate live check used the real Android Places screen and Photon HTTPS endpoint to search for Eiffel Tower Paris, verified the returned coordinates, saved the result with Europe/Paris, and confirmed restoration after a process restart. Host-side endpoint probes also returned Hangzhou for 杭州 and Rovaniemi in Finland. A house-number query for 350 Fifth Avenue returned other nearby/name-related places, so exact-address coverage must be assessed from the results and cannot be guaranteed.

Full check from `android`, with the dedicated test emulator selected:

```sh
ANDROID_SERIAL=emulator-5584 ./gradlew --offline :core:test :app:assembleDebug :app:lintDebug :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
```

The final rerun followed a correction to a UI test assertion that needed to include the text field’s label semantics. That rerun included the complete Android suite, final APK build and lint. Tests reset preferences and must run on a dedicated test device. Do not use a personal installation for this command.

The APK, reports and live-search screenshots are in `output/android-v0.6.0` in the team’s local project workspace. Photon availability, exhaustive world coverage and physical-phone operation remain outside these recorded checks. Civil time zones are chosen in the saved-place form, because the search service provides only coordinates. Existing physical-device acceptance checks below still apply.

## Version 0.5.2 — November 2, 2026

Pixel Sky now uses grid-drawn scenery, stepped panels and accessible pixel clocks. On the dedicated Android 15 / API 35 Google APIs ARM64 emulator, all 23 Android tests passed. After a final visual adjustment to the path and below-horizon marker, the four affected Sun workflow tests passed again. The final APK built successfully; lint reported 0 errors and 8 existing warnings.

Screenshot review covered Pixel Sky's live night home, daytime and night previews, theme picker and larger-text landscape. The daily preview tests now use Pixel Sky and verify the canvas clocks expose the expected times through semantics; theme switching, preference restoration and the previous Storybook workflows remain covered. Calculation logic was not changed and the core unit suite was not rerun for this visual update. Physical-phone checks remain pending.

## Version 0.5.1 — November 2, 2026

The Storybook layout update passed its four existing workflow tests on the dedicated Android 15 / API 35 Google APIs ARM64 emulator. The checks cover live/preview transitions, date changes, place switching, clock details, polar dates and larger-text landscape. Screenshot review covered the live night home, noon, sunrise, sunset, night preview and landscape. Coordinates are now inside the location button; the test queries its unmerged text node. The full place-zone assertion follows the Sun details sheet.

The final debug APK built successfully and lint reported 0 errors and 8 existing warnings. Only the affected Storybook suite was rerun; the complete 0.5 suite result below applies to the preceding build. This update does not change calculation or storage logic. Physical-phone checks remain pending.

## Version 0.5 — November 2, 2026

Storybook now has an immersive home with an inline daily preview. Local checks used the same Android 15 / API 35 Google APIs ARM64 test emulator, JDK 17, pinned Gradle wrapper and debug signing key as version 0.4.

- All 30 core calculation/time-zone tests passed.
- All 23 Android tests passed: 20 UI workflows and 3 storage tests, with no failures or skipped tests.
- The final Storybook spacing adjustment was followed by a targeted rerun of its four workflow tests, another APK build and lint check.
- Android lint: 0 errors, 8 existing warnings.
- Emulator screenshots were inspected for live home, sunrise, noon, sunset, night, Sun details, larger-text landscape, and a polar-winter preview.

The new tests cover opening inline preview, scrubbing, all event shortcuts, date selection through the calendar, retaining preview across activity recreation/rotation, Now and Today returning to live time, clearing preview on place change, live comparison-clock details, the calculation sheet, and unavailable sunrise/sunset buttons at the North Pole on December 21, 2026. Larger-text landscape checks keep the date, clock and slider usable.

The complete command is the same as version 0.3 below, with `--offline`. The targeted check adds `-Pandroid.testInstrumentationRunnerArguments.class=com.zoneofyourown.solar.StorybookWorkflowTest`. Test preferences are reset; use a dedicated emulator. These are local results, not GitHub Actions results. Physical-phone performance, GPS and battery measurements remain pending.

## Version 0.4 — November 2, 2026

The Sun scene, daily preview, three visual themes and quick place switcher were checked locally on Android 15 / API 35, Google APIs ARM64, in the dedicated `Solar_Time_Website_Test` emulator. Builds used JDK 17, the pinned Gradle wrapper and the existing local debug signing key.

- 30 core tests passed, with no failures or skipped tests.
- 19 Android tests passed: 16 UI workflows and 3 storage tests, including all existing workflows.
- After the final landscape layout adjustment, the four affected Sun workflow tests passed again; the APK build and lint were also repeated successfully.
- Android lint: 0 errors and 8 warnings. Remaining warnings concern dependencies, backup compatibility, icon resources and Kotlin style.
- Ten screenshots reviewed: the three Today themes, three theme-picker states, quick switching, noon/night preview and landscape with larger text.

New core checks cover an independent NREL reference position (0.6° tolerance for the approximate model), Chapel Hill summer/winter horizon events, polar day/night, opposite hemispheres, 23/25-hour DST days, the date line, poles and leap day. Android checks cover time scrubbing, noon/sunset shortcuts, date changes, returning to Now, rotation, theme/reduced-motion persistence, saved-place switching and old-preference migration.

The complete check used the command shown for version 0.3 below, with `--offline`. The targeted rerun added `-Pandroid.testInstrumentationRunnerArguments.class=com.zoneofyourown.solar.SunWorkflowTest`. Use a dedicated test device: these suites reset app preferences.

These are local results, not a GitHub Actions result. Sunrise and sunset are estimates that omit terrain and actual atmospheric conditions. Physical GPS, power consumption and client acceptance remain unverified; the physical-device checklist still applies.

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
