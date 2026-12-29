## 6.13 (40) · Adaptive power use

- Choose a frame interval per view. Target 24 fps for globes, transitions and glitches, 12–16 for charts and tickers, and 8 for quiet text. ECO retains its 8 fps cap.
- Request light at 4 Hz for CRT adaptation or the visible lux readout. Use heading sensors for the radar compass and request pressure at 1 Hz during the SYSLOG sampling window. Retain the accelerometer and magnetometer fallback.
- Skip aircraft polling on compact layouts without radar. The full layout keeps its 45-second interval.
- Sample memory and storage every 15 seconds. Refresh the launcher list on package changes, with a fallback if registration fails.
- Reuse compressed public feeds until their original expiry. The new cache excludes agenda, position, watchlists and personal chart requests.
- Optional CFG Deep Sleep suspends location, weather and hinge sensing on screen off and stops active WLAN discovery. Already started transfers can finish. Screen wake restores normal scheduling. Disabled by default.

Built with Android SDK 35, ECJ, AAPT2 and D8. APK alignment and signing certificate continuity with 6.12.2 verified. Twelve JVM checks passed including power policy, cache expiry and corruption, update detection, position and Flip logic. No physical device or battery measurements.

APK SHA-256 4a4f29ab227fcbc252ecf3f2a5068f89a06993944e9a174b447fd4f5520a6bd2
