# App design

A Zone of Your Own is a standalone Android clock. The phone supplies the current instant and location; all clock calculations and saved choices stay on the device.

## Screens

| Screen | Job | Saving behavior |
|---|---|---|
| Today | Live local solar time, active coordinates, solar noon, and up to four comparison clocks | No edits |
| Clock settings | Choose local, UTC, home, mean solar, and world clocks | Save applies the draft; Cancel or Back discards it |
| Explore | Compare the seasonal correction and solar noon for different dates | A separate date selection; never changes the live clock |
| Your location | Device fix, clearly labeled example, or validated manual coordinates | Only the source choice is persisted |
| Preferences | Seconds, theme, text size, and keep-screen-awake | Saved immediately |

Today carries the main reading in a dark blue card. Comparison clocks use lighter cards below it. Cards become a single column on narrow screens or at larger font scales. The content stays bounded on tablets and in landscape. Forms scroll above the keyboard; Save stays at the bottom of clock settings.

## State and data

`SolarViewModel` owns navigation, the active position, in-progress forms, and the foreground ticker. Android retains that ViewModel across rotations. DataStore persists clock and display choices. Device and manual coordinates are kept in memory and must be acquired or entered again after a new app process; there is no location history or coordinate backup.

The app requests location only after the user chooses device location. Both approximate and precise grants work. Updates run while the app is foregrounded and stop in the background. A newer fix cannot be replaced by a delayed older one. Cached and stale fixes retain visible labels. A canceled request stops updates until a new selection or a new launch in device mode.

Google Play services is used when available. Otherwise Android's enabled network/GPS providers supply fixes. Neither path requires an app server or app API key. Provider behavior, particularly approximate-only access on GPS-only phones, needs physical-device testing.

## Time model

The core module accepts a UTC instant and east-positive longitude. Apparent solar time is UTC plus four minutes per longitude degree plus the equation of time. Mean solar time omits that seasonal correction. Latitude is shown as part of the position but does not enter this clock-time formula.

Civil clocks use Android's named time-zone database. The local clock follows the phone's zone, including when the user selects an example somewhere else. Home/world clocks use each selected zone's rules at the displayed instant. Comparison cards show a date when it differs from the phone's date.

Explore evaluates each selected solar date at the location's approximate solar noon. Its annual curve shows the equation of time, not the Sun's altitude or the length of daylight. Positive means apparent solar time is ahead of mean solar time. Civil solar-noon labels include the chosen display zone's DST rules; the solar calculation itself does not use DST.

## Boundaries

This version covers local solar time, comparison clocks, seasonal exploration, location recovery, and persistent display choices. It does not include user accounts, cloud sync, widgets, alarms, or sunrise/sunset prediction. Those require their own requirements and tests. It is a development build until tested on the team's actual phone and configured with release signing.

## References

- [NOAA approximate solar equations](https://gml.noaa.gov/grad/solcalc/solareqns.PDF)
- [Android location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- [Android adaptive layouts](https://developer.android.com/develop/ui/compose/build-adaptive-apps)
