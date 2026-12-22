# RouteForge 1.14.0

## Native storage and passenger UI
- Native Markdown imports are stored in SQLite instead of private SharedPreferences.
- Added SQLite schema version 2 with an explicit non-destructive v1→v2 migration.
- Original Markdown, source filename and import timestamp are retained; the source is reparsed on startup.
- Kept raw timetable documents separate from normalized trip/calendar entities to avoid inventing service semantics absent from Markdown.
- Refreshed the native home screen with clearer visual hierarchy, a branded header and rounded route cards.

## Validation and scope
- Android minimum remains API 21; import size remains capped at 5 MiB.
- Favorites remain in private preferences; stop favorites, history, backup/restore and full device accessibility checks are still planned.
- Historical timetable source dates do not establish current service.
- Release APK remains unsigned unless protected signing is configured.
