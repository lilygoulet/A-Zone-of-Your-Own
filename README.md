A Zone of Your Own is a smartphone-based clock application that brings Local Solar Time to modern devices. The app uses the phone’s GPS location and current time to calculate the local solar time, or the time based on the Sun’s position at the user’s exact location. It can display Local Solar Time alongside standard time systems such as local time and UTC, allowing users to easily compare how these different ways of measuring time relate to one another.

The project also explores ways to make solar time intuitive and visual. In addition to displaying the time, the application may include a graphical representation of the Sun’s path throughout the day, showing its position relative to sunrise, sunset, noon, and midnight.

## Browser demo

The [interactive browser prototype](browser-demo/README.md) demonstrates finding local solar time and configuring comparison clocks and display preferences. This prototype is separate from the Android implementation.

From the repository root, start the demo with Python 3:

```sh
python3 -m http.server 8523 --bind 127.0.0.1 --directory browser-demo
```

Open [http://127.0.0.1:8523/](http://127.0.0.1:8523/). No package installation or build step is needed.

Run the calculation tests with Node.js 18 or newer:

```sh
node --test browser-demo/solar.test.mjs
```
