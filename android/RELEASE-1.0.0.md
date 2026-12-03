# Solar Time 1.0.0 handoff record

Prepared December 3, 2026. This records work performed in the handoff preparation session; it does not record client acceptance on a physical phone.

## Release identity

- Version name: 1.0.0; version code: 14.
- Application ID: com.zoneofyourown.solar.
- Android minimum: API 26 / Android 8.0. Target and compile SDK: 36.
- Feature baseline: 0.8.1, commit 0d882ff30543b410ff08a0ff4c25b5b7440f9e98.
- Changes for 1.0.0: release version labels, optional external signing configuration, build and handoff documentation. No feature or calculation changes.
- Release is minified and is not debuggable. It uses a new RSA 3072-bit release key, alias solartime-release.

Distributed APK SHA-256:

```text
d65057d512043f396ab46b5947bc0a067094739075b88eae6c0a85abafbb7df0
```

Release certificate SHA-256:

```text
9bfb8e7e688a8ab1f27630e7646b9929dc68010dbe5f8055627a1fa55b233521
```

These are different identifiers: the APK hash identifies this download; the certificate identifies the signing key used for compatible updates.

## Checks performed

| Check | Environment / method | Result |
| --- | --- | --- |
| Clean-source build | Fresh source directory, Temurin JDK 17.0.21+9, Gradle 8.13, AGP 8.13.2, SDK 36, Build-Tools 35.0.0 | Debug and signed release build succeeded |
| Core automated tests | :core:test, rerun in the fresh source directory | 37 passed, 0 failed |
| Android automated tests | :app:connectedDebugAndroidTest; Android 15 / API 35 Google APIs ARM64, separate test emulator | 54 passed, 0 failed |
| Static checks | :app:lintDebug and :app:lintRelease | 0 errors; 6 warnings and 1 hint in each report |
| Release identity and signature | aapt metadata and apksigner verify | 1.0.0 / 14, correct application ID and certificate; v2 signature verified |
| First release installation | Actual Android package installer on API 35 | Installed and opened Chapel Hill example |
| Signed-release place workflow | Photon search for Sitterson Hall Chapel Hill, then TimeAPI lookup | Correct landmark coordinates and America/New_York filled automatically; saved as default |
| Signed-release update retention | Installed the clean-source signed rebuild over the original signed 1.0.0 with adb install -r | Saved/default place, UTC clock selection and Storybook theme retained |

The first device-test attempt was obstructed by the emulator's retained lock screen. After unlocking it, the complete 54-test run passed. There was no app-code change to obtain that result.

The automated UI suite runs the debug variant. Installation, online lookup and update-retention smoke checks use the minified signed release. A clean rebuild is not promised to be byte-for-byte identical; verify its certificate, version and behavior, and generate a new APK checksum for any newly distributed file.

## Still requires team/client verification

- Installation and acceptance on John's Moto G 2022; record the exact Android version.
- The physical-device manual cases and independent reference comparison specified in the team's Test Plan.
- Long-duration battery/reliability checks, if claimed in the final Test Plan.
- John's acceptance decision, repository ownership transfer and receipt of the signing passwords.

Do not mark these completed solely because this package has been uploaded. The source ZIP and the APK are prepared deliverables; the meeting's sign-off remains separate.

## Limits to explain at handoff

Solar calculations depend on the phone's clock and selected coordinates. Horizon events and Sun position are estimates. Online search and automatic zone lookup depend on Photon and TimeAPI; saved places, the city directory and calculations work offline. The outside-app solar clock is approximate to the minute, and Android can delay its correction refresh. The optional lock-screen card is a notification, not a guaranteed lock-screen widget on every phone.

The new release key cannot update an old debug build in place. Record that test build's saved places before uninstalling it. Future release updates should keep the same key and application ID, increase versionCode, and be tested without uninstalling.

Passwords are not in this repository or Google Drive. See [BUILDING.md](BUILDING.md) for setup, testing, signing, verification and update commands.
