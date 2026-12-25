# Snack Horizon

Black hole Android game for kids: swallow a town, then a city, a world, a solar system and a galaxy. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.snackhorizon`. It can still change, but only until the first release.
- Kotlin with plain platform Views, no AndroidX and no game engine. The 3D is OpenGL ES 3.0. minSdk 30.

## Playing

Drag anywhere to steer. Things that fit fall in and make you bigger; outgrow a stage and it collapses into you.

- **Journey** has rival black holes and 90 seconds per stage, with three stars to earn in each.
- **Showdown** is one stage for two minutes; the most mass wins.
- **Drift** has no rivals and no clock.

Everything swallowed pays stardust, which buys new rings. They never change speed or size.

Debug builds show the frame rate and the slowest frame's work in the bottom right corner.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :snackhorizon:testDebugUnitTest :snackhorizon:lintDebug :snackhorizon:assembleDebug
adb install -r games/snackhorizon/app/build/outputs/apk/debug/snackhorizon-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

## Releasing

Not in the store yet. When it's ready, follow [Releasing a game](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/snackhorizon/`

- `play/`: the rules, with no Android in them and unit-tested. `Catalog` lists everything there is to swallow, `Things` lays out a stage, `Round` plays one stage (all the tuning is at its top), `Journey` strings stages together, and `Progress` is what the player keeps.
- `scene/`: the 3D. `StageRenderer` draws a journey, `Model` reads `.glb` files, `Camera` follows the player.
- `screens/`: the one activity, the 3D view, and `HudView`, which draws everything flat and reads the thumb.

`tools/make_sounds.py` makes the sound effects in `app/src/main/assets/sounds/`.

The drawing thread steps the game and the main thread steers it, so both lock `Game`.

`app/src/main/assets/models/` holds one mesh per file: float32 positions and normals, RGBA8 vertex colours whose alpha means glow, and no textures. A kind's radius in `Catalog` must match its model; a test checks that.

## License

MIT, see [LICENSE](LICENSE). The bundled Fredoka font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Fredoka.txt`).
