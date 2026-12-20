from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
SCHEDULES = sorted((ROOT / "data" / "schedules").glob("*.md"))
errors = []
if len(SCHEDULES) < 2:
    errors.append(f"Expected at least two bundled schedule files, found {len(SCHEDULES)}")

for path in SCHEDULES:
    text = path.read_text(encoding="utf-8")
    if not re.search(r"^#.+(?:маршрут|route).+\d+", text, re.I | re.M):
        errors.append(f"{path.name}: missing route heading/number")
    if not re.search(r"^##\s+", text, re.M):
        errors.append(f"{path.name}: no stop section headings")
    times = re.findall(r"(?<!\d)(\d{1,2}:\d{2})(?!\d)", text)
    if not times:
        errors.append(f"{path.name}: no departure times found")
    for value in times:
        hour, minute = map(int, value.split(":"))
        if hour > 23 or minute > 59:
            errors.append(f"{path.name}: invalid time {value}")

app = ROOT / "app" / "index.html"
if not app.exists():
    errors.append("Missing app/index.html")
else:
    html = app.read_text(encoding="utf-8")
    for route_id in ("717", "729"):
        if route_id not in html:
            errors.append(f"App prototype does not appear to include route {route_id}")
    if "<script" not in html or "</html>" not in html.lower():
        errors.append("App prototype is not a complete HTML document")

if errors:
    print("Source validation failed:")
    for error in errors:
        print(f" - {error}")
    sys.exit(1)

print(f"Validated {len(SCHEDULES)} schedule source files and app/index.html")
