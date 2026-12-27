# J.A.R.V.I.S. MAX — Phase 9 Version 1.0 (initial source build)

This is a first Android TV-oriented source implementation. It is not yet a verified final release.

## Included
- Native Kotlin Android application with a dark cyan J.A.R.V.I.S. dashboard.
- Home, Study, Games, WEBVERSE, Remote, Voice, Command Centre and Settings sections.
- Local JSON catalogue with 20 starter entries and search/filter.
- External website opening via Android intents.
- Push-to-talk Android speech-recognition activity, when available on the device.
- Local tablet remote on port 8765, with a six-digit session pairing code and allowlisted app-section commands.
- GitHub Actions workflow to build and upload a debug APK artifact.

## Not yet implemented or verified
- WEBVERSE has 20 starter entries, not 2,000+.
- AI provider integration is not included.
- The remote controls J.A.R.V.I.S. sections only, not all Sony TV functions.
- Remote transport is plain HTTP on the local network. Use only on trusted home Wi-Fi; never expose port 8765 to the internet. This is a test implementation, not production-grade security.
- No QR pairing, gesture recognition, camera streaming, TV-wide control, or offline speech model is included.
- Not compiled or tested on the target Sony TV or Realme Pad yet.

## Build using GitHub Actions
1. Upload the contents of this folder, including `.github`, to the root of a GitHub repository.
2. Open Actions and run **Build JARVIS MAX Android APK**.
3. Download the `jarvis-max-debug-apk` artifact from a successful run and extract `app-debug.apk`.
4. If the workflow fails, share the exact error from the failed step.

## Test on TV
Install the APK using a trusted USB/file-manager sideload process supported by the TV. Android TV may ask you to permit the file manager to install apps. Menu wording depends on the TV software version.

## Privacy
No analytics, always-on microphone, camera streaming, embedded AI secret, arbitrary shell command, or internet-facing remote endpoint is included.
