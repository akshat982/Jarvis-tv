# J.A.R.V.I.S. MAX V4.0

A TV-first Kotlin Android app with a redesigned command deck, purpose-led Webverse discovery, Study Centre, Games Library and a local browser remote for a second-screen tablet.

## V4.0 highlights

- **Refined command interface:** upgraded card styling, clearer hierarchy, module explanations and screen-size-aware navigation widths.
- **Context in every module:** Study, Games, Webverse, Remote, Voice, Command Centre and Settings explain their purpose, how to use them and important limitations.
- **Webverse discovery:** 177 bundled destinations with collections for Student Learning, Science, Maths, Reading, Coding & AI, Video & Editing, Thumbnails & Graphics, Script & Planning, Creator Tools, Business & Crafts, Geography & History, Games & Puzzles, Favourites and Recently Opened.
- **Creator and business resources:** adds Adobe Express Free Video Editor, Grow with Google India and Google Business Profile. Their free plans/services and eligibility may vary; listings are labelled accordingly.
- **Saved items and history:** favourites and the last 12 recently opened destinations persist locally and V4 keeps the V3 preferences store.
- **TV navigation:** Android TV Leanback launcher entry, optional touchscreen, D-pad focus navigation, selectable controls and touchpad pointer support.
- **Second-screen remote:** pair a Realme Pad or other browser-enabled device on the same trusted Wi-Fi network. It controls J.A.R.V.I.S. MAX app navigation only.
- **Adaptive layout:** navigation and Webverse panels adjust their widths/heights to the available screen dimensions.

## Android TV / Xiaomi Mi TV compatibility

The APK targets Android 5.0 (API 21) and includes the Android TV Leanback launcher category. It is intended for Xiaomi Mi TV models running Android TV or Google TV, as well as Sony BRAVIA Android/Google TV models. Actual compatibility depends on the exact model, firmware, available browser and Android TV implementation. Sideloading and physical testing on the target TV are still required. This APK does not run natively on Xiaomi TVs using a non-Android operating system.

## Current limits

- The catalogue contains **177 entries**, not 2,000+. It is not inflated with invented sites.
- Some destinations are free-tier, ad-supported or freemium; their pricing, account requirements, regional availability and features can change.
- Game listings are browser destinations, not native games bundled in the APK.
- The tablet remote controls the J.A.R.V.I.S. MAX app UI only. It does not control TV power, volume, channels, system settings or other apps.
- The local remote uses HTTP on the home LAN. Use trusted Wi-Fi only; never expose port 8765 to the public internet.
- Cloud AI chat, camera-based hand gestures, universal TV control and native apps for Tizen, webOS or Roku are not implemented.
- CI success verifies compilation, catalogue validation and APK archive integrity. It does not replace physical testing on a Mi TV or BRAVIA.

## Build

GitHub Actions uses Java 17 and Gradle 8.9, validates the JSON catalogue, builds the debug APK, verifies the APK archive and uploads the `jarvis-max-debug-apk` artifact.
