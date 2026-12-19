# Orbita 83

**Android launcher & live wallpaper · Android 8+ · Source v6.7**

Watch the Earth turn on your home screen. Tap the background to switch between 17 channels, from local rain radar to the next pass of the International Space Station. Use Orbita as your launcher or keep your current one and set Orbita as a live wallpaper.

[**Latest signed APK**](https://vvolodyah.github.io/orbita-83/) · [Setup & screenshots](https://vvolodyah.github.io/orbita-83/) · [Field guide](https://vvolodyah.github.io/orbita-83/#guide) · [SHA-256](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt)

<p align="center">
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/earth.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/earth.png" alt="Rotating Earth on the home screen"></a>
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/apps.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/apps.png" alt="App drawer and favorites"></a>
  <a href="https://vvolodyah.github.io/orbita-83/screenshots/cfg.png"><img width="29%" src="https://vvolodyah.github.io/orbita-83/screenshots/cfg.png" alt="Channel settings"></a>
</p>

New in 6.7 • WLAN combines Wi-Fi details with mDNS and SSDP. SYSLOG flags newly detected addresses. Orbita checks GitHub Pages for updates once a day while in use.

## Getting started

1. Install the APK and open Orbita 83. Choose it as your Home app or select it in Android’s live wallpaper picker.
2. In launcher mode, swipe up for apps. Hold the background to open settings and choose your starting channel.
3. For local weather and nearby aircraft, enable location. These queries may share your location with data providers.

The interface uses Italian when it is your primary system language and English otherwise.

From 6.7 onward, Orbita checks the published version on GitHub Pages once a day while Home, Flex or settings are active. A newer build shows UPDATE in the header. Open CFG and tap the version button to visit the download page or check again. Installation always requires your action.

## Build from source

Open the repository root in Android Studio with Android SDK 35. Run `./gradlew assembleDebug` on macOS or Linux, or `.\gradlew.bat assembleDebug` on Windows.

[Technical notes / Note tecniche](NOTES.md) · [SGP4 license](SGP4-LICENSE.txt) · [Data sources and credits](https://vvolodyah.github.io/orbita-83/)
