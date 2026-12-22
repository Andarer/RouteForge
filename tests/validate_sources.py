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
    if r"\\p{L}" in html or r"\\d" in html:
        errors.append("Backup validator contains double-escaped regular-expression tokens")
    if "appVersion:'1.12.0'" not in html or "RouteForge · версия 1.12.0" not in html:
        errors.append("App prototype version metadata is out of date")
    if r"}\\n.upcoming-list" in html:
        errors.append("App prototype contains a literal escaped newline in CSS")
    if "}\\nfunction nextAll" in html:
        errors.append("App prototype contains an escaped line break in the departure helper")


asset = ROOT / "app" / "src" / "main" / "assets" / "index.html"
if app.exists() and asset.exists():
    if app.read_bytes() != asset.read_bytes():
        errors.append("Android bundled HTML is out of sync with app/index.html")
if app.exists():
    html = app.read_text(encoding="utf-8")
    for required in ("function validateBackup", "function minutesUntil", "function list()", "stop-result", "application/json", "serviceWorker", "следующий день по таблице", "rid=x.dataset.open", "f.size>5*1024*1024", "total>10000", "favStops", "recentStops", "function rememberStop", "Недавние остановки", "data-stop]:not([data-open])", "id=\"favStop\"", "data-fav-route", "importedAt:new Date().toISOString()", "importedAt:String(r.importedAt??'')", "Дата в источнике:", "неверный формат времени, используйте ЧЧ:ММ"):
        if required not in html:
            errors.append(f"App prototype missing expected capability: {required}")

android_files = (
    ROOT / "app" / "src" / "main" / "AndroidManifest.xml",
    ROOT / "app" / "src" / "main" / "java" / "app" / "routeforge" / "MainActivity.kt",
    ROOT / "app" / "build.gradle.kts",
)
for path in android_files:
    if not path.exists():
        errors.append(f"Missing Android build file: {path.relative_to(ROOT)}")

workflow = ROOT / ".github" / "workflows" / "android-apk.yml"
if workflow.exists():
    config = workflow.read_text(encoding="utf-8")
    if "gradle-version: '8.9'" not in config:
        errors.append("Android workflow must pin Gradle 8.9 for AGP 8.7.3")


parser = ROOT / "app" / "src" / "main" / "java" / "app" / "routeforge" / "core" / "TimetableParser.kt"
models = ROOT / "app" / "src" / "main" / "java" / "app" / "routeforge" / "core" / "TimetableModels.kt"
parser_test = ROOT / "app" / "src" / "test" / "java" / "app" / "routeforge" / "core" / "TimetableParserTest.kt"
for path in (parser, models, parser_test):
    if not path.exists():
        errors.append(f"Missing native core/test file: {path.relative_to(ROOT)}")

gradle_file = ROOT / "app" / "build.gradle.kts"
if gradle_file.exists():
    gradle = gradle_file.read_text(encoding="utf-8")
    for required in ('versionCode = 18', 'versionName = "1.15.0"', 'targetSdk = 35', 'jvmTarget = "17"', 'testImplementation("junit:junit:4.13.2")'):
        if required not in gradle:
            errors.append(f"Android Gradle config missing: {required}")

android_workflow = ROOT / ".github" / "workflows" / "android-apk.yml"
if android_workflow.exists():
    android_ci = android_workflow.read_text(encoding="utf-8")
    if "testDebugUnitTest" not in android_ci:
        errors.append("Android CI must run Kotlin unit tests before assembling APKs")
    if "lintDebug" not in android_ci:
        errors.append("Android CI must run Android lint before assembling APKs")
    for secret in ("ROUTEFORGE_KEYSTORE_BASE64", "ROUTEFORGE_KEYSTORE_PASSWORD", "ROUTEFORGE_KEY_ALIAS", "ROUTEFORGE_KEY_PASSWORD"):
        if secret not in android_ci:
            errors.append(f"Android CI must support persistent signing secret: {secret}")
    if "keytool -genkeypair" not in android_ci or "temporary CI key" not in android_ci:
        errors.append("Android CI must provide an explicit temporary signing fallback for test builds")
    if "DEBUG_CERT" not in android_ci or "RELEASE_CERT" not in android_ci:
        errors.append("Android CI must compare Debug and Release signing certificates")
    if "apksigner" not in android_ci:
        errors.append("Android CI must verify APK signatures before publishing")
    if "android-emulator-runner" not in android_ci or "adb install -r" not in android_ci:
        errors.append("Android CI must smoke-test fresh installs and Debug/Release updates on an emulator")
if (ROOT / "app" / "src" / "main" / "AndroidManifest.xml").exists():
    manifest = (ROOT / "app" / "src" / "main" / "AndroidManifest.xml").read_text(encoding="utf-8")
    if 'android:usesCleartextTraffic="false"' not in manifest:
        errors.append("Android manifest must disable cleartext traffic")
    if "android.permission.INTERNET" in manifest:
        errors.append("Offline-first app must not request network access without an approved sync feature")
main_activity = ROOT / "app" / "src" / "main" / "java" / "app" / "routeforge" / "MainActivity.kt"
if main_activity.exists():
    activity = main_activity.read_text(encoding="utf-8")
    if "WebView" in activity or "android.webkit" in activity:
        errors.append("Primary Android activity must not use WebView")
    if "TimetableParser.parse" not in activity or "ACTION_OPEN_DOCUMENT" not in activity:
        errors.append("Native timetable parsing and document import must be available")
    if "openRouteFromSearch(r,q)" not in activity or "selectedStop=selectedStop.coerceIn(r.stops.indices)" not in activity:
        errors.append("Native search must preserve the matching or remembered stop when opening a route")
    for asset_name in ("717-novomoskovsk-novoselivka.md", "729-orlovshchyna-novomoskovsk.md"):
        if not (ROOT / "app" / "src" / "main" / "assets" / "schedules" / asset_name).exists():
            errors.append(f"Missing bundled native timetable asset: {asset_name}")
