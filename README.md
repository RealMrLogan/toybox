# Toybox

A sideloaded Android store and launcher for a curated set of games. Online, it installs and updates games from a catalog. Offline, it is a launcher for the games already installed.

- Package: `io.github.realmrlogan.toybox`. Kotlin with plain platform Views, no AndroidX. minSdk 30 (Android 11, so Fire tablets on Fire OS 8 work).
- Installs and removals ask the user to confirm. Updates to games Toybox installed happen silently on Android 12+ (Android 11 asks for each one), both while the store is open and from a background job that runs while the device is idle.
- Putting a game away archives it on Android 15+ (its progress is kept, and Android shows a confirm dialog), and removes it on Android 11–14 (its progress is lost, and the dialog says so).

## Build

Needs JDK 21 and the Android SDK (platform 37). Put the SDK path in `local.properties`.

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew testDebugUnitTest lintDebug assembleDebug
```

Release builds read the catalog at `https://realmrlogan.github.io/toybox/index.json`. Override it with `-PtoyboxCatalogUrl=...`. Debug builds read `http://10.0.2.2:8000/index.json`, which is the dev machine as seen from the emulator.

## Releasing

Merging to `main` releases. `.github/workflows/release.yml` tests, builds and signs the APK, checks it's signed with Toybox's key, and publishes a GitHub Release `v1.<run>` with versionCode `1000 + run number`. Then it rebuilds the catalog, so installed copies of Toybox update themselves.

- Signing uses repo secrets: `TOYBOX_KEYSTORE_B64`, `TOYBOX_KEYSTORE_PASSWORD`, `TOYBOX_KEY_ALIAS`, `TOYBOX_KEY_PASSWORD`. Only maintainers can see or change them. Pull requests, including ones from forks, run `ci.yml`, which gets no secrets.
- Never change the signing key, the package name, or the versionCode scheme. Each would stop installed copies from updating.
- Local release builds sign with `~/.config/android-signing/toybox/keystore.properties` if it's there.

## Catalog

`catalog/` lists the games, one JSON file per game repo. `.github/workflows/catalog.yml` builds the store site from each game's latest GitHub Release and deploys it to GitHub Pages. It runs when a game releases, when `catalog/` changes, after Toybox releases, once a day, or by hand. Each release is checked before it ships: same signer, higher version, matching package, no purchases or ads, not a debug build.

- To add a game, see [docs/adding-a-game.md](docs/adding-a-game.md).
- For the file format and a hand-built catalog for local testing, see [docs/catalog-format.md](docs/catalog-format.md).
- Private game repos need the `CATALOG_TOKEN` secret: a fine-grained token with read access to them.

## Setting up a device (admin)

1. Sideload Toybox and open it.
2. Tap **Allow** on the "For admins" card and turn on *Install unknown apps* for Toybox.
3. Allow notifications when asked. They announce new games and suggest putting away unused ones.
4. Optional: long-press the "Let's play!" title to open the admin menu, then turn on *Usage access*. Without it, tidy-up suggestions only count games opened from Toybox, not from the home screen.

## Layout

At the repo root: `catalog/` (the game list), `tools/` (the publish and catalog-build scripts and their tests), `docs/`, `.github/workflows/` (CI, release, catalog).

`app/src/main/kotlin/io/github/realmrlogan/toybox/`

- `catalog/` (Kotlin): parses and validates `index.json` (the trust boundary).
- `library/`: pure policy. `arrangeShelf` sorts the catalog and the device into My games, Put away, Get games, Tidy and Updates. `planSync` decides what a background sync does.
- `store/`: use cases (refresh, get, update, put away, bring back, sync), `StoreEvents` for screens, and `Ports.kt`: the interfaces the store needs from the device.
- `device/`: Android adapters implementing those ports: HTTP downloads with sha256 checks, catalog and image caches, installed apps and usage, PackageInstaller, notifications, prefs.
- `system/`: Android entry points: install and unarchive receivers, and the periodic `SyncJob`.
- `ui/`: the home screen (`StoreActivity`, with one file per tab), the game page, the put-away dialog, and the toy-box look.
- `Toybox.kt`: the composition root.

`catalog/`, `library/` and `store/` import nothing from Android. Their tests run on the JVM.
