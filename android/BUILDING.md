# Build and update Solar Time 1.0.1

This handoff contains the Android app and its tests. Open the **android** folder, not the outer ZIP folder. The release is version **1.0.1**, version code **15**, application ID **com.zoneofyourown.solar**.

## Tools

- JDK 17. The handoff was built with Temurin 17.0.21+9 on macOS.
- Android SDK Platform 36, Build-Tools 35.0.0, and Platform-Tools.
- The included Gradle wrapper: 8.13. Android Gradle Plugin: 8.13.2. Kotlin: 2.2.21.
- An Android 8.0 / API 26 or newer phone. Automated device checks use Android 15 / API 35, Google APIs, ARM64.

Install Android Studio from https://developer.android.com/studio. In SDK Manager, install the SDK components above. Open this folder, set the Gradle JDK to 17, and allow Gradle sync to finish. Keep the pinned versions for the first build. The first sync downloads dependencies and needs internet. Android Studio writes your SDK path to local.properties; do not share that file.

## Run the tests and a development build

In Android Studio's Terminal, from the android folder:

```sh
./gradlew :core:test :app:assembleDebug :app:lintDebug
```

On Windows PowerShell, use `./gradlew.bat` instead of `./gradlew`. If macOS/Linux says permission denied, run `chmod +x gradlew`.

The core tests cover solar calculations, horizon events, solstices, places, clocks and widget calculations. Reports are in `core/build/reports/tests/test/index.html`. The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

For device and UI tests, start a **separate disposable emulator without the signed release installed** in Device Manager, then run:

```sh
./gradlew :app:connectedDebugAndroidTest
```

Unlock the emulator before starting. A lock screen can prevent Compose from creating a visible UI hierarchy.

These tests reset app preferences and saved places. Do not run them on John's phone. Disconnect other devices to avoid testing the wrong one. The report is in `app/build/reports/androidTests/connected/debug/index.html`.

## Build an APK for John

Keep the release keystore and passwords out of this source folder. Download **SolarTime-release.keystore** from the restricted Signing key folder. The alias is **solartime-release**. Obtain the passwords from John; they are intentionally absent from the ZIP and Drive.

### Android Studio

1. Choose **Build → Generate Signed App Bundle or APK → APK**.
2. Select the app module and the existing release keystore. Enter the alias and passwords privately. Do not create another key for an update.
3. Choose the **release** variant and finish. Android Studio shows the output location.
4. Verify the signature and install on a test device before distributing it.

### Terminal alternative

Create a local file **outside the repository**, for example `~/SolarTime-private/release-signing.properties`, with these four properties. Replace the placeholders locally; never upload this file.

```properties
storeFile=/absolute/path/to/SolarTime-release.keystore
storePassword=YOUR_PRIVATE_KEYSTORE_PASSWORD
keyAlias=solartime-release
keyPassword=YOUR_PRIVATE_KEY_PASSWORD
```

On Windows, use forward slashes in the path, for example `C:/SolarTime-private/SolarTime-release.keystore`. On macOS/Linux, restrict the file with `chmod 600`.

Point Gradle to the file and build:

```sh
export SOLAR_SIGNING_PROPERTIES="$HOME/SolarTime-private/release-signing.properties"
./gradlew :core:test :app:lintRelease :app:assembleRelease
```

Windows PowerShell:

```powershell
$env:SOLAR_SIGNING_PROPERTIES = "$env:USERPROFILE/SolarTime-private/release-signing.properties"
./gradlew.bat :core:test :app:lintRelease :app:assembleRelease
```

The signed output is **app/build/outputs/apk/release/app-release.apk**. Without signing credentials, Gradle can produce an unsigned release; do not distribute that file. The source contains no private credentials and does not need them to build a debug APK.

Use the SDK Build-Tools `apksigner` executable to check the final file:

```sh
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Expected release certificate SHA-256:

```text
9bfb8e7e688a8ab1f27630e7646b9929dc68010dbe5f8055627a1fa55b233521
```

If apksigner is not on PATH, run it from your SDK's `build-tools/35.0.0` folder (apksigner.bat on Windows).

## Install or update

For a **first release installation**, record any saved places in an older debug/test build before uninstalling it. A debug build has a different signing certificate; it cannot be updated in place by this release. Uninstalling deletes its local data.

For **future release updates**, keep the application ID and signing key unchanged. Increase `versionCode` above 15 in `app/build.gradle.kts` and choose a new `versionName`, such as 1.0.2. Also update the version label in HelpScreen.kt. Test the update without uninstalling:

```sh
adb devices
adb -s DEVICE_SERIAL install -r app/build/outputs/apk/release/app-release.apk
```

Replace DEVICE_SERIAL with the intended device from adb devices. Enable USB debugging and accept the device prompt first. Check that saved places, the default place, themes and clocks survive. The December 4, 2026 release check installed signed 1.0.1 over signed 1.0.0 on an Android 15 / API 35 emulator. The saved/default Sitterson Hall place, UTC clock, Storybook theme and visible preferences were retained. Repeat this check for every later update.

## Verify the download

In the APK folder, compare SHA-256 with the supplied checksum text file:

```sh
shasum -a 256 SolarTime-1.0.1.apk
```

Linux: `sha256sum SolarTime-1.0.1.apk`. Windows PowerShell: `Get-FileHash .\SolarTime-1.0.1.apk -Algorithm SHA256`.

## Troubleshooting

- SDK location not found: open the android folder in Android Studio and sync, or set ANDROID_HOME to your SDK.
- Java version error: select JDK 17 and run the included wrapper.
- Dependency download failure: check internet access; do not add --offline on the first build.
- INSTALL_FAILED_UPDATE_INCOMPATIBLE: certificates differ. Keep the correct release key; do not uninstall a user's app without first recording its data.
- Place search unavailable: Photon and TimeAPI need internet. Saved places, manual coordinates and the offline city directory still work.
- An old emulator view: cold boot the emulator and verify the installed version under Preferences → About solar time. Do not wipe data merely to update.

Official references: [Android signing](https://developer.android.com/studio/publish/app-signing) and [command-line builds](https://developer.android.com/build/building-cmdline).
