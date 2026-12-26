# Orbita 83 · 6.9.4 stable (33)

[Signed APK](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.9.4.apk) · [Checksums](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt)

New in 6.9.4 • Long-press a favorite to replace, swap or remove it, or use the same actions as in Other Apps. Open the app, view app info, manage notifications, share its Play Store link or uninstall a non-system app.

A → Z and DATE retain their previous layout. Launch counts are preserved.

## Build coverage

The Android Studio project contains the 6.7 base with the updated Home.java, DrawerSections.java and DrawerMenu.java. Its version metadata remains at 6.7 because the full 6.8 source tree is unavailable. The signed 6.9.4 APK preserves the 6.8 build, including WLAN discovery.

For the release, compile the project Java sources with JDK 17 targeting Java 8 and Android 35. Use D8 from build tools 36.0.0 with minimum API 26 on Home.class, Home$1Rows.class, DrawerSections.class and DrawerMenu.class with the compiled classes on the classpath. Place the resulting classes.dex in dex/ and extract the original 6.8 classes.dex in the working directory. Run [MergeDrawer.java](MergeDrawer.java) with Android SDK dexlib2 and Guava. It replaces the drawer adapter, the app action methods, their listeners and the sort callback, and adds DrawerSections and DrawerMenu. Package merged.dex as classes.dex, update the manifest to 6.9.4 (33), align the APK and sign with the original certificate.

Run DrawerMenuTest, AppOrderTest and DrawerSectionsTest with Java assertions enabled.

APK SHA-256 `28807190daecbf0170c4e74df2d5b9fb82f839cda1a480bd016aa8e0d04817d2`
