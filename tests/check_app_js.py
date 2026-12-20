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
finally:
    Path(path).unlink(missing_ok=True)
