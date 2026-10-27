# A Zone of Your Own

The native Android app is in [android/](android/README.md). Its README covers Android Studio setup, running on a phone or emulator, APK downloads, and the complete app workflows.

A Zone of Your Own is a smartphone-based clock application that brings Local Solar Time to modern devices. The app uses the phone’s GPS location and current time to calculate the local solar time, or the time based on the Sun’s position at the user’s exact location. It can display Local Solar Time alongside standard time systems such as local time and UTC, allowing users to easily compare how these different ways of measuring time relate to one another.

Explore shows how the seasonal correction changes through the year and how solar noon compares with civil time. Saved places and named world clocks let users return to locations and compare time zones.

## Android 0.3

The app now has four main destinations:

- **Today:** live apparent solar time, coordinates, next solar noon, and ordered comparison clocks.
- **Places:** offline city search, one-time locations, and explicitly saved places with editing and deletion.
- **Explore:** dates and annual seasonal correction, with solar noon shown in phone, place, home or UTC time.
- **Preferences:** display choices, saved-data controls, and in-app help. The Today gear separately controls which clocks appear.

Clock cards show full date, time-zone offset, DST status and the next time-zone transition when tapped. Location recovery preserves the existing position while a replacement is requested. Calculations and saved settings stay on the phone; the app has no backend or account.

Use the `android/native-app` branch while [PR #2](https://github.com/lilygoulet/A-Zone-of-Your-Own/pull/2) is open. The [setup guide](android/README.md), [design notes](android/DESIGN.md), and [validation record](android/VALIDATION.md) explain the implementation and test coverage.

To download a GitHub build, open the repository’s **Actions → Android**, select the latest successful run for this branch, and download `solar-time-debug-apk` from Artifacts. Unzip it and install `app-debug.apk` on an Android 8.0+ test device. Different debug signing keys require uninstalling an older build first, which removes its local app data.

Physical-phone GPS and battery checks, client acceptance and production release signing remain before a public release. The solar-hour track shows clock hours; sunrise, sunset and solar-altitude forecasts are outside the current app scope.
