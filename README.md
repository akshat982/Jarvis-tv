# J.A.R.V.I.S. MAX — Phase 9 upgrade branch

A TV-first Kotlin Android application for Sony/Google TV-style navigation, with an upgraded dark command-deck interface, a searchable Games Library, WEBVERSE directory and a local Realme Pad browser remote.

## Today's implementation scope

- **Premium interface:** refreshed black/navy and cyan command-deck styling, high-contrast navigation, active-section indication, focus feedback for TV remotes, quick-launch tiles and dashboard metrics.
- **Games Library:** expanded the bundled directory to 174 total entries, including 50 additional game and game-platform listings. Games are grouped into Puzzle & Logic, Board & Strategy, Geography & Trivia, Word & Quiz, Casual & Arcade, Learning Games and Game Platforms, with search and filters.
- **Realme Pad remote:** responsive browser remote page, six-digit pairing, local-network section commands, bounded worker pool, request/header limits, pairing-attempt throttling and clean server shutdown.
- **Reliability:** validates catalog records before displaying them, validates destination URLs before opening, catches missing-browser/open failures, uses a cryptographically generated six-digit pairing code and validates the JSON catalog and APK archive in CI.

## Important limits

- The bundled directory currently has **174 entries**, not 2,000+.
- The additional game listings are third-party websites and game platforms, not native games installed inside this APK. Some destinations show advertisements, have paid features, require an account, or may have age/content restrictions. Review the destination before opening.
- The tablet remote controls **J.A.R.V.I.S. app sections only**. It is not a full Sony TV remote and does not control volume, channels, power, or other TV system functions.
- The remote uses **HTTP on the local network** because it is a small LAN prototype. Use it only on trusted home Wi-Fi, keep the six-digit code private, and never port-forward or expose port 8765 to the public internet.
- Camera gestures, continuous camera/microphone input, AI chat, and full TV-wide control are not implemented in this scope.
- A successful CI build confirms compilation and APK packaging only. It does not prove usability on the target BRAVIA or Realme Pad. Test the APK on both devices before treating it as a release.

## Build

The GitHub Actions workflow builds the Android debug APK with Java 17 and Gradle 8.9, validates catalog.json, verifies the produced APK archive, and uploads jarvis-max-debug-apk.
