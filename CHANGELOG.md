# Changes

## 6.21 (48) · MOTHER

English conditional notices with measured values, on-device history and a quiet console between relevant events. [Usage and verification](releases/6.21).

## 6.20 (47) · MOTHER

New in 6.20 • MOTHER writes a personal log on your phone while it charges. Enable MOTHER in CFG and set your operator name. Manual generation is available on battery. The new channel shares Qwen3 with WAR ROOM.

## 6.19 (46) · WAR ROOM

Optional channel with on-device Qwen3, a 24-hour report list and schematic globe links. AI CORE manages the model, update schedule, battery limits and optional news notifications.

## 6.18 (45) · Two-way channel navigation

Tap the left half of the background to go back or the right half to advance. Navigation wraps through enabled channels on Home, Flex, live wallpaper and the full-screen preview. Holding to pause and swiping up for apps work as before.

## 6.17 (44) · CRT 83 dock

Removed the bottom gradient, raised edges and label shadows from the CRT 83 dock. Its flat beige keys still follow the housing brightness. Icons, gestures and the Original theme are unchanged.

## 6.16 (43) · CRT 83 dock

The dock keys now use the same beige as the monitor housings. Their brightness follows the existing manual and ambient dimming settings. App icons keep their own colors and labels adjust for contrast. Original and module behavior are unchanged.

## 6.15 (42) · CRT 83

- In CFG → THEMES, CRT 83 now bends the live image of each module independently. The monitor housings, vents, LEDs, striped badge and launcher keys follow the Visual Lab design. The orange power switch is decorative.
- On accelerated Android 13+ surfaces, an AGSL shader renders phosphor glow, scan lines, a sweeping beam, curved reflections and staggered startup. Older devices and software surfaces use a curved bitmap mesh with simplified lighting.
- Original remains the default. Module content, layout, controls, palette preferences and data sources are unchanged.

## 6.14 (41) · CRT 83

- Open CFG → THEMES and select Original (default) or CRT 83. Tap the live preview to enlarge it. Switch back at any time.
- CRT 83 frames the existing Android Canvas drawing with molded bezels, indicator lights, vents and a moving glass reflection. The launcher dock keeps its assigned apps, labels and gestures.
- The new setting is independent of the existing phosphor palette. The same panel renderer serves Home, Flex, the settings preview, wallpaper and the optional lock overlay. The theme adds no network requests, sensors, timers or permissions.

## 6.13 (40) · Adaptive power use

- Choose a frame interval per view. Target 24 fps for globes, transitions and glitches, 12–16 for charts and tickers, and 8 for quiet text. ECO retains its 8 fps cap.
- Request light at 4 Hz for CRT adaptation or the visible lux readout. Use heading sensors for the radar compass and request pressure at 1 Hz during the SYSLOG sampling window. Retain the accelerometer and magnetometer fallback.
- Skip aircraft polling on compact layouts without radar. The full layout keeps its 45-second interval.
- Sample memory and storage every 15 seconds. Refresh the launcher list on package changes, with a fallback if registration fails.
- Reuse compressed public feeds until their original expiry. The new cache excludes agenda, position, watchlists and personal chart requests.
- Optional CFG Deep Sleep suspends location, weather and hinge sensing on screen off and stops active WLAN discovery. Already started transfers can finish. Screen wake restores normal scheduling. Disabled by default.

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
