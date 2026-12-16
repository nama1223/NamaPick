[日本語](README.md) | [English](README.en.md)

# NamaPick

An Android gallery app for browsing the images on your device folder by folder, picking them, and handing them to other apps.
It consists of a Capacitor APK (the app itself) and a single-file web app, `app.html`.

## Links
- App (APK): https://raw.githubusercontent.com/nama1223/NamaPick/main/NamaPick.apk
- Store page: https://nama1223.com/Store/NamaPick/NamaPickStore.html
- Nama Studio top: https://nama1223.com/

## Installation

1. Download `NamaPick.apk` from this repository to your Android device
2. Allow installation from unknown sources if asked, then install
3. On first launch, allow "All files access" when asked

## Files

| File | Role |
|---|---|
| `NamaPick.apk` | Installable APK (Capacitor, appId: com.nama1223.namapick). Contains a bundled `app.html` (fallback) and the startup loader |
| `app.html` | The app itself (single file). All screens and logic live here |

## How auto-update works (important)

On launch, the APK fetches the latest `app.html` published on this repository's GitHub Pages.

- Source: `https://nama1223.github.io/NamaPick/app.html` (fallback: `https://nama1223.com/NamaPick/app.html`)
- If the `<meta name="app-build" content="N">` in `app.html` is larger than the current build, the new version takes over on the next launch
- `<meta name="apk-ver" content="N">` is the required native version. Updates requiring more than the loader's `OWN_APK` are not applied (native changes require rebuilding the APK)

### Updating app.html

1. Edit `app.html`
2. **Always increment `app-build` by 1** (forgetting this means devices never receive the update)
3. Push to this repository's `main` → once GitHub Pages reflects it, installed devices update automatically on next launch

### When the APK must be rebuilt

- Only when the native side changes (Java/Kotlin, plugins, permissions, manifest)
- In that case, increment `apk-ver` (and the loader's `OWN_APK`) by 1 and replace `NamaPick.apk` in this repository
- The launcher icon uses legacy PNG icons only (adaptive icons get their corners rounded by the launcher mask)

## Development notes

- The original Android project is managed locally (Android Studio); this repository is used for distribution and auto-update delivery
- `app.html` updates are delivered via GitHub Pages, whose builds can take a few minutes
