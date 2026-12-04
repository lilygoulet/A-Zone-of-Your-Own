# Solar Time 1.0.1 release record

Prepared December 4, 2026. This is a tested maintenance release based on Shang Peng's `fix/local-time-zone` commit `7ae1f3b`. It does not record client acceptance on a physical phone.

## Changes

- Device location uses the phone's configured time zone and labels its civil clock Local time.
- Saving device coordinates as a default or widget place also saves the phone's time zone.
- The default/fallback Home time zone is America/New_York. An existing valid Home zone preference is kept.
- The About screen and build instructions now identify version 1.0.1.

Device location does not independently determine a geographic time zone: it uses the phone setting. Check automatic time zone in Android when travelling. Search results continue to use their detected place zone.

## Release identity

- Application ID: `com.zoneofyourown.solar`.
- Version name: **1.0.1**; version code: **15**.
- Minimum: Android 8.0 / API 26. Compile and target SDK: 36.
- Signed, minified release; same signing certificate as 1.0.0.
- Distributed file: `SolarTime-1.0.1.apk`, 2,296,235 bytes.

APK SHA-256:

```text
75e139fffa945a160bcbadf3d6054cd235e9bd063ad4d2fc64852405f769953d
```

Signing certificate SHA-256:

```text
9bfb8e7e688a8ab1f27630e7646b9929dc68010dbe5f8055627a1fa55b233521
```

## Verification

Build environment: macOS, Temurin JDK 17.0.21+9, Gradle 8.13, Android Gradle Plugin 8.13.2, Kotlin 2.2.21, SDK 36, Build-Tools 35.0.0.

| Check | Result |
| --- | --- |
| `:core:test` | 37 passed, 0 failed |
| `:app:lintRelease` | 0 errors, 17 warnings, 2 hints; dependency/tool updates and existing code/resource recommendations remain |
| `:app:assembleRelease`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest` | Successful |
| `:app:connectedDebugAndroidTest` on a separate Android 15 / API 35 Google APIs ARM64 emulator | 54 passed, 0 failed, 0 skipped |
| APK metadata and `apksigner verify` | Correct package, 1.0.1 / 15 and matching release certificate; v2 signature verified |
| Signed release update using `adb install -r` over 1.0.0 on API 35 | Installed successfully; saved/default Sitterson Hall place, UTC comparison clock, Storybook theme and visible preference selections retained |

The automated UI suite tests the debug variant. The upgrade-retention check uses the actual signed release APK. These results do not establish physical Moto G compatibility, battery life, long-duration reliability or client acceptance; those checks still require the team and client. See [BUILDING.md](BUILDING.md) for repeatable build, test and installation commands.

## Installation and handoff

Install over release 1.0.0 without uninstalling to retain local data. An old debug/test build has a different certificate and cannot be updated in place by this release. Record its saved places and preferences before uninstalling it.

The `v1.0.1` tag and source ZIP identify this release. Release signing credentials remain outside the repository and source ZIP. The previous 1.0.0 artifacts are retained for reference. The four existing tutorial videos were recorded with 1.0.0; their main workflows remain applicable.

Sun position and horizon events are estimates. Online place search and zone lookup require their external services; saved places and solar calculations work offline. Android can delay widget and notification refreshes.
