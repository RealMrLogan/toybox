# Toybox

A sideloaded Android store and launcher for a curated set of games, and the games themselves. Each folder in [`games/`](games) is its own Android app. Online, it installs and updates games from a catalog. Offline, it is a launcher for the games already installed.

- Package: `io.github.realmrlogan.toybox`. Kotlin with plain platform Views, no AndroidX. minSdk 30 (Android 11, so Fire tablets on Fire OS 8 work).
- Installs and removals ask the user to confirm. Updates to games Toybox installed happen silently on Android 12+ (Android 11 asks for each one), both while the store is open and from a background job that runs while the device is idle. A game can't be opened from Toybox while it updates: its icon is greyed under a progress ring until Android has installed the update, or it failed or was cancelled.
- Removing a game keeps its save data unless the player turns that off. Android 15+ archives the game; Android 11–14 deletes it, after Toybox has taken a copy of the save. Android asks to confirm.
- Each game hands Toybox a copy of its save whenever it's left, and takes it back once after being installed again, so progress also survives deleting a game from the home screen. "Clear save data" on a game's page deletes the save in the game and the copy, after a confirmation. How it works: [docs/game-conventions.md](docs/game-conventions.md#saved-progress).

## Build

Needs JDK 21 and the Android SDK (platform 37). Put the SDK path in `local.properties`.

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

For a game, use its folder name in place of `app`. Without a name, Gradle builds everything.

Release builds read the catalog at `https://realmrlogan.github.io/toybox/index.json`. Override it with `-PtoyboxCatalogUrl=...`. Debug builds read `http://10.0.2.2:8000/index.json`, which is the dev machine as seen from the emulator.

## Releasing

Merging to `main` releases what changed. Games are released by `.github/workflows/games.yml`, described in [docs/adding-a-game.md](docs/adding-a-game.md#releasing). For the store, `.github/workflows/release.yml` tests, builds and signs the APK, checks it's signed with Toybox's key, and publishes a GitHub Release `v1.<run>` with versionCode `1000 + run number`. Then it rebuilds the catalog, so installed copies of Toybox update themselves.

- The store and every game share one signing key, kept in repo secrets: `TOYBOX_KEYSTORE_B64`, `TOYBOX_KEYSTORE_PASSWORD`, `TOYBOX_KEY_ALIAS`, `TOYBOX_KEY_PASSWORD`. Only maintainers can see or change them. Pull requests, including ones from forks, run `ci.yml`, which gets no secrets.
- Never change the signing key, the package name, or the versionCode scheme. Each would stop installed copies from updating.
- Local release builds sign with `~/.config/android-signing/toybox/keystore.properties` if it's there.

## Catalog

`catalog/` lists what the store offers, one JSON file per app. `.github/workflows/catalog.yml` builds the store site from each app's latest GitHub Release and deploys it to GitHub Pages. It runs after every release, when `catalog/` changes, once a day, or by hand. Each release is checked before it ships: same signer, higher version, matching package, no purchases or ads, not a debug build.

- To add a game, see [docs/adding-a-game.md](docs/adding-a-game.md). What every game does the same way, such as the Exit button back to Toybox, is in [docs/game-conventions.md](docs/game-conventions.md).
- For the file format and a hand-built catalog for local testing, see [docs/catalog-format.md](docs/catalog-format.md).

## Setting up a device (admin)

1. Sideload Toybox and open it.
2. Tap **Allow** on the "Finish setting up" card and turn on *Install unknown apps* for Toybox.
3. Allow notifications when asked. They announce new games and suggest removing unused ones.
4. Optional: turn on *Usage access* in the **Settings** tab. Without it, tidy-up suggestions only count games opened from Toybox, not from the home screen.

## Layout

At the repo root: `app/` (the store), `games/` (the games), `gamekit/` (code the games share), `bench/` (counts what the games ask of a tablet, for [docs/performance.md](docs/performance.md)), `buildSrc/` (the build setup they share), `catalog/` (what the store offers), `tools/` (the release and catalog scripts and their tests), `docs/`, `.github/workflows/` (CI, release, catalog).

`app/src/main/kotlin/io/github/realmrlogan/toybox/`

- `catalog/` (Kotlin): parses and validates `index.json` (the trust boundary).
- `library/`: pure policy. `arrangeShelf` sorts the catalog and the device into My games, Put away, Get games, Tidy and Updates. `planSync` decides what a background sync does.
- `store/`: use cases (refresh, get, update, put away, bring back, sync), `StoreEvents` for screens, and `Ports.kt`: the interfaces the store needs from the device.
- `device/`: Android adapters implementing those ports: HTTP downloads with sha256 checks, catalog and image caches, installed apps and usage, the games' saves and how smoothly they ran, PackageInstaller, notifications, prefs.
- `system/`: Android entry points: install and unarchive receivers, the provider games hand their saves to, and the periodic `SyncJob`.
- `ui/`: the home screen (`StoreActivity`, with one file per tab), the game page, the remove dialog, and the look: colours, type and buttons in `Look.kt`, game icons in `GameIcon.kt`, tiles and cards in `Cards.kt`. The font is Rubik, under the OFL in `assets/fonts/`.
  `ScreensTest` opens every screen at phone and tablet sizes with the real games and saves pictures in `app/build/screens`.
- `Toybox.kt`: the composition root.

`catalog/`, `library/` and `store/` import nothing from Android. Their tests run on the JVM.
