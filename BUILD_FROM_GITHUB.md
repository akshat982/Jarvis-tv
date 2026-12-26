# Build from GitHub on a low-spec laptop

1. Extract this ZIP.
2. Upload the *contents* to the repository root, preserving the `.github/workflows` and `app/src/...` folders.
3. Commit to the `main` branch.
4. Open Actions → Build JARVIS TV APK → Run workflow.
5. Download the `JARVIS-TV-debug-apk` artifact and extract `app-debug.apk`.

GitHub Actions performs the build in the cloud, so Android Studio is not required on a 4 GB laptop. The tablet remote requires TV and tablet on the same trusted Wi-Fi and the TV app kept open. Open the IP and port shown in the Remote section from the tablet browser.
