# RouteForge roadmap

## Phase 0 — repository foundation
- [x] Publish prototype and source timetables.
- [x] Define product principles, data format and native architecture.
- [x] Add CI source/data integrity checks.

## Phase 1 — stabilize web prototype
- [ ] Test navigation and route views on Android Chromium and desktop.
- [ ] Add parser fixtures for both source formats and malformed input.
- [ ] Verify backup round-trip, history rollback and import replacement behavior.
- [ ] Add installable PWA manifest and service worker.
- [ ] Improve Ukrainian localization and accessibility.

## Phase 2 — native Android MVP
- [ ] Kotlin + Jetpack Compose application shell.
- [ ] Room entities/DAOs and migration strategy.
- [ ] Markdown parser with structured diagnostics and test fixtures.
- [ ] Timetable list, route detail, stop selection and service filters.
- [ ] Search and nearest-departure calculation using device local time.
- [ ] Favorites, import/edit, version history and JSON backup/restore.
- [ ] Native reminders and permission handling.
- [ ] Decide minimum Android version after dependency compatibility review.

## Phase 3 — reliable sync and publishing
- [ ] Versioned manifest schema and SHA-256 verification.
- [ ] Public GitHub/GitLab sync without secrets embedded in the app.
- [ ] Staging + atomic updates; conflict and rollback UX.
- [ ] Optional user-managed private repository support via secure token storage.

## Phase 4 — platform features
- [ ] Multiple cities and transport modes.
- [ ] Optional stop coordinates and map display.
- [ ] Transfer search only when stop graph and journey times are sourced.
- [ ] Community timetable contributions and review workflow.
