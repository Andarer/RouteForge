from pathlib import Path
import subprocess
import sys
import tempfile

root = Path(__file__).resolve().parents[1]
html = (root / "app" / "index.html").read_text(encoding="utf-8")
start = html.find("<script>")
end = html.find("</script>", start)
if start < 0 or end < 0:
    raise SystemExit("Could not locate the application script block")
source = html[start + len("<script>"):end]
security_expectations = {
    "departure labels must be HTML-escaped": "Рейс '+esc(t.label)" in html,
    "next departure labels must be HTML-escaped": "рейс '+esc(nx.label)" in html,
    "local storage failures must roll back state": "state=validateBackup(JSON.parse(lastSaved))" in html,
    "failed imports must use transactional persistence": "persist({...state,routes:" in html,
    "failed backup restores must use transactional persistence": "if(!persist(x))return" in html,
    "home screen must use a grammatical route count": "маршрутов</span>" in html,
}
for message, passed in security_expectations.items():
    if not passed:
        raise SystemExit("Security/regression check failed: " + message)
print("Rendering and persistence regression checks: OK")
with tempfile.NamedTemporaryFile("w", suffix=".js", encoding="utf-8", delete=False) as handle:
    handle.write(source)
    path = handle.name
try:
    result = subprocess.run(["node", "--check", path], text=True, capture_output=True)
    if result.returncode:
        sys.stderr.write(result.stdout + result.stderr)
        raise SystemExit(result.returncode)
    print("Application JavaScript syntax: OK")
    parser_start = html.find("function parse(md,name){")
    parser_end = html.find("async function importMd()", parser_start)
    if parser_start < 0 or parser_end < 0:
        raise SystemExit("Could not locate Markdown import parser")
    parser = html[parser_start:parser_end]
    tests = r"""
const assert = require('node:assert/strict');
const valid = parse(`# Расписание маршрута 999: Тест
> Последнее обновление данных: 12 мая 2026 года
## Остановка
| Время | Направление |
|---|---|
| 6:05 | 1 |`, 'test.md');
assert.equal(valid.stops[0].entries[0].time, '06:05');
assert.equal(valid.updated, '12 мая 2026 года');
assert.equal(parse('# Расписание маршрута 994\n## Остановка\n| Время |\n|---|\n| 08:00 |', 'minimal.md').title, 'Маршрут 994');
assert.throws(() => parse('# Расписание маршрута 993: ' + 'А'.repeat(161) + '\n## Остановка\n| Время |\n|---|\n| 08:00 |', 'long-title.md'), /160 символов/);
assert.throws(() => parse('# Расписание маршрута 992: Тест\n## ' + 'Б'.repeat(161) + '\n| Время |\n|---|\n| 08:00 |', 'long-stop.md'), /название остановки/);
const linked = parse(`# Расписание маршруту 995: Проверка
> **Последнее обновление данных:** [25 апреля 2025 года, 16:20](#дата)
## Остановка
| Время | Примечание |
|---|---|
| 08:20 | - рейс --- уточнение |`, 'linked.md');
assert.equal(linked.title, 'Проверка');
assert.equal(linked.updated, '25 апреля 2025 года, 16:20');
assert.equal(linked.stops[0].entries[0].note, 'рейс --- уточнение');
assert.throws(() => parse(`# Расписание маршрута 998: Тест
## Остановка
| Время |
|---|
| 7:5 |`, 'bad.md'), /Строка 5.*ЧЧ:ММ/);
assert.throws(() => parse(`# Расписание маршрута 997: Тест
## Остановка
| Время |
|---|
| 25:61 |`, 'bad.md'), /Строка 5.*некорректное время/);
assert.equal(parse(`# Расписание маршрута 996: Тест
## Остановка
| Время |
|---|
| 08:10 |`, 'no-date.md').updated, 'Не указано');
const fs = require('node:fs');
const route717 = parse(fs.readFileSync('data/schedules/717-novomoskovsk-novoselivka.md', 'utf8'), '717.md');
const route729 = parse(fs.readFileSync('data/schedules/729-orlovshchyna-novomoskovsk.md', 'utf8'), '729.md');
assert.equal(route717.id, '717');
assert.equal(route717.stops.length, 3);
assert.equal(route717.updated, '25 апреля 2025 года, 16:20');
assert.equal(route717.stops[1].entries.find(x => x.time === '07:25').note, 'КЕ7043АР');
assert.equal(route729.id, '729');
assert.equal(route729.stops.length, 3);
assert.equal(route729.stops[0].entries[0].time, '05:50');
assert.equal(route729.stops[0].entries[0].label, '1');
console.log('Real timetable import fixtures: OK');
console.log('Markdown import parser tests: OK');
"""
    test_path = path + ".test.js"
    try:
        Path(test_path).write_text(parser + tests, encoding="utf-8")
        tested = subprocess.run(["node", test_path], text=True, capture_output=True)
        if tested.returncode:
            sys.stderr.write(tested.stdout + tested.stderr)
            raise SystemExit(tested.returncode)
        sys.stdout.write(tested.stdout)
    finally:
        Path(test_path).unlink(missing_ok=True)
finally:
    Path(path).unlink(missing_ok=True)
