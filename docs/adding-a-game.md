# Adding a game to Toybox

Every game lives in this repo, in its own folder under `games/`, and installs as its own Android app. They all share one build setup, one release workflow and one signing key, so a new game needs no secrets.

```
merge to main ─► games.yml: test, build, sign ─► GitHub Release <game>-v1.<n> ─► catalog ─► Pages ─► devices
```

## Quick start

For a game called `mygame`:

1. **Build file.** `games/mygame/app/build.gradle.kts` is the whole build setup. The folder name becomes the package, `io.github.realmrlogan.mygame`:
   ```kotlin
   plugins { id("toybox-game") }

   toyboxGame { title = "My Game" }
   ```
   Put the code in `games/mygame/app/src/`, and use `android:label="${appLabel}"` in the manifest. Gradle finds the folder by itself, as the module `:mygame`.
2. **Try it.** `./gradlew :mygame:assembleDebug`, or take the APK from a pull request's `debug-apks` artifact. Debug builds install beside the release as "My Game Dev".
3. **Make it behave like the others.** Go through [game-conventions.md](game-conventions.md): the Exit button back to Toybox, Back, pausing, sound, running smoothly, and saved progress.
4. **Store listing.** Add `games/mygame/fastlane/metadata/android/en-US/` (see [The store listing](#the-store-listing)).
5. **Put it in the store.** When it's ready for players, add `catalog/mygame.json`. Until then, merging the game releases nothing.
   ```json
   { "repo": "RealMrLogan/toybox", "package": "io.github.realmrlogan.mygame", "game": "mygame" }
   ```

The build setup every game shares is in `buildSrc/`, and library versions are in `gradle/libs.versions.toml`.

## Shared code

`gamekit/` is a library every game can use. Look there before writing any of this again:

- `exitToToybox()`, for the Exit button every game has
- fullscreen, `dp`, Back handling, sound pools, music, and buttons that press down onto a lip
- drawn icons: `Shapes` has the common ones, and a game adds its own as lines on a 24×24 grid
- keeping the game's progress in Toybox, so that it survives deleting the game: [nothing to do](game-conventions.md#saved-progress)
- telling Toybox how smoothly the game runs on a real tablet: [nothing to do](performance.md#real-smoothness)
- `gl/`: reading `.glb` models with animations, shaders, instanced drawing, and `GameSurface`, the view that runs a 3D game

Move something there once a second game needs it. Rules, colours, fonts and saved progress stay in the game.

## What the game must be

| Requirement | Why |
|---|---|
| A folder name in lowercase letters and digits, never changed after the first release | It names the package, which is the game's identity on every device. |
| A launcher activity (`MAIN` + `LAUNCHER`) | Toybox opens the game with it. |
| An Exit button on its first screen that calls `exitToToybox()` | Children can always get back to their other games. [How](game-conventions.md#exit) |
| Works fully offline | Children play in cars and on planes. The catalog refuses a game that asks for `android.permission.INTERNET`. [How](game-conventions.md#offline) |
| No in-app purchases, no ads | The catalog refuses `com.android.vending.BILLING` and `com.google.android.gms.permission.AD_ID`. |
| Suitable for kids | The store is for kids: simple screens, nothing to buy, no chat with strangers. |

## The store listing

```
games/<game>/fastlane/metadata/android/en-US/
  title.txt                     # ≤ 30 characters. Falls back to the APK's label.
  short_description.txt         # ≤ 80 characters, one line: shown on cards
  full_description.txt          # plain text, a few short sentences: shown on the game page
  images/icon.png               # 512×512 PNG, square, no transparency around the art
  images/phoneScreenshots/1.png # 1–8 PNGs, sorted by file name; portrait or landscape; each ≤ 8 MB
```

Without `icon.png`, Toybox shows the game's own launcher icon once it's installed, and a coloured tile with the game's first letter before that.

## Releasing

Merging to `main` releases every game that is listed in `catalog/` and has changed since its last release. Other games are left alone, and so is Toybox itself. Changes to `*.md` files don't count.

The release notes are the titles of the commits that touched the game's folder, so write them for people who play it.

- A run that fails is caught up by the next one, because each game is compared with its own last release.
- Changes to `gamekit/` or the shared build setup don't release anything by themselves. To release a game anyway, run the Games workflow by hand and name it, or enter `all` for every game in the store. Try one game on a device first: installed copies can't go back to an older version.
- `versionCode` is the Games workflow's run number. **Never change** that scheme, the signing key, or a released game's folder name: installed copies would stop updating.

## Moving in a game that was released with another key

Android refuses an update signed with a different key, so a moved game starts afresh: people uninstall the old copy, losing its progress, and get the new one from Toybox.

1. If the game is in the store, delete its `catalog/<game>.json` and let the catalog deploy. While it's listed, the catalog refuses the new key.
2. On each device, uninstall the old copy in Android's settings. Toybox's "Remove game" isn't enough on Android 15 and later: it keeps the old key along with the progress.
3. List the game again from this repo, as in the quick start.

An old copy that nobody uninstalls keeps working. Toybox tries to update it only if the new `versionCode` is higher than its own.

## When something is wrong

The catalog never ships a release it refuses: wrong signer, version not higher, wrong package, debug build, purchases or ads, internet access in a game, or not exactly one APK. The game stays at the version already published, the rest of the catalog still deploys, and the Catalog job goes red with the reason in its annotations.

To remove a game from the store, delete its `catalog/<game>.json`. It disappears from Get games. Devices that already have it keep it, and Toybox offers to remove it.
