## 6.12.2 (39) · Radio and location

- Limit cell sampling to CELL and Wi-Fi link details to WLAN. Keep the last samples and compare cell identities on the next reading. Intermediate handovers may go unseen.
- Keep optional five-minute device discovery and arrival notices independent of Wi-Fi identifiers.
- Preserve the five-minute retry interval after interrupting a foreground location request. Successful fixes retain the hourly interval.
- Skip rendering the settings preview when scrolled out of view.

Built with Android SDK 35, ECJ, AAPT2 and D8. Verified alignment and signing certificate continuity with 6.12.1. JVM checks passed for position, signal history, release detection, telemetry, steps, Flip, devices, Bonjour and nearby hosts. No physical device test.

APK SHA-256 ad4da61b0033dc6065cefcaa40a649c539f9183816fc1d73db815b87824b50d1
