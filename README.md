# Orbita 83

**Android launcher & live wallpaper · Android 8+ · Stable v6.20**

Watch the Earth turn on your home screen. Tap the background to switch between up to 22 channels, from local rain radar to the next pass of the International Space Station. Use Orbita as your launcher or keep your current one and set Orbita as a live wallpaper.

[**Latest signed APK**](https://vvolodyah.github.io/orbita-83/) · [Setup & screenshots](https://vvolodyah.github.io/orbita-83/) · [Field guide](https://vvolodyah.github.io/orbita-83/#guide) · [SHA-256](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt)

<p align="center">
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/earth.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/earth.png" alt="Rotating Earth on the home screen"></a>
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/apps.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/apps.png" alt="App drawer and favorites"></a>
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/cfg.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/cfg.png" alt="Channel settings"></a>
</p>

[**Download 6.20**](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.20.apk) · [6.20 source and verification](https://github.com/VvolodyaH/orbita-83/tree/main/releases/6.20)

New in 6.20 • MOTHER writes a personal log on your phone while it charges. Enable MOTHER in CFG and set your operator name.

## Getting started

1. Install the APK and open Orbita 83. Choose it as your Home app or select it in Android’s live wallpaper picker.
2. In launcher mode, swipe up for apps. Tap CFG in the drawer for settings. Hold the background to pause automatic channel changes and release to resume.
3. For local weather and nearby aircraft, enable location. These queries may share your location with data providers.

Outside WAR ROOM, PUBLIC IP, NEO and SUBSEA, the interface uses Italian when it is your primary system language and English otherwise.

From 6.7 onward, Orbita checks the published version on GitHub Pages once a day while Home, Flex or settings are active. A newer build shows UPDATE in the header. Open CFG and tap the version button to visit the download page or check again. Installation always requires your action.

## Build from source

Open the repository root in Android Studio with Android SDK 35. Run `./gradlew assembleDebug` on macOS or Linux, or `.\gradlew.bat assembleDebug` on Windows.

[Technical notes / Note tecniche](NOTES.md) · [SGP4 license](SGP4-LICENSE.txt) · [Data sources and credits](https://vvolodyah.github.io/orbita-83/)

## MOTHER / Onboard AI

Enable MOTHER in CFG, open Name and messages and enter an optional display name. AI CORE downloads Qwen3 1.7B once (1.11 GB, ARM64). The same model works without enabling WAR ROOM. The optional overnight job runs between 05:00 and 06:00 local time on external power, even in Deep Sleep. Android can delay or skip it. Unplugging stops automatic generation. Generate now also works on battery. The console cycles through up to four local messages about returning aboard, power, uptime and storage. The name is displayed on screen and stays out of the model prompt. Numbers and timestamps are device readings from generation time. The accompanying AI prose is fictional and can contain errors. Only the latest set is retained.

## WAR ROOM / Global Conflicts

Open CFG, enable WAR ROOM and select **AI CORE** to download Qwen3 1.7B (1.11 GB, ARM64 only). The optional channel reads eight English feeds, analyzes headlines and excerpts locally and shows reported attackers, targets and approximate locations. An orange arc indicates a reported connection. It does not show a measured trajectory. Yellow marks a location with no mapped attacker. The model can make mistakes. [Controls, data sources and limitations](https://github.com/VvolodyaH/orbita-83/tree/main/releases/6.19)

## Public IP / GEO

Enable PUBLIC IP / GEO to see the IPv4 or IPv6 address used for the lookup. The globe estimates the network exit location, which can differ from your GPS position. A VPN or mobile gateway may place it far away. The lookup provider sees the public IP. Orbita sends no GPS coordinates or device IDs for this feature. Results are cached in process memory for 15 minutes. Hide this channel before sharing your screen. [Provider documentation](https://ipwhois.io/documentation) · [Privacy and testing](releases/6.12)

## SUBSEA — Global Network

Enable [SUBSEA](https://vvolodyah.github.io/orbita-83/#subsea) for an offline globe, cable profiles and approximate distances to mapped landings. A valid GPS or fused fix stays on the device for this calculation. The channel separately displays dated SubTel Forum maintenance and fault reports and country signals from Georgia Tech IODA. Orange lines show cable routes in every view. Check CABLE INCIDENTS for reports. Pulses are decorative.

The adapted late 2022 [TeleGeography archive via Steve Song](https://github.com/stevesong/open_undersea_cable_map) is distributed under [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/). Noncommercial use only for this map. See [sources, changes and limitations](releases/6.11).

## NEO — Planetary Defense

Enable **NEO / PLANETARY DEFENSE** in settings. The launcher and live wallpaper share the switch, disk cache and request queue. The channel cycles through three 12-second views in a normal 36-second visit. A fresh Scout candidate takes priority. There are no additional controls or Android alerts.

* **Close approach** shows nominal Earth encounters from [CAD](https://ssd-api.jpl.nasa.gov/doc/cad.html). The orange circle marks closest approach. The enlarged Earth is labelled NOT TO SCALE. The solid and dashed lines precede and follow the displayed UTC epoch. LIVE requires bracketing samples. Accelerated prediction and replay display their own epochs and rates.
* **Impact risk** alternates cumulative probability and cumulative Palermo rankings from [Sentry](https://ssd-api.jpl.nasa.gov/doc/sentry.html). The probability covers the listed interval, not a particular flyby. Torino is the maximum reported rating.
* **Inbound** is preliminary. [Scout](https://ssd-api.jpl.nasa.gov/doc/scout.html) summary scores are never interpreted as an impact probability. At most one close candidate (within 0.5 LD, four observations or more, analysis less than an hour old) is checked per refresh. The local display filter requires at least 100 samples and at least three flagged virtual impactors and 1% of the sample, with future close approaches within 24 hours clustered within one hour. The approximate countdown refers to median virtual close approach, not ground contact. These are conservative display heuristics, not an alert service. No inferred strike location, corridor or statistical probability is displayed. [ESA Meerkat](https://neo.ssa.esa.int/en/imminent-impactors) was reviewed but no stable machine contract for that table was verified.
* **Impact history** shows [Fireball](https://ssd-api.jpl.nasa.gov/doc/fireball.html) reports. The target marks peak brightness, not meteorite recovery. Reports can be delayed or omit coordinates. NEO checks the last 30 reports for events within 200 km. The distance follows Earth’s surface to the reported peak brightness coordinates. It uses the existing GPS or fused fix (precise permission, under six hours old) on device only. Without a valid fix, the app omits the distance. Flybys and Scout candidates never receive a local event label.

### Data and validation

The worker follows the [SSD fair use policy](https://ssd-api.jpl.nasa.gov/). With the panel active, minimum normal intervals are 1 hour for Scout, 6 hours for Fireball, 12 hours for CAD and Sentry. Two [Horizons](https://ssd-api.jpl.nasa.gov/doc/horizons.html) requests at most per selection cover ±12 hours at ten-minute spacing. A changed designation, orbit ID or epoch invalidates reuse. Failed requests back off for 5, 10, 20, 40 and then 60 minutes. Expired data are labelled. No expired inbound or extrapolated vector is shown.

Positions and velocities are geometric ICRF km and km/s relative to Earth center (500@399). Cubic Hermite interpolation uses JD TDB converted to contemporary UTC assuming TAI−UTC = 37 seconds. Review this constant after any new leap second. Globe orientation approximates UT1 with UTC and omits precession, nutation and polar motion. This display cannot locate an impact. Supported signatures are CAD 1.5, Fireball 1.2, Sentry 2.0, Scout 1.3 and Horizons 1.2/1.3 with explicit output checks.

Build with JDK 17 and Android 35 using `bash gradlew assembleRelease`. Run checks/NeoTest.java with assertions enabled against the compiled app classes, android.jar and org.json on the JVM classpath. Without arguments it tests time conversion, rotation and storage. The optional snapshot integration test uses December 27, 2026 JPL responses named cad, sentry, fireball, scout, sample (A11LnXU orbits), and horizons (2026 YP, solution 4). Snapshots are not packaged with the app.

The reduced test responses are under `checks/neo/data`. Use that directory as the snapshot argument. For the Android entry-point and native graphics tests, run `bash gradlew -I checks/neo/ui.gradle -Pandroid.useAndroidX=true testReleaseUnitTest`. This isolated test setup adds Robolectric only for that invocation. Rendered panels go to `app/build/neo-screens`.
