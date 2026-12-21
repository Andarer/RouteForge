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
const valid = parse('# Расписание маршрута 999: Тест\\n> Последнее обновление данных: 12 мая 2026 года\\n## Остановка\\n| Время | Направление |\\n|---|---|\\n| 6:05 | 1 |', 'test.md');
assert.equal(valid.stops[0].entries[0].time, '06:05');
assert.equal(valid.updated, '12 мая 2026 года');
assert.throws(() => parse('# Расписание маршрута 998: Тест\\n## Остановка\\n| Время |\\n|---|\\n| 7:5 |', 'bad.md'), /Строка 4.*ЧЧ:ММ/);
assert.throws(() => parse('# Расписание маршрута 997: Тест\\n## Остановка\\n| Время |\\n|---|\\n| 25:61 |', 'bad.md'), /Строка 4.*некорректное время/);
assert.equal(parse('# Расписание маршрута 996: Тест\\n## Остановка\\n| Время |\\n|---|\\n| 08:10 |', 'no-date.md').updated, 'Не указано');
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
