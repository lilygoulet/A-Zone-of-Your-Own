# App design

A Zone of Your Own is a standalone solar clock for Android. It answers three questions: what is solar time here, how does it compare with other clocks, and how does it change through the year?

## Navigation

The four main destinations are Today, Places, Explore, and Preferences. The gear on Today opens Clock settings. It controls the clocks shown on Today; Preferences controls appearance and app behavior.

| Destination | Main actions | State |
|---|---|---|
| Today | Read live solar time, coordinates, Sun path, horizon times and comparison clocks; switch places; open a clock’s details or the calculation | Uses the current instant and selected location |
| Daily preview | Scrub time, jump to sunrise/noon/sunset, select a date, return to Now | Preview survives rotation; leaving the screen discards preview time |
| Places | Submit a global place search, select a result or save it; browse offline cities; add, edit or delete saved places | Search results stay in memory, explicit saves persist coordinates |
| Explore | Choose a solar date, navigate the annual correction curve, compare noon using phone/place/home/UTC time | Keeps the selected date across tab changes; never changes the live clock |
| Clock settings | Select up to four comparison clocks, choose home/world zones, change display order | Draft with Save and Cancel; Back discards changes |
| Your location | Request a foreground device fix, choose an example, or enter coordinates | Current location remains available while a replacement is requested |
| Preferences | Seconds, theme, text size, keep-awake, reset display choices, clear saved places | Saved immediately; destructive actions have confirmation |
| About solar time | Calculation, clock types, accuracy, location recovery, offline behavior and privacy | Expandable help, accessible from Preferences |

## Complete task paths

1. **First use:** choose a device fix, the Chapel Hill example, manual coordinates, or a city. The app is useful without granting location permission.
2. **Everyday reading:** see a live 24-hour solar clock, its source and coordinates, difference from the phone clock, and an estimated Sun path. Sunrise, noon, sunset and daylight refer to the labeled civil day and time zone.
3. **Personal clocks:** choose local, UTC, home, mean solar and named world clocks; arrange them with accessible up/down buttons; save. Tap a card for the full date, time-zone offset, daylight saving status and next time-zone transition.
4. **Places:** use directory cities once without saving, or explicitly save a named place. Edit coordinates and an optional civil time zone. Select a saved place to restore it on the next launch. Delete individual places or clear all places in Preferences. Deleting the active place also clears that selection.
5. **Seasonal exploration:** move through dates or choose a calendar date. Compare apparent and mean solar time, and see civil solar noon in the selected zone. Changing that zone changes the civil label, not the solar calculation.
6. **Location recovery:** see the source, age and accuracy of device fixes; retry, cancel, open Android settings, or switch to a different source. A denied or failed replacement request does not erase the previous example/manual/saved position.
7. **Personal preferences:** choose Classic, Storybook or Pixel Sky, reduce sky motion, and change light/dark/device appearance, text size, seconds and keeping Today awake. Restoring defaults resets clocks and display choices while keeping saved places. Clearing saved places is a separate action.

## State and storage

`SolarViewModel` owns navigation, the current position, drafts and the foreground ticker. Its state survives activity rotation. DataStore stores display choices, ordered comparison clocks, saved places, and the selected saved-place ID. Stored records are validated; a malformed place is skipped without dropping other valid places. Updates enforce the 20-place limit inside the DataStore transaction.

Device fixes and one-time manual/city coordinates remain in memory. The app does not automatically write a location history. Selecting a saved place remembers that explicit selection. A saved place can include a named time zone for civil-time comparisons; a longitude alone cannot reliably determine political time-zone boundaries.

The example selection is remembered. After process restart in device mode, the app asks Android for a fresh fix. After process restart, an explicitly configured default place takes priority. Without a default, one-time manual/city mode asks for a location again. The place directory contains a small set of approximate city centers; it is not address search or an exhaustive geocoder.

## Location behavior

Permission is requested in context, only after choosing device location. Approximate and precise grants are supported. Active updates stop when the app leaves the foreground. A newer fix cannot be replaced by a delayed older one; canceled requests cannot update the screen. Cached and stale fixes stay labeled.

Google Play services is used when available. Android LocationManager is the fallback. GPS-only devices without Play services may need precise permission. Device behavior and battery use still require checks on the team’s physical phone.

## Time model

The core accepts a UTC instant and east-positive longitude. Apparent solar time is UTC plus four minutes per longitude degree plus the equation of time. Mean solar time omits the seasonal correction. Latitude is shown but does not enter this clock-time formula.

Civil clocks use Android’s named time-zone rules at the displayed instant. The Today local clock uses the selected place’s zone when known; otherwise it is labeled Phone time. The optional Phone time comparison card always uses the phone zone. Home and world clocks apply their own rules.

Explore daylight comparisons use the selected place’s civil date. Its expandable clock-correction chart retains solar-date calculations evaluated at approximate solar noon. That curve shows apparent minus mean solar time, not daylight duration or solar altitude. Positive means the apparent clock is ahead. A DST transition can shift civil solar noon by an hour without a one-hour change in the seasonal correction.

## Sun scene and daily preview

`SunCalculator` extends the NOAA fractional-year model with declination, geometric elevation and azimuth. It samples a civil day and refines crossings at −0.833° with bisection. Daylight is the duration above that threshold within the day; polar and one-event transition days retain absent events as null. The input zone determines the calendar bounds, including 23/25-hour DST days. Latitude is needed here, unlike the solar-clock formula. The drawing plots elapsed time horizontally and elevation vertically; scenery is illustrative and does not model weather or terrain.

Today follows the current instant. Daily preview holds an optional instant using saveable state: null follows Now; a slider, date, or event selection freezes preview time. Rotation retains the preview, while leaving and reopening starts live. Date changes retain civil wall-clock time and use Android’s zone resolution for DST gaps/overlaps. Named places use their saved zone; other coordinates use the explicitly labeled phone zone. The offset beside the preview clock distinguishes repeated DST hours. Preview state never modifies the device clock, selected place, or live comparison clocks.

The quick-place sheet selects through the existing location state machine, so selecting a saved place stops device requests and persists that explicit selection. Back/Done dismiss without changing location. Theme and reduced-motion preferences use additional DataStore keys; old installations default to Classic with normal transitions. Reset display choices preserves saved places.

## Layout and accessibility

The notes below record earlier layout versions. Version 0.8.0 replaces the separate Storybook home with shared controls and a common preview screen; see the current experience section at the end.

Version 0.5 gives Storybook its own Today layout. `StoryLandscape` draws the sky, hills, water, trees and cabin in Compose Canvas. Colors and Sun position transition only when their inputs change; reduced motion sets the transition duration to zero. The scene has no background timer or network assets. The sky extends behind the system bars, which use light icons on this screen. Landscape preserves round Sun/star shapes and omits the foreground trees rather than stretching them.

Version 0.5.1 aligns the location, date and solar reading to a shared left edge. Seconds use smaller tabular figures. A single bottom card groups horizon events, daily preview, comparison clocks and coordinates. Horizon times carry their time-zone abbreviation; the full zone name remains in Sun details. The scenery sits between the reading and controls.

`StorybookHome` owns its inline preview using saveable state keyed to position, place ID, source mode and zone. Preview does not change `SolarViewModel.now` or the location source. Date navigation retains civil wall time and uses the named zone’s DST rules. Now follows the live ticker; Close, Back, Today, leaving the screen or selecting another place resets the preview. The 21:00 preset is labeled as a clock time because it is not necessarily night in polar regions. Missing sunrise/sunset shortcuts are disabled.

Comparison clocks share the same models and detail dialogs as Classic/Pixel and remain live even while the sky previews a different time. The calculation and Sun-detail sheets instead refer to the displayed sky. The source, coordinates and stale/error status remain available. On narrow screens the main composition scrolls if necessary; landscape places reading and controls in separately scrolling columns.

Classic uses a cool blue solar card and a Sun-path plot; Pixel Sky uses original grid-drawn art: a limited sky palette, dithered band edges, cloud and Sun sprites, stepped ridges, trees and square path markers. Its 5×7 clock glyphs expose the full time as accessibility text; their physical-pixel grid scales to available width and text size. Panels use stepped corners, with monospace headings and normal body text. Artwork is drawn locally in Compose and needs no font downloads or network assets. Storybook uses the immersive landscape described above, with warm cream/green surfaces for controls and preferences. All themes preserve navigation and clock legibility. Classic/Pixel comparison clocks use one column on narrow or larger-text screens and two when space allows; Storybook shows them in a sheet. Content width is bounded on larger screens. Forms and help scroll; Save/Cancel remain reachable. Clock ordering uses labeled buttons rather than drag-only gestures. System bars follow the selected theme.

## Product boundaries

The main solar-clock, location, comparison-clock, seasonal, preference and saved-place tasks are implemented. Accounts, cloud sync, alarms and celestial maps are separate features outside this class project’s current requirements. The app does not require a backend or API key.

A working development build is not a signed production release. Physical-phone checks, final client acceptance and release signing remain separate release work.

## References

- [NOAA approximate solar equations](https://gml.noaa.gov/grad/solcalc/solareqns.PDF)
- [Android location permission behavior](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime)
- [Android DataStore](https://developer.android.com/topic/libraries/architecture/datastore)

## Online place search (0.6.0)

Places submits the typed query to Photon over HTTPS when the user presses Search online or the keyboard Search key. A result contains an OpenStreetMap identity, display name, region and validated latitude/longitude. The UI shows region and coordinates so similarly named places can be distinguished. Tapping a result opens Today with a Search result source label. Save & use fills the existing place editor and saves the record and active selection together in one DataStore transaction. A repeated save for the same OSM identity edits its saved record.

The ViewModel owns the query, loading/error/empty states and result list. Editing a query cancels the previous job and invalidates its revision so delayed responses cannot overwrite newer results. The client serializes requests, limits request frequency, caches up to 20 query responses in memory and applies connection/read timeouts and a response size limit. Valid individual matches survive malformed neighboring records.

Search sends query text without a device coordinate bias. The service receives the query and connection IP. The search service is an external dependency for finding new places. Saved places, the core clock and the bundled city directory remain available offline. Search availability and geographic coverage depend on Photon/OpenStreetMap. The public endpoint is intended for modest project use and has no uptime guarantee. Source attribution appears below results and in Help.

Photon supplies no civil time zone. From 0.6.1, selecting a search result resolves its coordinates through TimeAPI before changing the current place or opening Save & use. The ViewModel owns a cancellable pending selection with retry and revision checks; failure preserves the previous place. `PlaceTimeZoneClient` is injectable for deterministic workflow tests. The response must name a zone available in Android; fixed offsets and unknown names are rejected. Date-specific DST and local-day boundaries remain the responsibility of `java.time` and `SunCalculator`. A saved zone for the same result and coordinates is reused. New zones are cached in memory (40 coordinate pairs) and persisted only when the user saves the place. Lookup uses HTTPS, 8-second connection/read timeouts and a 32 KB response limit. Only selected online-result coordinates are sent to TimeAPI, not device fixes or the saved-place list. The save editor keeps resolved coordinates read-only but permits an explicit time-zone override. Manual coordinates and older saved records without zones keep the explicitly labeled phone-zone fallback. Search results used once are represented by LocationMode.SEARCH, whose coordinates are not restored after process exit. Existing saved-place records require no migration.

## Outside-app clocks (0.7.0)

The current civil-time comparison uses the selected place zone in both home implementations, with an explicit phone fallback for unknown zones. Phone time remains a separate optional comparison clock.

`SolarWidgetProvider` renders native RemoteViews in the Android widget host. `GlanceController` also builds an opt-in, silent custom notification using the same fixed saved place. `widgetPlaceId` refers to an existing saved record; coordinates are not duplicated into another store. Place removal disables the card and clears the widget. Runtime permission and channel state are checked before posting, and revoked-permission races are caught. A receiver handles Hide/dismiss, widget updates, reboot, date/time/zone changes, and inexact non-waking correction refreshes. Pending intents are explicit and immutable. Opening one selects the referenced saved place, or opens configuration when no valid selection exists, using the normal Android lock barrier. There is no show-when-locked activity or foreground service.

Native TextClock views update themselves in the host process. `SolarGlance.clockZone` rounds the current longitude + equation-of-time offset to minute precision; these displays are explicitly approximate. They are not static time snapshots or second-by-second app polling loops. The clock’s seasonal correction and dated horizon information can lag when Android defers updates; users can refresh or open the app. Notification place names are opt-in; expanded notification civil time uses a zone abbreviation rather than a city label. No device fixes, searches or network APIs run for widgets.

## Compact themed widgets (0.7.1)

The widget uses content-height native layouts, with no weighted vertical spacer. New pins request 4 × 2 cells. API 31+ hosts choose a wide 250 × 170 dp layout a narrow 150 × 155 dp layout, or a shallow 150 × 105 dp layout for short/landscape hosts; older hosts use their reported width and orientation-specific height. Wide cards align the solar and civil clocks and include dated events. Narrow cards omit events. Existing launcher allocations are not forcibly changed.

`WidgetStyle` maps the saved visual theme and appearance to native palettes, serif/monospace/default type, small vector illustrations and matching corners. Shared content layouts keep all nine wrappers consistent. Preferences flow refreshes installed widgets, and pin previews receive the same preferences. TextClocks remain native, minute-ticking views; no clock text is rendered into a bitmap. Civil labels use zone abbreviations (for example EST), avoiding a misleading city name such as New York for a Chapel Hill clock. Notification behavior is unchanged.

## Shared experience and default location (0.8.0)

`TodayScreen` is the sole home layout for all three themes. The former independent Storybook home has been replaced by the shared controls and its landscape inside the scene. Daily preview state remains scoped to `DayPreviewScreen`; a preview never changes live time. `PlacesScreen` keeps Saved and Search as separate tabs, retains the query in the view model, and uses compact rows with per-place menus.

`default_place` stores a reference to a saved-place ID, separately from `active_place` and `widget_place`. Save/select/default changes are committed in one DataStore edit. Defaults are validated on read; deletions and bulk clear remove the reference, and display reset preserves it. Startup uses the default before checking the last source. A widget intent still explicitly opens its configured place, even when another default exists. Search coordinates are not persisted by merely viewing a result.

`Solstices` solves the apparent solar-longitude crossings offline for 1900–2100 using the NOAA approximation. The date is derived in the place’s zone, with hemisphere-aware labels. The daylight comparison calls the existing `SunCalculator.day` for that civil date and reports the maximum sampled elevation. A skipped calendar date is shown as unavailable instead of inventing a day. Daylight and equation-of-time metrics are separate; the latter stays in the expandable clock detail section.
