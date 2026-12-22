# Timetable data format (draft)

RouteForge supports human-edited Markdown as an import format. The parser should tolerate cosmetic variation but preserve uncertain semantics.

## Supported source patterns

```markdown
# Расписание маршрута 999: Город А ↔ Город Б

> Последнее обновление данных: 25 апреля 2025 года, 16:20

## Остановка А
| Время отправления | Направление |
|---|---|
| 06:20 | 1 |
```

A single-column table is valid. A direction/service column is optional. Extra text after a time may be retained as an annotation (for example a vehicle registration number).

## Normalized JSON example

```json
{
  "schemaVersion": 1,
  "route": {"id": "729", "title": "Орловщина ↔ Новомосковск"},
  "source": {
    "file": "729-orlovshchyna-novomoskovsk.md",
    "updatedAt": "2024-11-13T12:05:00+02:00"
  },
  "stops": [{
    "id": "orlovshchyna",
    "name": "Орловщина",
    "departures": [
      {"time": "05:50", "serviceLabel": "1"},
      {"time": "06:30", "serviceLabel": "740"}
    ]
  }]
}
```

The example deliberately does not infer calendar days or whether a label means direction, vehicle or operator route. The complete source document is retained for traceability.

## Native normalized model (schema version 1)

The Kotlin domain layer represents the normalized form independently of any UI or storage engine:

- `TransitRoute` identifies a route.
- `TransitStop` identifies a stop; latitude and longitude are either both absent or both valid.
- `TransitService` carries a `ServiceCalendar`. A null `operatingDays` means the source did not specify the days. It does not mean every day.
- `ServiceException` records an explicit date override without guessing the base calendar.
- `TransitTrip` references a route and service and contains ordered `TransitStopTime` entries.
- `SourceDocumentRef` keeps the source filename, stated update date, local import timestamp and optional SHA-256.

GTFS-style times are represented as `HH:MM:SS` and may exceed 24:00 for trips continuing after midnight; values above 47:59:59 are rejected. This domain layer does not yet replace the WebView's Markdown importer or localStorage and is not yet persisted in Room/SQLite.


## SQLite storage foundation (1.12.0)

The Android core now includes a platform SQLiteOpenHelper schema for source documents, routes, stops, services, service exceptions, trips and stop times. Dataset replacement validates first and then commits in one SQLite transaction. Foreign keys and indexes are enabled. Unknown operating days are stored as SQL NULL, not expanded to all days. Database schema upgrades currently fail closed; no destructive fallback migration is allowed. The database is not yet connected to the WebView import flow, so existing app data is not automatically migrated in this increment.
