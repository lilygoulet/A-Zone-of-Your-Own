# A Zone of Your Own

The native Android app is in [android/](android/README.md). Its README covers Android Studio setup, running on a phone or emulator, APK downloads, and the two demo workflows.

A Zone of Your Own is a smartphone-based clock application that brings Local Solar Time to modern devices. The app uses the phone’s GPS location and current time to calculate the local solar time, or the time based on the Sun’s position at the user’s exact location. It can display Local Solar Time alongside standard time systems such as local time and UTC, allowing users to easily compare how these different ways of measuring time relate to one another.

The project also explores ways to make solar time intuitive and visual. In addition to displaying the time, the application may include a graphical representation of the Sun’s path throughout the day, showing its position relative to sunrise, sunset, noon, and midnight.

## Android 0.2 test build

[Download the APK and test reports](https://github.com/lilygoulet/A-Zone-of-Your-Own/actions/runs/40570997550#artifacts). Choose `solar-time-debug-apk`, unzip it, and install `app-debug.apk` on an Android 8.0+ test phone.

App commit `bcdb2f2` passed 17 core tests and 6 Compose UI tests on an API 35 emulator on October 27, 2026. The APK and UI-test APK built successfully; lint reported no errors (17 warnings and one hint remain). This build includes Today, world-clock selection, seasonal exploration, saved display preferences, and foreground device location with manual/example alternatives. Physical-phone GPS and permission checks and production release signing remain.

Use the `android/native-app` branch while [PR #2](https://github.com/lilygoulet/A-Zone-of-Your-Own/pull/2) is open. The [setup guide](android/README.md) and [design notes](android/DESIGN.md) explain how to run and test it. The app code is unchanged by subsequent documentation-only commits.
