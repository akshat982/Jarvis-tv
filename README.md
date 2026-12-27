# J.A.R.V.I.S. MAX — Phase 9 upgrade branch

A TV-first Kotlin Android application with a dark command interface, visible navigation, a subject-based Study Centre, searchable Games Library and a categorized WEBVERSE directory.

## Improvements in this branch
- Reworked WEBVERSE into a searchable directory with a persistent, clearly labelled category sidebar.
- Reworked Games Library into a searchable catalogue with game-type navigation for puzzles, chess/strategy, geography, casual titles and game platforms.
- Expanded the bundled catalogue from 20 to 124 entries across study, science, maths, English, books, coding, design, geography, history, social studies and games.
- Preserved the existing TV-oriented shell, Study Centre subject navigation, local tablet section remote and push-to-talk section navigation.

## Honest scope
- 124 entries are bundled in this branch. This is an expanded starter directory, **not** the requested 2,000+ directory.
- The Games Library lists web resources and platforms; it does not contain hundreds of native games.
- Pricing labels are indicative. Some services have ads, paid tiers, optional paid certificates or changing availability. Check the destination site's current terms.
- AI integration, gesture recognition, camera input and full Sony TV-wide control are not implemented.
- The tablet remote currently navigates J.A.R.V.I.S. sections only. It uses local-network HTTP and a temporary six-digit code. Use it only on trusted home Wi-Fi; do not expose port 8765 to the public internet.

## Build and test
The pull request runs the GitHub Actions debug APK workflow. A green CI build confirms compilation and packaging only; it does not prove the app works correctly on the target Sony BRAVIA or Realme Pad. Install and test on both devices before treating this as a release.
