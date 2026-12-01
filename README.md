# Toybox

A sideloaded Android store and launcher for a curated set of games. Online, it installs and updates games from a catalog. Offline, it is a launcher for the games already installed.

- Package: `io.github.realmrlogan.toybox`. Kotlin with plain platform Views, no AndroidX. minSdk 33.
- Installs and removals ask the user to confirm. Updates to games Toybox installed happen silently, both while the store is open and from a background job that runs while the device is idle.
- Putting a game away archives it on Android 15+ (its progress is kept, and Android shows a confirm dialog), and removes it on Android 13–14 (its progress is lost, and the dialog says so).

## Build

Needs JDK 17 and the Android SDK (platform 35). Put the SDK path in `local.properties`.

```sh
JAVA_HOME=/path/to/jdk17 ./gradlew testDebugUnitTest lintDebug assembleDebug
```

Release builds are signed with the key in `~/.config/toybox-signing/keystore.properties`. Without that file, `assembleRelease` produces an unsigned APK. Back up that folder: if the key is lost, no installed copy of Toybox can be updated again.

The release catalog URL defaults to `https://realmrlogan.github.io/toybox-catalog/index.json`. Override it with `-PtoyboxCatalogUrl=...`. Debug builds read `http://10.0.2.2:8000/index.json`, which is the dev machine as seen from the emulator.

## Catalog

The catalog is a static site: `index.json` plus the APKs, icons and screenshots. Each game ships its own store page in fastlane layout. See [docs/catalog-format.md](docs/catalog-format.md).

```sh
python3 -I tools/publish.py add build-site path/to/game-release.apk --metadata path/to/game/fastlane/metadata/android
cd build-site && python3 -m http.server 8000   # local testing
```

`publish.py` refuses debug-signed or debuggable APKs, purchase or ad-ID permissions, version downgrades and signer changes.

## Setting up a device (admin)

1. Sideload Toybox and open it.
2. Tap **Allow** on the "For admins" card and turn on *Install unknown apps* for Toybox.
3. Allow notifications when asked. They announce new games and suggest putting away unused ones.
4. Optional: long-press the "Let's play!" title to open the admin menu, then turn on *Usage access*. Without it, tidy-up suggestions only count games opened from Toybox, not from the home screen.

## Layout

`app/src/main/kotlin/io/github/realmrlogan/toybox/`

- `catalog/`: parses and validates `index.json` (the trust boundary).
- `library/`: pure policy. `arrangeShelf` sorts the catalog and the device into My games, Put away, Get games, Tidy and Updates. `planSync` decides what a background sync does.
- `store/`: use cases (refresh, get, update, put away, bring back, sync) and `StoreEvents` for screens.
- `device/`: Android adapters: HTTP downloads with sha256 checks, catalog and image caches, installed apps and usage, PackageInstaller, notifications, prefs.
- `system/`: Android entry points: install and unarchive receivers, and the periodic `SyncJob`.
- `ui/`: the two-tab home (`StoreActivity`), the game page, the put-away dialog, and the toy-box look.
- `Toybox.kt`: the composition root.

`catalog/` and `library/` import nothing from Android. Their tests run on the JVM.
