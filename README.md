# RouteForge

Offline-first transport timetable for Android and the web.

RouteForge converts human-maintained Markdown timetable documents into searchable route, stop and departure data. It is designed to remain useful without mobile connectivity.

> Current stage: 2.1 prototype and repository foundation. The browser app is usable, but this is not yet a native Android APK.

## Run

Open `app/index.html` in a modern browser. For PWA/service-worker support, serve the repository over HTTP(S):

```bash
python3 -m http.server 8080
```

Then open `http://localhost:8080/app/`.

## Included

- Route catalogue with routes 717 and 729.
- Departure boards, nearest departures, stop selection and service filters.
- Markdown import, JSON backup/restore and local persistence.
- Light/dark themes and a basic installable PWA shell.
- Source Markdown documents and architecture/product documentation.

## Principles

- Offline-first and local data as the source of truth.
- Keep source metadata and version history.
- Do not invent unknown operating days, arrival times, fares, coordinates or route geometry.
- Preserve original service labels such as `1`, `2` and `740` until their semantics are confirmed.

See `docs/` for product definition, architecture, data format and roadmap.

## Author

**Andarer**
