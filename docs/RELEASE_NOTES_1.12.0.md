# RouteForge 1.12.0

## Native SQLite persistence foundation

- Added a platform SQLiteOpenHelper schema for source provenance, routes, stops, services, service exceptions, trips and stop times.
- Enabled foreign-key enforcement and added indexes for stop-time and route lookups.
- Added validated, transactional whole-dataset replacement.
- Added normalized dataset reconstruction from SQLite.
- Preserved unknown service calendars as SQL NULL and explicit empty calendars as empty sets.
- Database upgrades and downgrades fail closed; no destructive migration is performed.

## Validation and limitations

- CI checks source/asset parity, JavaScript syntax, Android Lint, Kotlin unit tests and Debug/Release APK assembly.
- The SQLite layer is a native persistence foundation and is not yet connected to the WebView importer or passenger UI.
- Existing WebView localStorage data is not automatically migrated in this release.
- Instrumented SQLite rollback/migration tests and the end-to-end import cutover remain next steps.
- Release APK is unsigned unless protected signing configuration is supplied.
