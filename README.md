# A Zone of Your Own

Native Android solar clock for UNC COMP 523. The app shows time from the Sun at a selected location, alongside civil time, sunrise and sunset.

## Android 1.0.0

The 1.0.0 handoff release uses the tested 0.8.1 feature set, with a dedicated release signing key. Open the **android** folder and follow [BUILDING.md](android/BUILDING.md) to run, test, sign or update it.

- **Today:** solar and local clocks, Sun scene and horizon times. Coordinates and calculation details are in Details. Classic, Storybook and Pixel Sky use the same controls.
- **Places:** worldwide place search with automatic coordinates and local time-zone lookup, plus an offline city directory. Saved places have a separate compact list. Save & set default restores a place when the app starts; temporary selections do not change it.
- **Explore:** compare today, summer solstice and winter solstice, including daylight duration and peak Sun height. Open the annual clock-correction chart for the equation of time.
- **Daily preview:** scrub through a date or jump to sunrise, noon, sunset and night.
- **Preferences:** themes, display settings, a home-screen widget and an optional lock-screen notification. The Today gear configures up to four comparison clocks.

Calculations and saved settings stay on the phone. Online search sends a query to Photon; selecting a result sends its coordinates to TimeAPI for the local zone. Saved places and calculations work offline. There is no app account or backend.

## Get the app

The signed 1.0.0 APK and its checksum are in the client handoff folder under **2 App (APK)**. The [Android App page](https://tarheels.live/zoneofyourown/android-app/) contains project walkthroughs and may still link an older test build. Android 8.0 or newer is required.

For source code, use the `android/native-app` branch and open its **android** folder in Android Studio. Follow the [setup guide](android/README.md) for JDK 17, Android SDK and Gradle setup. The [design notes](android/DESIGN.md) and [validation record](android/VALIDATION.md) describe the implementation and checks.

GitHub builds are available under **Actions → Android → successful run → solar-time-debug-apk**. Download and extract that artifact to get `app-debug.apk`. GitHub access is required for this private repository. CI and local debug builds may have different signing keys, so use the same distribution source when updating an installed app.

Sun positions and horizon times are estimates. Release signing is configured; physical-phone acceptance and battery checks still need team/client verification. See [the release record](android/RELEASE-1.0.0.md) for the checks actually performed.
