# J.A.R.V.I.S. MAX

## V31.0.0 — Gesture, Games & Offline Assistant Upgrade

- Expanded tablet camera gesture control: open-palm activation, fist/back, pinch/select, thumbs-up/home, thumbs-down/settings, one-finger/study, V-sign/Webverse, three-finger/games, two-open-palms/home, and directional swipes.
- Added four native offline games: Connect Four, Word Hangman, Space Quiz and Number Hunt. Thirteen native games are now bundled across the two game screens.
- Expanded the offline assistant with additional school science, space, computing, robotics and maths explanations, plus simple arithmetic calculations.
- No paid API or large on-device AI model added. Assistant remains a lightweight curated offline helper.

Camera gesture tracking runs on the tablet and sends gesture commands only. It requires a supported browser, camera permission, local HTTPS remote, and internet access to load MediaPipe from its public CDN. Hardware testing on physical TVs/tablets remains necessary.

V30.0 — Offline Play, Webverse 450 & Tablet Gestures

- Adds nine native offline mini-games: Tic-Tac-Toe, Memory Match, Science Quiz, 2048, Simon Sequence, Math Sprint, Word Scramble, Reaction Test and Space Dodger.
- Expands the offline helper with more curated science, space, computing and maths answers.
- Expands Webverse from 232 to 450 curated destinations and adds purpose filters for AI/research, robotics/electronics, 3D/animation, audio/music and productivity.
- Adds text-command fallback when Android speech recognition is unavailable.
- Adds HTTPS tablet remote with on-device camera hand tracking: open palm to activate, pinch to select, fist to go back, and swipes for directional navigation. Camera frames stay on the tablet; only gesture commands are sent to the TV.
- Webverse remains 232 bundled destinations; no unverified links are added to inflate the count.
- Microphone recognition and spoken replies still depend on Android speech-recognition and TextToSpeech services.
- Camera gesture mode requires tablet Chrome with camera permission and an internet connection for the MediaPipe library on first load. The local HTTPS server uses a self-signed certificate; accept the warning only on the trusted home Wi-Fi.
- Physical TV testing remains outstanding.

## V29.0 — Intelligence & Discovery Foundation

- Adds offline spoken intent routing for navigation and targeted Webverse / Games searches, plus spoken confirmations when Android text-to-speech is available.
- Expands the bundled directory from 227 to 232 unique destinations across learning, science, coding, creator resources, puzzles, geography and games.
- Keeps the existing same-Wi-Fi tablet/browser remote with pairing-code protection and app-only controls.
- The assistant intent layer is local command understanding, not a generative AI model. No cloud AI API is configured.
- Website pricing, ads, account requirements and availability may change; check each destination's terms.
- Physical TV compatibility testing remains required.

# J.A.R.V.I.S. MAX V29.0

## V26.0 — Redline Gamer Edition

- New dark gamer interface with red highlights and restrained electric-blue details.
- Expanded Games Library with 17 additional unique browser-game destinations across chess, board games, arcade, geography, puzzles, maths and creative play.
- About page identifies the creator as Akshat Arora.
- Voice navigation adds an English (India) recognition hint, partial-result feedback, a manual Start Listening action and clearer microphone/speech-service troubleshooting.
- Corrected stale V20/V25 labels and updated Android version to 26.0.0 / versionCode 26.
- Games remain browser destinations, not bundled native games. Some sites may show ads, require accounts or offer optional purchases.
- Voice depends on a supported microphone and Android speech-recognition service; the app cannot enable missing hardware or silently install a speech provider.



## V24.0 — Release Notes & Update Details

- Update checks now verify that the latest GitHub release includes an APK asset before offering the download.
- Update prompts include a concise preview of the published release notes.
- Settings manual checks distinguish an available update, an up-to-date install and a failed network check.
- Preserves the V23 release checker and normal Android installation confirmation; no silent install is claimed.
- Updated Android version to 24.0.0 / versionCode 24.


## V23.0 — Update Centre

- Checks the public GitHub Releases feed when the app opens and can show a notification when a newer version is available.
- Adds a manual Check for Updates action in Settings.
- Opens the stable latest-APK download address when the user chooses to update.
- Android displays its normal installation confirmation; ordinary apps cannot silently install APK updates.
- In-place updates require the new APK to use the same signing certificate as the installed app. The current CI debug signing setup is not yet a guaranteed persistent signer; see the release notes before relying on seamless updates.
- Updated Android version to 23.0.0 / versionCode 23.


## V22.0 — Study Plan & Learning Progress

- Added a six-pathway Study Plan to Study Centre: Maths, Science, Physics, Coding & AI, Exam Preparation and Reading.
- Mark pathways complete using TV remote focus controls or touchscreen; progress count and bar update immediately.
- Saves progress locally on the TV and restores it when Study Centre is reopened.
- Includes a reset action for the study checklist.
- Updated Android version to 22.0.0 / versionCode 22.

## V21.0 — Dashboard Research Quick Resume

- Added a Science Research reading-list panel to Overview.
- Saved NASA/JPL stories can be reopened directly from the TV dashboard.
- Shows the saved count and a shortcut to the full Science Research desk.
- Keeps the reading list local to the device and preserves existing research and workspace features.
- Updated Android version to 21.0.0 / versionCode 21.

## V19.0 — Science Research & Creator About

- Added a dedicated Science Research page that fetches NASA Science, NASA News and NASA JPL RSS updates when opened, with manual refresh and links to original articles.
- Added source attribution, feed availability status and privacy-conscious editorial notes. Live updates require internet access; no NASA API key is needed.
- Added an About page describing the creator's shared interests and project themes without publishing private identifiers.
- Added voice navigation for Science Research and About.
- Updated Android version to 19.0.0 / versionCode 19.
- Preserves V18 dashboard shortcuts and favourites, V17 Games Library 2.0 and the permanent latest APK URL.

## V18.0 — Command Dashboard 2.0 — Games Library 2.0 & Stable TV Download

- Reworked Games Library with multi-word, relevance-ranked search across titles, descriptions, genres and website addresses.
- Added quick category filters, category counts, saved-game discovery and remembered category selection.
- Added a permanent direct APK download address that points to the newest release: https://github.com/akshat982/Jarvis-tv/releases/latest/download/JARVIS-MAX-latest.apk.
- Release automation now publishes both versioned APKs and the same JARVIS-MAX-latest.apk asset on each release, keeping the direct URL stable through future versions.
- Updated Android version to 17.0.0 / versionCode 17.

## V16.0 — Study Centre 2.0 & Direct TV Download

- Added quick learning pathways for Mathematics, Science Experiments, Physics, Coding & AI, Exam Preparation and Reading.
- Added a local Study Collection summary showing how many destinations are saved on this device.
- Improved Study Centre topic search to match all words across resource names, descriptions, categories and website addresses, then rank results by relevance.
- Added a direct TV APK download shortcut in Settings, opening the public GitHub Releases page.
- Added an automated GitHub Release workflow that builds and publishes the V16 debug APK as a downloadable release asset after V16 is merged into main.
- Preserved V15 Smart Command Bar, recent activity, Webverse discovery, voice privacy, Android TV navigation and Device Remote.
- Updated Android version to 16.0.0 / versionCode 16.



## V13.0 highlights

- Webverse remembers the last purpose collection selected on this device and restores it when reopened.
- The saved collection is validated against the current collection list; unknown or outdated values safely fall back to All Websites.
- Updated visible build labels and Android version to 13.0.0.

## V12.0 highlights

- Webverse remembers the selected access filter on this device, so the preferred view is restored when the section is reopened.
- Purpose collections and access filters now show clearer selected and keyboard-focus states for TV remote navigation.
- Updated visible app build labels to V12.0 and Android version to 12.0.0.
- Preserves V11 access filtering, V10 task shortcuts and relevance-ranked search, and the 210-entry directory.



A TV-first Kotlin Android app with a mixed study, gaming and device dashboard, a contextual Command Centre, foreground voice navigation and a responsive multi-device browser remote.

## V11.0 highlights

- Added Webverse access filters: All Access, Free, and Free tier / varies.
- Search and purpose collections can now be combined with access filters.
- Results show the number of matching destinations and the active collection/access filter.
- Preserves the 210-entry catalogue and V10 task shortcuts with relevance-ranked search.
- Updated Android app version to 11.0.0.

## V10.0 highlights

- Webverse task shortcuts let users start searches for thumbnails, video editing, animation, coding, science study and business planning.
- Search now ranks matches by relevance across names, categories, descriptions and website addresses, and supports multi-word queries.
- Added 13 reviewed destinations for vector design, drawing, video/motion editing, interactive stories, animation, pixel art, coding practice and licensed media.
- Pricing labels distinguish fully free resources from free tiers or resources with varying licence/access terms.
- Android app version 10.0.0.

## V9.0 highlights

- Study Centre subject navigation now shows catalogue counts and adapts its sidebar width to display size.
- Games Library provides clearer collection descriptions, saved-game empty states and safer destination guidance.
- Resource cards use a clearer price/access chip, improved spacing and accessibility descriptions.

## V8.0 highlights

- Premium information cards with accent rails, clearer title hierarchy and category chips.
- Responsive Overview world cards and quick-launch grid for wide TV, medium and narrow displays.
- Android app version 8.0.0.

## V7.0 highlights

- **Expanded Webverse:** 197 curated website destinations, up from 177, including additional India-focused study resources, science simulations, AI/coding learning, creator software and STEM games.
- **Study Centre pathways:** added Physics & Experiments, AI & Robotics and Exam & Textbooks collections, with URL-aware search and alphabetical results.
- **Games Library:** added a STEM & Learning collection for science and educational game destinations.
- **Quality:** existing favourites, recent history, voice navigation and Device Remote are retained.

## V5.0 highlights

- **Mixed Overview:** a combined Study Lab, Play Arena and Device Hub dashboard with pencil, ruler, compass, PC, game, ping-pong and connected-device motifs.
- **Contextual Command Deck:** each section has an explanation and practical actions. Command Centre reports the app's version, local directory, favourites, history, voice status, remote status and supported controls.
- **Foreground voice assistant:** requests microphone permission and automatically listens while the app is open and active, when enabled and when a compatible Android speech-recognition service is available. It supports spoken navigation for Overview, Study Centre, Games, Webverse, Device Remote, Voice, Command Centre and Settings. It pauses when the app leaves the foreground and can be paused manually.
- **Device Remote:** renamed from Tablet Remote. The built-in browser remote is designed for phones, tablets, laptops and desktops with a modern browser on the same trusted Wi-Fi network.
- **Responsive remote page:** redesigned pairing screen, device-aware layout, quick navigation, D-pad, touchpad pointer and keyboard support. D-pad/OK is the fallback when pointer injection is not supported by a TV.
- **Webverse:** 210 bundled destinations, purpose-led collections, search, favourites and recently opened history.
- **TV navigation:** Android TV Leanback launcher entry, optional touchscreen and microphone features, D-pad focus navigation and adaptive layouts.

## Android TV / Xiaomi Mi TV compatibility

The APK targets Android 5.0 (API 21) and includes the Android TV Leanback launcher category. It is intended for compatible Xiaomi Mi TV models running Android TV or Google TV, and Sony BRAVIA Android/Google TV models. V16 publishes a public APK asset on GitHub Releases so a compatible TV browser can download it directly; a USB pen drive is not required when the TV supports browser downloads and package installation. Actual compatibility depends on the exact model, firmware, browser and Android TV implementation. It does not run natively on Xiaomi TVs using a non-Android operating system.

## Important limits and privacy

- Voice requires microphone permission and a compatible speech-recognition service. Recognition runs only while the app is in the foreground and voice is enabled; it is not a hidden background recorder. Some TVs have no supported microphone or speech service.
- The catalogue contains **210 entries**, not 2,000+. Some destinations are free-tier, ad-supported or freemium; pricing, accounts, regional availability and features can change.
- Game listings are browser destinations, not native games bundled in the APK.
- The Device Remote controls the J.A.R.V.I.S. MAX app UI only. It does not control TV power, volume, channels, system settings or other apps.
- The local remote uses HTTP on the home LAN. Use trusted Wi-Fi only; never expose port 8765 to the public internet.
- Cloud AI chat, camera-based hand gestures, universal TV control and native apps for Tizen, webOS or Roku are not implemented.
- CI success verifies compilation, catalogue validation and APK archive integrity. It does not replace physical testing on a Mi TV or BRAVIA.

## Build

GitHub Actions uses Java 17 and Gradle 8.9, validates the JSON catalogue, builds the debug APK, verifies the APK archive and uploads the `jarvis-max-debug-apk` artifact.
