# Orbita 83 · 6.10 (34)

NEO — Planetary Defense is an optional automatic channel in the launcher and live wallpaper. Open settings and enable **NEO / PLANETARY DEFENSE · NASA/JPL**. Existing channel IDs and settings stay in place. [Field guide](https://vvolodyah.github.io/orbita-83/#neo)

## Build provenance

This release restores the full Android Studio project. The author’s 6.8-rc2 archive supplied Announcements, Bonjour, Nearby, LocalDiscovery, Lan, the multicast permission and the missing discovery tests. The [6.8 Presence integration](../6.8) starts inside the existing WLAN cycle. The [6.9.4 drawer](../6.9.4) is compiled directly alongside the other Java sources. No binary DEX merge is needed.

Build with JDK 17, Android SDK 35 and the checked-in Gradle wrapper. Run `bash gradlew assembleRelease` and `bash gradlew -I checks/neo/ui.gradle -Pandroid.useAndroidX=true testReleaseUnitTest`. Signing is external. Do not put a keystore or passwords in this repository.

## Verification

- Application ID `it.orbita.terminal`, minimum API 26, target API 35.
- All 97 non-synthetic classes of 6.9.4 remain present, plus eight NEO classes. All 600 non-synthetic method signatures checked remain present. The permission list and asset contents match 6.9.4.
- The 18 assertion-based Java checks include Bonjour, Nearby, drawer ordering, favorites, update metadata, cache and comparison between Horizons and CAD.
- Four Android API 35 Robolectric tests cover the settings switch, notification of an available update using staged metadata, drawer sections and sorting, Home and wallpaper navigation, and rotation at 720×748, 1080×2400 and 2000×1200.
- Android 9 (API 28) accepted an in-place install of the signed 6.10 over 6.9.4. The package UID and original install time were unchanged. Software emulation showed a System UI timeout on both versions. Drawer interactions were verified separately in Robolectric.
- APK signature verification checks the same certificate as 6.9.4. The hashes below identify the public certificate and the signed APK, respectively.

```
c49dc9a427b056ccdda8dbf910ce866e3ada3e2727d8f682c15f6e453ed0623b  signing certificate (SHA-256)
c31093aee1e8517732a6eb99cc27a6992a873882625c7db34d60da6f0a88568b  Orbita83_6.10.apk
```

Scout candidates are preliminary. No emergency notification, ground strike prediction or inferred impact probability is provided. Sensor behavior on physical foldables and discovery on a populated real Wi-Fi network still require device testing.
