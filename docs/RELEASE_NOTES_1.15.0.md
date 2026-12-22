# RouteForge 1.15.0

- Remember the last selected stop for each route across app restarts.
- Searching by stop name now opens the matching stop directly from the route result.
- Android versionCode 18, versionName 1.15.0, minSdk 21.
- Debug and Release share a signing certificate within each CI run; configure the documented Actions secrets for stable signing across runs.
- CI validates APK package metadata, signatures, certificate equality and hashes; emulator smoke test uses Android API 30 with software CPU emulation fallback.
- Historical schedule source dates do not confirm current service. Physical OPPO A74 testing remains required.
