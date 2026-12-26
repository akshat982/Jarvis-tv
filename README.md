# J.A.R.V.I.S. TV + WEBVERSE (development build)

## Included
- Android TV-style Compose interface with Home, Study, Games, WEBVERSE and Remote sections.
- Local tablet remote server on port 8765. Keep the TV app open; connect tablet and TV to the same Wi-Fi; open `http://TV-IP:8765` on the tablet.
- Study resource links and a starter family-friendly browser-game directory.
- WEBVERSE search UI that can fetch the upstream public resource list on demand. The upstream project reports 3,586 entries / 109 categories. It is not bundled offline.

## Build
Upload the contents of this folder to the root of a GitHub repository, preserving all paths including `.github/`. Commit to `main`, open Actions, run **Build JARVIS TV APK**, then download the `JARVIS-TV-debug-apk` artifact and extract `app-debug.apk`.

## Important limitations
This is a development starter, not a fully validated finished product. The WEBVERSE source loads over the internet and is not an offline 2,000-site bundle. Remote commands control J.A.R.V.I.S. app sections only, not the entire Sony TV operating system. The remote server is intended for a trusted home Wi-Fi network; do not expose its port to the public internet. The TV app must remain open and Android may restrict background operation. Study/game links are external websites; their content, ads, age ratings, availability and pricing can change. No game portal is guaranteed ad-free or fully free.

A successful GitHub build only confirms compilation. Test on the actual Sony BRAVIA before relying on it. The generated APK is a debug APK, not a signed production release.
