# Orbita 83 · 6.12 (37)

## Hold the current channel

Press the background anywhere on the dashboard to pause automatic channel rotation. Release to resume the remaining time. Cancellation also releases the timer. Animation, telemetry and internal views continue. Tap to change channels, or swipe up on Home or Flex and tap **CFG** to open settings. Favorite and drawer icon gestures remain available. Third-party launchers can intercept wallpaper touches before Android passes them to Orbita.

## PUBLIC IP / GEO

This optional English channel is off by default. Enable it in CFG. The shared launcher and wallpaper panel shows the public IPv4 or IPv6 address used for a single HTTPS lookup, its approximate city, region and country, and network information where available. The globe marker uses the reported exit coordinates. VPN TRANSPORT indicates Android's VPN transport flag. Split tunnels, proxies, mobile gateways and IPv4/IPv6 routing can give different results across apps. The lookup cannot determine your physical location or verify that a VPN hides every connection.

The [IPWhois free endpoint](https://ipwhois.io/documentation) sees the request's source address. This feature sends no GPS coordinates, device ID, SSID or explicit IP parameter. See the provider's [terms](https://ipwhois.io/terms) and [privacy policy](https://ipwhois.io/privacy). Your address is visible on the unlocked display. Disable the channel before screen sharing. The [example image](https://vvolodyah.github.io/orbita-83/screenshots/modules/public-ip.png) uses a reserved documentation address and test coordinates.

The process shares a 15-minute memory cache and one worker request across panels. A different Android network or VPN transport invalidates the displayed result at the next route check. A two-minute minimum retry interval limits churn. HTTP 429 starts a 24-hour cooldown, persisted without the IP. The documented free allowance is 1,000 lookups per day per client IP, which can be shared by many users. No polling service runs. Requests only start from the visible channel when enabled, interactive and unlocked. Cached readings retain an age and show OFFLINE or STALE if applicable. Readings older than a day are discarded. The address and location are never written to the app cache on disk.

## Verification

Run Gradle 8.11.1 with JDK 17 and SDK 35 using `gradle -I checks/neo/ui.gradle -Pandroid.useAndroidX=true assembleRelease testReleaseUnitTest`. Thirteen Android tests passed with Robolectric, including hold, cancel, tap, drawer CFG, wallpaper, compact rendering, IPv4 and IPv6 fixtures, network changes, offline cache and rate limiting. Eighteen Java regression programs passed. The release Java lookup parsed a live IPv6 response on the build host. A software Android 9 emulator installed the signed update over 6.11, preserving the UID and original install time. Physical Flex hardware, a real VPN and OEM wallpaper gesture delivery were not tested.

- APK size changed from 373,980 to 378,076 bytes.
- Signing certificate SHA-256 `c49dc9a427b056ccdda8dbf910ce866e3ada3e2727d8f682c15f6e453ed0623b`
- APK SHA-256 `4be0f5316c0bd8d3fa1edf4a0b6bbebb15e159b5cc38f26bf6e0743fdffb58b2`
