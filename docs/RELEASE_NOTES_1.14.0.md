# RouteForge 1.14.0

- Native Markdown imports are stored in SQLite instead of SharedPreferences.
- First launch migrates valid legacy Markdown records and removes their preference copies only after successful persistence.
- SQLite schema v2 adds imported source documents with a non-destructive v1→v2 migration.
- The home screen has a refreshed branded header and route cards.
- Android versionCode 17, versionName 1.14.0, minSdk 21.
- CI verifies APK signatures, package metadata and SHA-256 hashes before publishing artifacts.
- Debug APKs use the CI-generated Android debug key and are not guaranteed to update across separate CI runs. Release APKs remain unsigned unless a protected signing key is configured. For repeatable updates, configure a private signing key in GitHub Actions secrets.
- Physical installation on OPPO A74 and accessibility testing remain to be completed.
- Source timetable dates are historical and do not confirm current service.
