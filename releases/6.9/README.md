# Orbita 83 · 6.9 stable (29)

[Signed APK](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.9.apk) · [Checksums](https://vvolodyah.github.io/orbita-83/SHA256SUMS.txt)

New in 6.9 • USE shows your most opened apps first and puts the Favorites grid at the bottom. Apps on Home or in Favorites stay out of the ranking until removed from both. Search and slot selection still show all apps.

A → Z and DATE retain their previous layout. Launch counts are preserved.

## Build coverage

The Android Studio project contains the 6.7 base with the updated Home.java and DrawerSections.java. Its version metadata remains at 6.7 because the full 6.8 source tree is unavailable. The signed 6.9 APK preserves the 6.8 build, including WLAN discovery.

For the release, compile the project Java sources with JDK 17 targeting Java 8 and Android 35. Use D8 from build tools 36.0.0 with minimum API 26 on Home.class, Home$1Rows.class and DrawerSections.class with the compiled classes on the classpath. Place the resulting classes.dex in dex/ and extract the original 6.8 classes.dex in the working directory. Run MergeDrawer.java with Android SDK dexlib2 and Guava. It replaces the drawer adapter, its listeners and the sort callback, and adds DrawerSections. Package merged.dex as classes.dex, update the manifest to 6.9 (29), align the APK and sign with the original certificate.

Run AppOrderTest and DrawerSectionsTest with Java assertions enabled.

APK SHA-256 `80a21a71c49695b88b24a3daedcf6bb02d57b67418e20a03dd9bfb3f283b5c8e`
