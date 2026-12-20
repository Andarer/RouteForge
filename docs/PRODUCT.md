# RouteForge — product definition

## Purpose
RouteForge is a personal and community-friendly timetable system. It converts human-maintained Markdown schedules into useful transport information: routes, stops, directions, departure boards, search and reminders. The product must remain useful when mobile connectivity is unavailable.

## Core principles
1. **Offline first:** a local copy is sufficient to browse the last imported timetable.
2. **Source traceability:** retain original document, source name, import timestamp and stated update date.
3. **No invented facts:** an unspecified operating day, journey time, fare, GPS position or route geometry stays unknown.
4. **Human-readable source:** Markdown remains a supported import and export format.
5. **Safe updates:** validate before replacing data; keep versions and support rollback.
6. **Progressive platform:** portable prototype now, native Android capabilities in production.

## Main user journeys
- Open app → see routes and next departures.
- Select route → choose departure point → filter by direction/service → inspect departures.
- Search for a route or stop → open its timetable.
- Import Markdown → parse → review validation warnings → save as a new version.
- Edit timetable → validate → save new version; compare or roll back later.
- Export JSON backup or route Markdown.

## Initial dataset
- Route 717: Novomoskovsk ↔ Novoselivka; three listed departure points.
- Route 729: Orlivshchyna ↔ Novomoskovsk; three listed points; labels 1, 2 and 740 are preserved as source values. The source says service 740 may be irregular; this is a caution, not a guarantee of operation.

Source dates: 25 April 2025 for route 717 and 13 November 2024 for route 729. These are historical metadata, not confirmation of current operation.

## Non-goals for the first native MVP
- Live vehicle GPS without a reliable provider.
- Guaranteed live traffic or delay estimates.
- Automatic route geometry inferred from stop names.
- Claiming that a departure is running today without a valid calendar/operator feed.

## Accessibility and UX
Comfortable touch targets, light/dark/system themes, high-contrast timetable typography, clear display of uncertain services, screen-reader labels, and localization-ready strings (Russian and Ukrainian initially).
