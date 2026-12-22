# RouteForge roadmap

## Phase 0 — repository foundation
- [x] Publish prototype and source timetables.
- [x] Define product principles, data format and native architecture.
- [x] Add CI source/data integrity checks.

## Phase 1 — stabilize web prototype
- [x] Add offline Android WebView wrapper with file import support.
- [x] Add Android launcher icon and minimum Android 5.0 target.
- [x] Harden JSON restore validation, timetable input checks and WebView navigation.\n- [x] Escape imported service labels at every HTML rendering boundary.\n- [x] Roll back in-memory changes when local storage writes fail; make import and restore transactional.
- [x] Add CI checks for Android asset parity and Gradle/AGP compatibility.
- [ ] Test navigation and route views on Android Chromium and desktop.
- [x] Add Kotlin parser fixtures for both route formats and malformed time input.
- [x] Reject malformed Markdown import times and preserve source-stated update dates separately from import time.
- [ ] Verify backup round-trip, history rollback and import replacement behavior.
- [x] Add installable PWA manifest and service worker.
- [ ] Improve Ukrainian localization and accessibility.

## Phase 2 — native Android MVP
- [x] Replace the Android launcher WebView shell with a native Kotlin Views interface (API 21 compatible).
- [x] Define normalized platform-independent Kotlin models for routes, stops, services, trips, stop times, calendar exceptions and source provenance.
- [x] Add deterministic dataset integrity validation and JVM tests.
- [x] Native SQLite schema and transactional dataset repository foundation (API 21 compatible).
- [ ] Add explicit database migration framework and instrumented migration/rollback tests.
- [x] Persist native Markdown imports in SQLite with a non-destructive v1→v2 migration.
- [ ] Add user-facing export/restore and migration of historical WebView localStorage backups.
- [x] Add Kotlin Markdown parser with domain models and JVM unit tests.
- [x] Integrate the Kotlin parser into the initial native Markdown import workflow.
- [x] Initial route catalogue, route detail, stop selection and departure list.\n- [ ] Service filters and richer departure-board controls.
- [x] Basic route/title/stop-name search.\n- [ ] Robust nearest-departure calculation using device local time.
- [x] Basic route favorites and Markdown import.\n- [ ] Stop favorites, version history and JSON backup/restore.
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


## Phase 2.1 — native storage and UX (1.14.0)
- [x] Store imported Markdown in SQLite and reload it on startup.
- [x] Add safe SQLite schema v1→v2 migration for imported source documents.
- [x] Refresh the native home screen with a branded header and rounded route cards.
- [ ] Add persistent stop favorites, recent stops and backup/restore.
- [ ] Complete SQLite instrumentation tests and physical-device accessibility checks.
