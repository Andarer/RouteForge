# RouteForge QA plan

## Automated checks
- [ ] Source schedule headings and time values validate.
- [ ] Android bundled HTML is byte-identical to app/index.html.
- [ ] Backup validator and version marker are present.
- [ ] Kotlin parser unit tests pass for 717, 729 and malformed times.
- [x] Native dataset validator tests cover duplicate IDs, orphan references, ordered stops, calendar dates/exceptions, coordinates, source hash format and GTFS times beyond midnight.
- [ ] SQLite round-trip tests cover source metadata, normalized entities, exceptions and stop-time ordering.
- [ ] SQLite invalid replacement and constraint-failure tests prove transaction rollback.
- [ ] Database migration and API 21 instrumented tests pass before UI cutover.
- [ ] Debug and release APK assembly succeeds with `minSdk 21` and `targetSdk 35`.
- [ ] APK artifact upload succeeds.
- [ ] Markdown import tests reject malformed/out-of-range times, preserve annotations, and extract linked source dates.
- [ ] Android build and Kotlin tests run on pull requests.

## Android smoke test
1. Install the debug APK on Android 5.0+ and a current Android device.
2. Launch the app with airplane mode enabled.
3. Open route 717 and route 729; inspect stops and departures.
4. Check route 729 labels 1, 2 and 740 are displayed unchanged.
5. Open Tools and import a Markdown timetable through the system document picker.
6. Export a JSON backup, clear app data in a test environment, then restore the backup.
7. Try an invalid JSON file and confirm the app rejects it without replacing valid data.
8. Change theme, close/reopen the app and confirm persistence.
9. Rotate the device and check that the app remains usable.
10. Confirm external links cannot navigate the in-app WebView.

## Data correctness rules
- Never infer operating days, arrival times, fares or route coordinates.
- Historical source dates must be visible and must not be presented as proof of current service.
- Keep undocumented service labels and vehicle notes verbatim.
- A parser error must not partially replace an existing timetable.

## Release gate
Do not call a build a release until automated checks pass and at least one manual Android installation/smoke test is recorded.
