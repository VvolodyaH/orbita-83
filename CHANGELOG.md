# Changes

## 6.12.2 (39) · Radio and location

- Limit cell sampling to CELL and Wi-Fi link details to WLAN. Keep the last samples and compare cell identities on the next reading. Intermediate handovers may go unseen.
- Keep optional five-minute device discovery and arrival notices independent of Wi-Fi identifiers.
- Preserve the five-minute retry interval after interrupting a foreground location request. Successful fixes retain the hourly interval.
- Skip rendering the settings preview when scrolled out of view.

## 6.12.1 (38) · SUBSEA

- Show orange cables in all five views. Increase background line width and opacity while keeping selected routes brighter and planned routes dashed.

## 6.12 (37) · Public IP / GEO

- Added an optional English channel with an estimated network exit, VPN transport indicator and in-memory cache shared across Home, Flex and wallpaper.
- A held background pauses the automatic channel timer while animations continue. Release or cancel resumes the remaining time. Swipe up and tap CFG for settings.
- Existing channel IDs, icon gestures and preferences are retained.

## 6.11 (36) · SUBSEA — Global Network

- Optional English channel in the launcher and wallpaper with offline 2022 cable routes, profiles and local distance calculations.
- Separate cached SubTel Forum reports and Georgia Tech IODA observations. No new permission or background service.
- Existing channel numbers and startup preferences are preserved.

## 6.10.1 (35)

- NEO always uses English, including its settings description and SYSLOG messages. Other channels retain their language preferences.
- Recorded Fireball reports within 200 km receive a dated NEARBY EVENT label. Surface distance uses the existing device fix locally. No additional permissions, requests or notifications.

## 6.10 (34) · NEO — Planetary Defense

- Added an opt-in automatic channel after the radio channels in the launcher and after Earth in wallpaper rotation. Existing channel IDs and preferences stay unchanged.
- Added NASA/JPL CAD, Sentry, Scout, Fireball and Horizons retrieval, local cache, geocentric vector interpolation and a shared NAV globe renderer.
- Added English and Italian telemetry and a SYSLOG status line.
- Restored the complete 6.8 WLAN source and integrated Presence with the 6.9.4 drawer. [Build notes and verification](releases/6.10)

## 6.9.4 (33)

[Shared app actions in the favorites and Other Apps menus](releases/6.9.4).
