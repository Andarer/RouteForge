# RouteForge 1.13.0

## Native Android passenger interface
- Replaced the Android launcher WebView with a native Kotlin interface.
- Added native route catalogue, search across route IDs/titles/stop names, stop selection, departure list and route favorites.
- Bundled the two documented Markdown timetable sources in Android assets and load them through the Kotlin parser.
- Added native Markdown import through Android document picker, 5 MB input cap and parser diagnostics.
- Kept the HTML/PWA client as an independent web surface; it is no longer the Android APK's primary renderer.

## Important scope
- Existing HTML/PWA localStorage data is not automatically migrated to Android storage.
- Native imported Markdown is currently stored in private SharedPreferences; normalized SQLite integration is still pending.
- This is an initial functional slice, not completion of the full passenger product.
- Sample timetable source dates are historical and do not establish current service.
- Real-device installation and accessibility testing remain release gates.
