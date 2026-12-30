# J.A.R.V.I.S. MAX V30.0 — Offline Play & Assistant Foundation

V30 adds three small native mini-games inside the APK:
- Tic-Tac-Toe (two local players)
- Memory Match
- Five-question Science Quiz

It also adds an offline help chat for J.A.R.V.I.S. MAX features and a text-command fallback when Android speech recognition is unavailable.

## Honest capability boundaries
- The offline help chat is a curated local response engine, not a full generative conversational AI. A true general-purpose AI needs a capable on-device model (large storage/RAM and model runtime) or an external AI service/API. Neither is bundled in this lightweight APK.
- The microphone speech-to-text feature still relies on an Android speech-recognition service. Text commands remain available without it.
- Spoken responses use Android TextToSpeech when installed. The UI and text responses work without TTS.
- Webverse currently has 232 bundled destinations. This release does not claim 2,000; a verified 2,000-site catalogue needs systematic source validation and ongoing link checks.
- The browser game directory remains online destinations, but the three mini-games above are native and offline.
- Physical testing on Sony BRAVIA and Xiaomi/Mi TV hardware is still required.

Android versionName: 30.0.0
Android versionCode: 30
