# Stable Android APK signing

RouteForge signs Debug and Release APKs with one persistent private key. APKs from different build types and CI runs can update each other only when their signing certificates match.

## Create a keystore once

On a trusted computer with JDK 17 installed, run:

```bash
keytool -genkeypair -v -keystore routeforge-release.jks -alias routeforge -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 routeforge-release.jks > routeforge-keystore.base64
```

Choose strong unique passwords. Keep the JKS and passwords in a secure offline backup. Never commit either file to Git.

On Windows PowerShell, encode the file with:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes('routeforge-release.jks')) | Set-Content routeforge-keystore.base64
```

## Add repository Actions secrets

Open Andarer/RouteForge → Settings → Secrets and variables → Actions → New repository secret. Add:

- `ROUTEFORGE_KEYSTORE_BASE64`: one-line Base64 content of the JKS file.
- `ROUTEFORGE_KEYSTORE_PASSWORD`: keystore password.
- `ROUTEFORGE_KEY_ALIAS`: `routeforge` (or the alias you chose).
- `ROUTEFORGE_KEY_PASSWORD`: key password.

Never paste passwords or the private keystore into chat, issues, commits or public files.

## Build guarantees

- Debug and Release use the same signing config.
- CI verifies package ID `app.routeforge`, versionCode/name, signatures, equal certificate SHA-256 fingerprints and APK SHA-256 hashes.
- If signing secrets are absent, CI generates a temporary key for that run. Those APKs install and share one certificate within the run, but a later run gets a different certificate. Configure all four secrets for persistent update compatibility.
- Back up the keystore. APKs signed by a different key cannot update an existing installation; uninstalling loses app-private data.
- These are sideloaded APKs. Google Play distribution is separate and requires Play Console and its app-signing flow.
