# RouteForge architecture

## Target architecture (long-term)

```
Jetpack Compose UI
       ↓ events / state
ViewModels (StateFlow)
       ↓ use cases
Repository (single data coordination boundary)
       ├── Local source: Room / SQLite (authoritative)
       └── Remote source: GitHub/GitLab raw files + manifest (optional)

Background work: WorkManager
Markdown import: parser → normalized model → validation → transaction
```

## Local-first data flow
- Reads always come from Room first; network is never required to render a route.
- Successful imports/edits are validated and committed locally in one database transaction.
- Remote sync fetches a manifest and source files, verifies hashes, parses into a staging model, then applies atomically.
- Keep local edits and imported upstream versions distinguishable. Never silently discard a local edit.
- Use WorkManager for durable Android background sync; notifications should be implemented natively.

## Core entities
- `Route`: stable ID, public number/code, display title, origin/destination labels, source metadata.
- `Stop`: stable ID, route ID, sequence/order, name, optional coordinates.
- `Departure`: stable ID, stop ID, local departure time, direction/service label, optional vehicle note, calendar rule.
- `CalendarRule`: known operating days/date exceptions; nullable/unknown when source does not specify them.
- `SourceDocument`: filename, raw Markdown, stated update date, import timestamp, content hash.
- `TimetableVersion`: route ID, version ID, timestamp, source, snapshot and change summary.
- `Favorite`, `Reminder`, `SyncState`.

Do not force a 729 service label into a direction enum: preserve raw labels (`1`, `2`, `740`) until their semantics are confirmed. Preserve route 717 vehicle-registration notes separately from departure time.

## Markdown parser
1. Normalize line endings and Unicode whitespace.
2. Identify route number/title from heading; require explicit route ID.
3. Identify stop sections from headings; keep original stop names.
4. Parse Markdown tables using header aliases (Время, Время отправления, Направление).
5. Accept HH:mm and H:mm; reject invalid times.
6. Preserve additional columns and inline notes (for example vehicle registration).
7. Return structured diagnostics: errors, warnings, ignored lines and source offsets.
8. Never infer weekdays, arrival times, fares, intermediate stops or coordinates.

## Implemented native core and passenger UI (version 1.14.0)

- `app.routeforge.core.Route`, `Stop`, `Departure` and parse diagnostic models.
- A normalized dataset model separates routes, stops, services, trips, ordered stop times and source provenance. `ServiceCalendar.operatingDays = null` means unknown, never "every day".
- `DatasetValidator` checks stable identifiers, duplicate entities, foreign-key references, coordinate pairs/ranges, ISO calendar dates, duplicate exceptions, SHA-256 format, stop sequence order and GTFS service-day times (including values after midnight up to 47:59:59).
- Dataset validation is platform-independent and has JVM tests. It is not yet connected to the WebView importer or a persistent database; no migration or live GTFS import is claimed.
- Deterministic Kotlin Markdown parser for route headings, stop headings and pipe-table schedules.
- Malformed time-like cells produce line-numbered errors; exact duplicate departures produce line-numbered warnings while preserving source rows. The WebView Markdown importer rejects malformed and out-of-range time values and keeps the date stated in the source separate from the local import timestamp, normalizes Markdown-linked dates, supports Russian heading inflections, and preserves notes containing table-like hyphens. Imported labels are escaped at rendering boundaries, and failed local-storage writes restore the last committed snapshot. Import and backup restore replace state transactionally.
- Raw service labels are preserved; the parser does not assign meaning to `1`, `2` or `740`.
- The WebView prototype stores route and stop favorites plus the ten most recently opened stops locally and includes them in validated JSON backups.
- Vehicle annotations in a secondary table cell are retained as notes when prefixed by a dash.
- JVM unit tests cover the route 717 format, route 729 labels and invalid time values.
- The Android launcher now renders a native Kotlin Views interface: route catalogue, route/stop search, stop selector, departure rows, favorites and Markdown document picker. The WebView is not the primary Android renderer. The HTML/PWA remains an independent browser client. The native UI persists original imported Markdown in SQLite and reparses it on startup. Raw documents remain separate from normalized trip entities because Markdown does not establish verified trip/calendar relationships. Route favorites remain in private preferences; stop favorites, history, backup/restore and device-level UI testing remain future work.

## Synchronization contract
A repository may publish `routeforge-manifest.json` with schema version, generated timestamp, and documents containing stable route ID, relative path, SHA-256 and declared update date. Fetch HTTPS only. Verify path constraints and hashes before parsing. Do not execute downloaded content. Apply updates only after selected files validate.

## Security
- No embedded personal access tokens or secrets in HTML or repository.
- The Android shell blocks top-level navigation outside bundled `file:///android_asset/` resources and enables WebView Safe Browsing on supported Android versions.
- The app currently requests no `INTERNET` permission; network synchronization must remain opt-in and must add a reviewed permission boundary when implemented.
- Use least-privilege GitHub tokens in native sync.
- HTTPS only for remote manifests.
- Treat Markdown/JSON as untrusted input; escape rendered text and never inject source HTML.
- Validate imported JSON schema, file size and time values.
- Keep backups user-controlled; clearing data requires confirmation.

## Prototype boundary
The browser app is a portable prototype. Browser storage/notifications vary by browser and deployment context. Browser timers are not a substitute for Android WorkManager/AlarmManager. Direct file:// storage behavior varies.


## SQLite persistence foundation (version 1.12.0; not yet connected to native UI)

- `TransitDatabase` creates a normalized SQLite schema for source documents, routes, stops, services, service exceptions, trips and ordered stop times.
- Foreign keys, uniqueness constraints and indexes protect relationships and common lookups.
- `replaceDataset` validates the full dataset before opening a transaction, then replaces the snapshot atomically. Invalid data leaves the previous database snapshot untouched.
- `readDataset` reconstructs the normalized model and preserves unknown calendars as null.
- Schema upgrades and downgrades fail closed rather than deleting user data. Explicit versioned migrations are required before changing the schema.
- This database foundation is not yet wired into the passenger UI or legacy WebView import/storage. That migration remains a separate, tested stage.


## SQLite document storage (version 1.14.0)

- Database schema version 2 adds `imported_documents` with route ID, source filename, import timestamp and original Markdown.
- Existing schema version 1 databases are upgraded by adding the new table without deleting prior normalized data.
- Markdown is stored as the original source (maximum 5 MiB) and reparsed on startup. It is not converted into fabricated trips or operating-day rules.
- Native imports now use SQLite rather than SharedPreferences.
