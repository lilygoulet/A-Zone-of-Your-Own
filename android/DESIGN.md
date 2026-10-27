# App design

A Zone of Your Own is a standalone solar clock for Android. It answers three questions: what is solar time here, how does it compare with other clocks, and how does it change through the year?

## Navigation

The four main destinations are Today, Places, Explore, and Preferences. The gear on Today opens Clock settings. It controls the clocks shown on Today; Preferences controls appearance and app behavior.

| Destination | Main actions | State |
|---|---|---|
| Today | Read live solar time, coordinates, next solar noon and comparison clocks; open a clock’s details or the calculation | Uses the current instant and selected location |
| Places | Search the offline city directory; use a city once; add, edit, select or delete saved places | Only explicit saves persist coordinates |
| Explore | Choose a solar date, navigate the annual correction curve, compare noon using phone/place/home/UTC time | Keeps the selected date across tab changes; never changes the live clock |
| Clock settings | Select up to four comparison clocks, choose home/world zones, change display order | Draft with Save and Cancel; Back discards changes |
| Your location | Request a foreground device fix, choose an example, or enter coordinates | Current location remains available while a replacement is requested |
| Preferences | Seconds, theme, text size, keep-awake, reset display choices, clear saved places | Saved immediately; destructive actions have confirmation |
| About solar time | Calculation, clock types, accuracy, location recovery, offline behavior and privacy | Expandable help, accessible from Preferences |

## Complete task paths

1. **First use:** choose a device fix, the Chapel Hill example, manual coordinates, or a city. The app is useful without granting location permission.
2. **Everyday reading:** see a live 24-hour solar clock, its source and coordinates, difference from the phone clock, and approximate next solar noon. The countdown describes time until the next noon, not time remaining until sunset.
3. **Personal clocks:** choose local, UTC, home, mean solar and named world clocks; arrange them with accessible up/down buttons; save. Tap a card for the full date, time-zone offset, daylight saving status and next time-zone transition.
4. **Places:** use directory cities once without saving, or explicitly save a named place. Edit coordinates and an optional civil time zone. Select a saved place to restore it on the next launch. Delete individual places or clear all places in Preferences. Deleting the active place also clears that selection.
5. **Seasonal exploration:** move through dates or choose a calendar date. Compare apparent and mean solar time, and see civil solar noon in the selected zone. Changing that zone changes the civil label, not the solar calculation.
6. **Location recovery:** see the source, age and accuracy of device fixes; retry, cancel, open Android settings, or switch to a different source. A denied or failed replacement request does not erase the previous example/manual/saved position.
7. **Personal preferences:** change light/dark/device appearance, text size, seconds and keeping Today awake. Restoring defaults resets clocks and display choices while keeping saved places. Clearing saved places is a separate action.

## State and storage

`SolarViewModel` owns navigation, the current position, drafts and the foreground ticker. Its state survives activity rotation. DataStore stores display choices, ordered comparison clocks, saved places, and the selected saved-place ID. Stored records are validated; a malformed place is skipped without dropping other valid places. Updates enforce the 20-place limit inside the DataStore transaction.

Device fixes and one-time manual/city coordinates remain in memory. The app does not automatically write a location history. Selecting a saved place remembers that explicit selection. A saved place can include a named time zone for civil-time comparisons; a longitude alone cannot reliably determine political time-zone boundaries.

The example selection is remembered. After process restart in device mode, the app asks Android for a fresh fix. After process restart in one-time manual/city mode, the app asks for a location again. The place directory contains a small set of approximate city centers; it is not address search or an exhaustive geocoder.

## Location behavior

Permission is requested in context, only after choosing device location. Approximate and precise grants are supported. Active updates stop when the app leaves the foreground. A newer fix cannot be replaced by a delayed older one; canceled requests cannot update the screen. Cached and stale fixes stay labeled.

Google Play services is used when available. Android LocationManager is the fallback. GPS-only devices without Play services may need precise permission. Device behavior and battery use still require checks on the team’s physical phone.

## Time model

The core accepts a UTC instant and east-positive longitude. Apparent solar time is UTC plus four minutes per longitude degree plus the equation of time. Mean solar time omits the seasonal correction. Latitude is shown but does not enter this clock-time formula.

Civil clocks use Android’s named time-zone rules at the displayed instant. Local time always follows the phone’s zone, including when a selected solar location is elsewhere. Home and world clocks apply their own rules. Clock details make that distinction explicit.

Explore treats a selected date as a solar date and evaluates it at approximate solar noon. The curve shows apparent minus mean solar time, not daylight duration or solar altitude. Positive means the apparent clock is ahead. A DST transition can shift civil solar noon by an hour without a one-hour change in the seasonal correction.

## Layout and accessibility

A dark blue solar card carries the main reading. Secondary clocks use lighter cards, with one column on narrow or larger-text screens and two when space allows. Content width is bounded on larger screens. Forms and help scroll; Save/Cancel remain reachable. Clock ordering uses labeled buttons rather than drag-only gestures. System bars follow the selected theme.

## Product boundaries

The main solar-clock, location, comparison-clock, seasonal, preference and saved-place tasks are implemented. Accounts, cloud sync, alarms, widgets, sunrise/sunset forecasts and celestial maps are separate features outside this class project’s current requirements. The app does not require a backend or API key.

A working development build is not a signed production release. Physical-phone checks, final client acceptance and release signing remain separate release work.

## References

- [NOAA approximate solar equations](https://gml.noaa.gov/grad/solcalc/solareqns.PDF)
- [Android location permission behavior](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- [Android DataStore](https://developer.android.com/topic/libraries/architecture/datastore)
