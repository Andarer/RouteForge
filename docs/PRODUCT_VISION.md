# RouteForge — product vision

## Product statement

RouteForge is an offline-first route discovery and journey planning platform. It helps a passenger understand where a service goes, when it departs, where to board, and how to combine available services into a practical trip. The product must distinguish published timetable facts from live operational information and user observations.

## Product principles

1. **Offline by default.** Route search, saved journeys, downloaded schedules and favourites work without a network.
2. **Evidence before confidence.** Every timetable carries its source, publication/update date, import time and freshness status. Unknown data remains unknown.
3. **A route is more than a list of times.** Model stops, ordered stop sequences, directions, service calendars, exceptions and source provenance independently.
4. **Passenger-first.** A user should reach the next useful departure in two or three taps.
5. **Accessible and resilient.** Large touch targets, readable contrast, screen-reader labels, low-memory operation and Android 5.0+ compatibility.
6. **No fake live data.** GPS vehicle tracking, delay estimates, fares and availability must only appear when supported by a trustworthy provider or clearly labelled user reports.
7. **Portable data.** Open, documented JSON and Markdown formats; user-owned import/export; no mandatory account.

## Product surfaces

### Passenger app
- Nearby stops and route discovery, with explicit location permission and manual search fallback.
- Stop departure board with direction, service label, calendar applicability and source freshness.
- Journey planner: origin → destination, direct and transfer options, walking links between stops, transfer buffer and accessible filters.
- Saved places, favourite routes/stops and journey shortcuts.
- Departure reminders with configurable lead time and native Android notifications.
- Offline map packs and stop/route diagrams where licensed or locally available.
- Shareable trip details and printable timetable views.
- Ukrainian and Russian interface first; architecture prepared for additional locales.

### Data and trust
- Route, direction, stop, stop sequence, trip/departure, service calendar, exception, operator, source document and revision models.
- Data-quality diagnostics for duplicate IDs, invalid time values, orphan stops, inconsistent sequences and overlapping service labels.
- Provenance and per-field confidence; show "not specified" rather than inventing a value.
- Change history and rollback for imported timetable revisions.
- User-submitted corrections stored as proposals, never silently promoted to official data.

### Data publishing and administration
- Markdown/CSV/GTFS import adapters.
- Versioned JSON interchange and signed/hash-verified manifest for remote updates.
- Validation preview before import, conflict resolution and atomic commit.
- A future maintainer console for reviewing sources and publishing revisions.

## Target architecture

- Android: Kotlin, native UI (Compose when the supported dependency baseline allows it), lifecycle-aware state, Room/SQLite, WorkManager and Android notification APIs.
- Domain: platform-independent Kotlin models and use cases for timetable parsing, search, journey planning and validation.
- Data: repository boundary with local database as read authority; remote repositories are optional update channels.
- Web/PWA: independently usable client over the same versioned data contract; never treat browser local storage as the canonical database.
- Interchange: versioned JSON schema; GTFS adapter where a real feed exists; Markdown remains a human-readable source format.
- Maps: provider abstraction; offline cached geometry only where source/licensing permits.
- Security: least privilege, HTTPS, validated untrusted imports, no secrets in client code, explicit location consent.

## Delivery stages

### Passenger MVP — first usable slice (1.4.0)
- Refresh the mobile-first visual system with larger touch targets, adaptive cards and clearer hierarchy.
- Keep route discovery, stop selection, favourites, timetable lookup and local import/export available in a compact navigation model.
- Show the next five scheduled departures across saved routes and stops, including next-day departures after the final daily service.
- Search stop names separately from route titles and open the exact matching stop timetable directly.
- Distinguish timetable values from confirmed operating-day and live-service information.
- Keep web prototype and Android-bundled asset byte-identical and validate this in CI.

### Foundation — current
- Keep recent stop history locally and validate it during backup restore.
- Strengthen parser diagnostics for malformed time values and exact duplicate departures.
- Improve passenger discovery with stop-first search and next-day timetable continuity.
- Preserve current route 717 and 729 source documents.
- Stabilize parser and import validation.
- Correct app version metadata and build artifact naming.
- Establish automated validation for web and Android assets.

### Passenger MVP
- Native route/stop/departure screens.
- Search by route number, route title and stop name.
- Favorites and saved places.
- Robust local database and migrations.
- Offline-first data repository and backup/restore.
- Service-day labels only where source data provides them.

### Journey planning
- Explicit stop sequence and direction model.
- Direct trip search and transfer graph.
- Transfer buffer and walking connection support.
- Journey save/share.

### Intelligence and live integrations
- Optional schedule update service with hashes and revision history.
- Live vehicle positions and delay feeds only when provider coverage and terms allow.
- User reports with timestamps, expiry and confidence labels.
- Notifications and commute shortcuts.

### Ecosystem
- GTFS import/export, operator publishing tools and public data API.
- Multi-region data packs and localization.
- Accessibility, performance and privacy audits.

## Release gates

A feature is not complete because it compiles. Each release must pass automated unit/source tests, Android build and artifact checks, data integrity checks, offline smoke tests, import/restore tests, accessibility review and at least one real-device installation test. Report unverified device checks honestly.

## Current known limitations

- The current Android screen is a WebView wrapper around the HTML prototype.
- Current sample timetables have historical source dates; they are not proof of today's service.
- The supplied timetable files do not fully define stop coordinates, route geometry, operating calendars, fares or arrival times.
- No live transport provider is currently integrated.
- Journey planning and real-time vehicle tracking are target capabilities, not current features.
