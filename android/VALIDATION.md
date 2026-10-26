# Validation

## Version 0.2 — October 26, 2026

Current changes add world clocks, seasonal exploration, responsive comparison cards, an awake preference, and a native location fallback. The new build and test results will be recorded here after CI finishes. The October 15 results below apply only to the previous version.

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
