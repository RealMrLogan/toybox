# Flapjack

Tap-to-fly Android game for kids. Built for low-end Android 11+ tablets (including Fire tablets) and adapts to phones. It is sideloaded only and launched from a parent launcher app.

- Package: `io.github.realmrlogan.flapjack` (never change it once released, or installed copies stop updating)
- Kotlin with plain platform Views. No AndroidX. minSdk 30 (Android 11, so Fire tablets on Fire OS 8 work).

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :flapjack:testDebugUnitTest :flapjack:lintDebug :flapjack:assembleDebug
adb install -r games/flapjack/app/build/outputs/apk/debug/flapjack-debug.apk
```

Debug builds install as `io.github.realmrlogan.flapjack.debug` ("Flapjack Dev"), beside the release app, with separate progress.

## Releasing

Like every game here: see [Releasing](../../docs/adding-a-game.md#releasing). Releases up to v1.10 came from [Flapjack's own repo](https://github.com/RealMrLogan/flapjack) with another key, so later ones carry [proof of the handover](../../docs/adding-a-game.md#moving-in-a-game-that-was-released-with-another-key).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/flapjack/`

- `run/`: the game. `Run` is the pure, unit-tested simulation and `GameView` draws it.
- `cosmetics/`: the catalog, the shop rules (`Shop`, behind the `ProfileStore` port) and the wardrobe screen.
- `menu/`: the main menu.
- Root: shared style, icons, and the sprite drawing for each cosmetic kind.

## Launching from another app

```kotlin
packageManager.getLaunchIntentForPackage("io.github.realmrlogan.flapjack")
```

The launcher also needs a matching `<queries><package android:name="io.github.realmrlogan.flapjack"/></queries>` entry.

## License

MIT, see [LICENSE](LICENSE). The bundled Fredoka and Nunito fonts are under the SIL Open Font License (`app/src/main/assets/fonts/OFL-*.txt`).
