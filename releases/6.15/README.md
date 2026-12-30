## 6.15 (42) · CRT 83

- In CFG → THEMES, CRT 83 now bends the live image of each module independently. The monitor housings, vents, LEDs, striped badge and launcher keys follow the Visual Lab design. The orange power switch is decorative.
- On accelerated Android 13+ surfaces, an AGSL shader renders phosphor glow, scan lines, a sweeping beam, curved reflections and staggered startup. Older devices and software surfaces use a curved bitmap mesh with simplified lighting.
- Original remains the default. Module content, layout, controls, palette preferences and data sources are unchanged.

[Download the signed APK](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.15.apk)

Android 8 or later. Built with Android SDK 35, ECJ, AAPT2 and D8. The signing certificate matches 6.14. Installation is manual.

APK SHA-256 `528af4731f40184ba8e90bd02e96a6ce45e146d253262e725d3e2510255c7835`

Validation included JVM checks and Android 35 Robolectric tests with native graphics. The tests cover shader compilation and display list recording, software rendering, unchanged module bounds, theme persistence, Home and wallpaper tap order, and pixel equality when switching back to Original at a fixed clock. No physical device testing.
