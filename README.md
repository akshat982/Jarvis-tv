# J.A.R.V.I.S. MAX V3.0

A TV-first Kotlin Android application with a premium dark command-deck interface, Study Centre, searchable Games Library, WEBVERSE directory and local Realme Pad browser remote.

## V3.0 features

- **Persistent favourites:** save/unsave directory entries; saved resources, saved games and favourites have dedicated filters.
- **Recently opened:** stores the last 12 successfully launched website destinations locally and displays them in WEBVERSE.
- **TV navigation:** D-pad Up/Down/Left/Right, OK and Back commands for J.A.R.V.I.S. UI navigation.
- **Tablet pointer:** browser touchpad supports pointer movement, tap/click and drag within the app UI.
- **Remote reliability:** remote worker pool is recreated on each start so the local server can be stopped and restarted in one app session.
- **Compatibility:** Android minSdk API 21. Android APK support does not extend to non-Android platforms such as Samsung Tizen, LG webOS or Roku.
- **Safety:** external links are restricted to HTTP/HTTPS; the remote uses six-digit pairing and should remain on trusted home Wi-Fi.

## Current limits

- The bundled catalogue has **174 entries**, not 2,000+. It is not inflated with fabricated websites.
- Game entries are third-party browser destinations, not native games bundled in the APK. Some sites may include ads, paid features, accounts, regional restrictions or age/content restrictions.
- The tablet remote controls the J.A.R.V.I.S. app UI only; it does not control TV power, volume, channels, settings or other apps.
- The local remote uses HTTP. Keep the pairing code private and never expose port 8765 to the public internet.
- Cloud AI chat, camera-based hand gestures, universal TV control and native Tizen/webOS/Roku apps are not implemented.
- CI success verifies compilation and APK archive integrity, not physical-device testing.

## Build

GitHub Actions uses Java 17 and Gradle 8.9, validates the JSON catalogue, builds the debug APK, verifies the APK archive and uploads the jarvis-max-debug-apk artifact.
