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
