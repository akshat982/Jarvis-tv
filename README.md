# J.A.R.V.I.S. MAX 2.0 — Redesign Candidate

A TV-first Kotlin Android application with a redesigned dark command interface, visible navigation labels, a subject-based Study Centre, a searchable Games Library, and a searchable/category-filtered WEBVERSE directory.

## Included in this revision
- Redesigned TV-oriented shell with focusable navigation and high-contrast cards.
- Overview dashboard with quick access and implementation status.
- Study Centre with a visible subject sidebar and resource search.
- Games Library with search and category controls.
- WEBVERSE with search and category filters.
- Existing local tablet remote retained; it controls app sections only.
- Push-to-talk navigation retained where Android speech recognition is available.

## Important limitations
- The bundled directory is still a starter catalogue, not 2,000+ verified entries.
- The Games Library is a directory of listed game platforms/resources, not a large collection of native games.
- AI integration, gesture recognition, camera input, and full Sony TV-wide control are not implemented.
- The tablet remote uses local-network HTTP and a temporary pairing code. Use only on trusted home Wi-Fi; never expose port 8765 to the public internet.
- Build success does not prove compatibility with every Android/Google TV. Test the APK on the target television and tablet.

## Build
Open GitHub Actions and run **Build JARVIS MAX Android APK**. Download the `jarvis-max-debug-apk` artifact only after the run succeeds. Install the extracted APK on a compatible Android/Google TV for testing.
