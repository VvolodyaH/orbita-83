# Orbita 83 · 6.10.1 (35)

Enable **NEO / PLANETARY DEFENSE** in settings. NEO uses English even when the launcher is in Italian. The [field guide](https://vvolodyah.github.io/orbita-83/#neo) explains the four automatic views.

## Nearby events

NEARBY EVENT identifies the recorded peak brightness of a fireball within 200 km of the device’s last valid GPS or fused fix. Android calculates surface distance locally. The date remains beside RECORDED because reports may be delayed. This is a historical observation, not a prediction or evidence of a meteorite landing.

NEO checks the existing cache of 30 NASA Fireball reports and alternates nearby records with the regular history view. The app requires precise location permission and its existing position setting. A missing or expired fix, missing event coordinates or a fallback city cannot produce a proximity marker. No new permissions, background services, alerts or network requests are added.

## Verification

18 Java checks and five Android API 35 Robolectric tests cover cache reuse, offline data, rotation, settings, launcher, drawer, wallpaper and rendering. The proximity test uses a recorded Fireball report and test locations. It checks distance, events outside the radius, unavailable coordinates, expired fixes, permission revocation and Italian launcher settings.

APK SHA-256: `ec10d8173b523aa41a61b6a8e6d80198df7dd6cdbe5a7c84f3f1c5d150015bb7`

The signing certificate matches 6.10. The APK and previous versions are listed in [SHA256SUMS.txt](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt).

Android 9 (API 28) accepted an in-place update from 6.10 (34) to 6.10.1 (35), preserving the UID and first installation time. The software emulator displayed a System UI timeout on the baseline. Physical GPS and foldable hardware were not tested.
