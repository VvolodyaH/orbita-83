# Orbita 83 · 6.8 stable (28)

[Signed APK](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.8.apk) · [Checksums](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt)

WLAN now checks for ICMP echo replies on the connected Wi-Fi network. The check covers private IPv4 subnets from /24 to /30 and retries unanswered addresses once. Discovery uses the existing WLAN cycle and is disabled when the cycle stops. A ping establishes reachability only. Service announcements and reverse DNS provide names. A sleeping device can be missed, and a generic label such as Bonjour can appear when no name is available.

## Source coverage

The signed release uses the tested 6.8 RC3 code with updated version metadata. RC3 integrated this module into the compiled 6.8 RC2 app. The complete RC2 source tree is unavailable here. The Android Studio project at the repository root builds 6.7.

In the RC2 project, place `Presence.java` alongside `Lan.java`. In `Lan.Cycle.begin`, call `Presence.start(this, linkProperties)` immediately after `LocalDiscovery.endpoints`, using the actual LinkProperties parameter name. Keep the existing cycle and device ranking logic.

APK SHA-256 `1fe81d68a4c68235cdeab6f6d63b71e171dac789bd0677e0976bf314281cd430`
