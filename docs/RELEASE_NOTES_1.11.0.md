# RouteForge 1.11.0

## Native data foundation

- Added a normalized, platform-independent Kotlin dataset model for routes, stops, services, trips, ordered stop times and source provenance.
- Added explicit service calendars and date exceptions. Unknown operating days remain unknown; they are never inferred as daily service.
- Added deterministic integrity validation for duplicate IDs, missing references, stop order, service-day times, calendar dates, coordinates and SHA-256 metadata.
- Added JVM tests for valid datasets, malformed references, chronology errors, duplicate calendar exceptions and GTFS times after midnight.

## Important scope note

This release establishes the native domain model and validator. The current WebView interface, Markdown import flow and localStorage persistence have not yet been migrated to this model or to SQLite/Room.
