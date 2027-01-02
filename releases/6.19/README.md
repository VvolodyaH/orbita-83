# Orbita 83 6.19 (46) · WAR ROOM

[Signed APK](https://raw.githubusercontent.com/VvolodyaH/vvolodyah.github.io/main/orbita-83/Orbita83_6.19.apk) · [Setup and controls](https://vvolodyah.github.io/orbita-83/#war-room)

Android 8 or later. The optional local model requires a 64-bit ARM process. Other ABIs retain the existing launcher and wallpaper. The update uses the same signing certificate as 6.18.

APK SHA-256 `70f82e65d6bd593003555d5784c4f26560ea6c5fc45d1a408f333e0b321b398d`

## Operation and limitations

In CFG, enable WAR ROOM and open AI CORE. Start the download over Wi-Fi if possible. Orbita verifies the 1,107,409,472-byte [Qwen3 1.7B Q4_K_M model](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/tree/d7f544eead698dbd1f15126ef60b45a1e1933222) against its pinned SHA-256. Pause or resume the download in the same dialog. Deleting the model clears the local report cache. The test application uses separate storage.

The channel polls eight English RSS feeds from BBC, Al Jazeera and The Guardian using the existing HTTP reader. Those feeds differ from the ANSA and NASA sources in World News. Publishers and the model host can see network requests. Inference uses only local resources and does not request GPS. Headlines and short excerpts are classified on the device. Only positive classifications undergo a second pass for actor attribution. The code checks names against the text and treats origins separately. Breaking news notifications are off by default. When enabled they require matching reports from different outlets, which may share an original source.

A four-second overview is followed by eight-second report views. Holding the screen pauses channel changes while reports keep cycling. Markers are approximate. Lines connect country labels to reported areas. They do not reconstruct flight paths. Missing geographic information may leave an event without a marker. Publication time is used for age and the 24-hour window. Automated extraction can miss attacks or attribute them incorrectly. Consult original news and official warnings for confirmation.

Refresh defaults to 60 minutes and at most 15 candidate stories per pass. The model runs with two CPU threads by default and is unloaded after each batch. Android scheduling, battery, connectivity and Deep Sleep can delay processing. Turning off online channel data stops automatic retrieval.

## Build and verification

The Gradle project includes the ARM64 library and compatibility libraries. To rebuild with Linux, NDK r27c, CMake and Ninja, set ANDROID_NDK_ROOT and run `bash tools/build-war-native.sh`. The script pins [llama.cpp](https://github.com/ggml-org/llama.cpp/commit/1642219b9d39a152f273ed18627efc509affa075) under MIT. Qwen3 uses Apache 2.0. Both licenses are in the APK assets.

The offline index combines public-domain Natural Earth 1:50m country label positions with a filtered and rounded [GeoNames](https://www.geonames.org/) city list via geonamescache 3.0.2 under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Run `python tools/war-map.py ne_50m_admin_0_countries.geojson geonamescache/data` to regenerate the TSV.

Tested signing, APK packaging, channel traversal across 32,768 optional-channel combinations, map lookup and actor attribution on the host. No physical device testing of this release.
