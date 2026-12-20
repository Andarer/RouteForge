# RouteForge 1.1.0

**Status:** development build; release artifacts are produced by CI after tests pass.

## Highlights
- Added the first native Kotlin timetable domain layer: route, stop, departure and parser diagnostics.
- Added a deterministic Markdown parser for the current RouteForge timetable source format.
- Added JVM unit tests for route 717, route 729 service labels and invalid times.
- Aligned Java and Kotlin compilation to JVM 17, fixing the CI build failure caused by mismatched bytecode targets.
- Increased Android versionCode to 2 and versionName to 1.1.0.
- Added schema-versioned JSON backup exports and stricter validation of restored and persisted data.
- Rejects duplicate route IDs, malformed timetable times and oversized backup datasets.
- Escapes service labels in rendered filter controls.
- Keeps the Android 5.0 (API 21) minimum target.

## Known boundaries
- The Android UI is still a WebView hosting the bundled HTML/JavaScript interface.
- Kotlin parser is not yet connected to the Android import screen.
- SQLite/Room persistence, native navigation and native reminders are not part of this release.
- CI release APK is unsigned until a protected signing key is configured. The debug APK is signed by the Android debug key and is intended for testing only.
- Timetable source documents are historical snapshots; the app does not claim that a service is currently operating.

## Validation
CI runs:
- Python source and asset parity checks.
- Kotlin JVM unit tests.
- Debug and release APK assembly.

Manual device testing is still required for file selection, persistence, screen rotation and installation on supported Android versions.
