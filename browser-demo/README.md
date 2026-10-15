# Browser demo

Interactive prototype for **A Zone of Your Own**. It demonstrates two workflows:

1. Choose a location, read local solar time, and inspect the calculation.
2. Select comparison clocks and a home time zone, then adjust display preferences.

This is a browser prototype. Android permissions, Fused Location Provider, device lifecycle behavior, and APK installation are separate work.

## Run

From the repository root, with Python 3 installed:

```sh
python3 -m http.server 8523 --bind 127.0.0.1 --directory browser-demo
```

Open [http://127.0.0.1:8523/](http://127.0.0.1:8523/) in a modern browser. Stop the server with `Ctrl+C`.

No package installation or build step is required. Serve the files over HTTP; opening `index.html` directly is not supported because the app uses JavaScript modules.

## Demo steps

**Workflow 1 — Local solar time**

- Choose **Try Chapel Hill example**, use browser location, or enter coordinates manually.
- Read the solar clock, coordinates, and location-source label.
- Click the time difference to expand **Why is the time different?**
- Check the approximate next solar noon and seasonal correction.

The Chapel Hill option uses fixed sample coordinates and the live device clock. Browser location requires permission. Invalid manual coordinates show a validation message; stale device fixes remain labeled.

**Workflow 2 — Clocks and preferences**

- On Today, click the gear to open **Clock settings**.
- Enable Local time, UTC, and Home time. Search for a city such as Shanghai and preview its current time.
- Click **Save clocks**. Cancel discards unfinished clock changes.
- Open the bottom **Preferences** tab to change seconds, appearance, or text size. These options save automatically.
- Reload to verify that the clock and display preferences were restored.

Clock dates appear when they differ from the device's local date. Civil clocks use the browser's date-specific time-zone rules, including daylight saving changes and fractional-hour offsets.

**Focus view** hides the presenter guide. **Reset rehearsal** clears only this demo's saved preferences and returns to the welcome screen.

## Data and calculation

- Preferences are saved in browser `localStorage`. The nonpersonal Chapel Hill selection and Focus view are remembered in `sessionStorage` for the tab session.
- Device and manually entered coordinates remain in memory and are not added to local storage or sent to an application backend. Browser/OS positioning services may use their own providers.
- Solar time uses the device UTC instant, east-positive longitude at four minutes per degree, and an approximate equation-of-time correction. The device clock must be correctly set.
- The local civil clock follows the device time zone; choosing example or manual coordinates does not change that zone.
- The solar-hour track represents clock hours, not altitude, sunrise, or sunset. The next-noon estimate represents the next upper meridian transit, not a daylight forecast.
- Calculations and settings require no application backend. After the page loads, they do not make external data requests. The NOAA reference link is external.

Reference: [NOAA General Solar Position Calculations](https://gml.noaa.gov/grad/solcalc/solareqns.PDF).

## Checks

With Node.js 18 or newer, from the repository root:

```sh
node --test browser-demo/solar.test.mjs
```

The nine tests cover longitude correction, an October equation-of-time reference, DST continuity, fractional-hour zones, date rollover, leap day, preference recovery, coordinate validation, and next solar noon across date boundaries.

The two workflows, Save/Cancel, manual-entry validation, appearance changes, and preference persistence have also been checked in a browser. Physical-device location and native Android behavior still need separate verification.
