#!/usr/bin/env bash
# Run from the android folder with an emulator or test phone connected.
set -uo pipefail

result=0
./gradlew :app:connectedDebugAndroidTest -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true --stacktrace || result=$?
mkdir -p app/build/reports
adb pull /sdcard/Android/data/com.zoneofyourown.solar/files/screenshots app/build/reports/screenshots || true
exit "$result"
