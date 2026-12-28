# Orbita 83 · 6.11 (36)

Enable **SUBSEA / GLOBAL NETWORK** in settings. The optional channel follows NEO in both rotation paths. Each 36-second visit includes three automatic views, with the sequence continuing on later visits. The five views use English in both languages. Existing preferences and permissions are unchanged.

## Reading the globe

- **Global network** groups 527 source features into 521 systems. In the late 2022 snapshot, 456 were listed in service and 65 planned. The sum covers 488 numeric lengths, including planned routes. Countries and territories are distinct source labels. Dashed lines indicate plans at the archive date. Pulses are decorative.
- **Cable profile** rotates among long systems, multi-country connections, Mediterranean routes, recent service dates relative to the archive and local systems. RFS is ready for service. Target dates do not establish completion. The archive does not consistently provide capacity, fiber pairs or present operating status.
- **Local sector** uses the existing valid GPS or fused fix only on device. Distance and initial bearing refer to rounded mapped towns, including planned systems. The dotted line does not identify a subscriber route. Without a valid fix this view is skipped.
- **Cable incidents** uses the [SubTel Forum faults and maintenance feed](https://subtelforum.com/category/cable-faults-maintenance/feed/). English headline rules match named systems to selected reports from the last 30 days. Dates refer to publication. Orange indicates reporting, with no inferred break site or cause. Coverage is incomplete. The feed alone cannot verify physical damage, so no red confirmation is issued. A missing feed is distinct from zero matching items.
- **Internet disruptions** samples up to 500 [Georgia Tech IODA](https://ioda.inetintel.cc.gatech.edu/) country events overlapping the preceding day, displaying recent observations and an extra regional view based on approximate country labels where possible. The marker identifies a country, never a break. The latest global event can include a separate 24-hour BGP visibility series with its own range. Other signals can trigger the event. No per-cable traffic, traffic loss percentage, recovery, baseline or attribution is inferred. IODA data © Georgia Tech Research Corporation. [API documentation](https://api.ioda.inetintel.cc.gatech.edu/v2/).

## Data and implementation

The [TeleGeography archive via Steve Song](https://github.com/stevesong/open_undersea_cable_map/tree/e7903491e73bcac0d0b013b945897d10928483c4) and its adapted map remain [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/), for noncommercial use with attribution and share-alike. The APK includes the [license](../../app/src/main/assets/subsea-license.txt). Run `python3 tools/subsea.py OPEN_MAP_DIR ne_110m_admin_0_countries.geojson` from the project root using [Natural Earth country label coordinates](https://www.naturalearthdata.com/about/terms-of-use/) in the public domain. The builder rounds coordinates to 0.1°, removes consecutive duplicates and groups branches. The reader precomputes spherical points, subdivides long sections and clips at the globe limb. No claim of survey precision is made.

The archive and metadata ship together in the APK. They change only with a reviewed build, since there is no verified equivalent current redistribution license. No recurring map download. The shared app worker and atomic cache check IODA events and one BGP series at most every 30 minutes after success, and SubTel Forum hourly, only when the channel is visible and the screen interactive. Failed checks back off from 5 to 60 minutes. Last valid responses can remain visible with STALE. No new background service or token. The existing app version check is separate.

[World Monitor](https://github.com/koala73/worldmonitor/tree/5feb55bf60c0464fe057ee6ba8108ae6d1dd1491) was reviewed for its geometry simplification, Radar ingestion, IODA and cable-health logic. No code or data copied. Current commercial TeleGeography data and authenticated Cloudflare Radar endpoints are excluded. RIPE Atlas measurements alone do not establish physical cable incidents.

## Verification

Build with JDK 17, SDK 35 and Gradle 8.11.1. Run `gradle -I checks/neo/ui.gradle -Pandroid.useAndroidX=true assembleRelease testReleaseUnitTest`. The offline tests cover rotation, settings, geography, reports and cache. For review, the capture run also used local responses from the public endpoints and a test GPS fix in Italy. The [screenshots](https://vvolodyah.github.io/orbita-83/#subsea) show rendered Android panels. Physical Flip 6, Flex hinge, tablet hardware, carrier routing and on-device energy consumption were not tested.

The release build passed 8 Android unit tests with Robolectric native graphics and 18 Java regression programs. The Android 9 software emulator accepted an in-place install over the signed 6.10.1 APK, retaining UID and first install time. Native graphics samples on the build host averaged 32–34 ms per frame including capture overhead across 720×748, 1080×2400 and 2000×1200. These are host measurements. The frame buffers occupied 2,154,240, 10,368,000 and 9,600,000 bytes respectively.

- APK size changed from 242,774 to 373,980 bytes.
- Signing certificate SHA-256 `c49dc9a427b056ccdda8dbf910ce866e3ada3e2727d8f682c15f6e453ed0623b`
- APK SHA-256 `822d2f221199b9c64a57da60107f5014ab983efb0344e8bcf8df7943179f441b`
