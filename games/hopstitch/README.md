# Hopstitch

3D hopping game for kids in a world knitted from wool: get Purl the rabbit across roads, streams and stranger rows, and bring her lost babies home on a string. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.hopstitch`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. The 3D is OpenGL ES 3.0. minSdk 30.

## Playing

Tap to hop ahead, and swipe to hop left, right or back. Arrow keys work too.

- **Knits** are Purl's babies. One that's found ties on to a string and repeats her hops, so a long string needs a longer gap. It reels in when she rests on a quiet row. A Knit that gets bumped bounces back to the last quiet row and waits there.
- **Nests** are safe: the string is tucked in, and that's where she comes back to after a bump. A journey can't be lost.
- **Journeys** are 30 short crossings over five blankets, with three Knits each. Each blanket brings one new kind of row, and opens once enough Knits are home. A journey without a bump gets a gold edge on the quilt.
- **The Long Blanket** has no end, and comes undone behind her. Knits on the string protect her from one bump. It opens after Meadow 3.

After three bumps on one stretch, everything moves slower until the next nest. Buttons buy patterns and yarns for Purl's jumper, which only change how she looks.

The sound button on the title goes from music and effects, to effects only, to silence.

Debug builds show the frame rate, the slowest frame's work and the number of triangles at the bottom.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :hopstitch:testDebugUnitTest :hopstitch:lintDebug :hopstitch:assembleDebug
adb install -r games/hopstitch/app/build/outputs/apk/debug/hopstitch-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

## Releasing

Follow [Releasing a game](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/hopstitch/`

- `play/`: the rules, with no Android in them and unit-tested. `Weaver` lays the rows, `Row` says what each one does at any moment, `Run` plays them, `Blanket` holds the journeys, `Jumper` the charts and yarns, `Progress` what the player keeps, and `Meadow` the scene behind the menus.
- `scene/`: the 3D. `YarnRenderer` draws a run or the meadow, `Copies` gathers everything that shares a model into one draw call, `Camera` follows Purl, `Pictures` knits her jumper, and `Look` holds each blanket's light and cars.
- `screens/`: the one activity, the 3D view, the patches and swatches, and `HudView`, which draws everything flat and reads taps and swipes.

The drawing thread steps the game and the main thread steers it, so both lock `Game`.

Everything on a row is worked out from the time alone. That's how `Autopilot`, in the tests, can look ahead: it plays every journey with all three Knits and no bump. If a change makes one unfair, it fails.

Each journey's seed in `Blanket.kt` was picked from many layouts for being fair and varied. Changing `Weaver`, or anything in `Row` that moves, changes every journey, so run `JourneysTest` and pick new seeds for those that fail.

`ScreensTest` opens the real screens at five sizes and saves pictures of them in `app/build/screens/`, see-through where the 3D would be.

## Art and sound

Everything is made by scripts in `tools/`, which need Python with numpy and Pillow, and ffmpeg for the music.

- `make_art.py` writes `assets/models/` and `assets/art/`, and the manifest that `SceneTest` checks the rules against. The models are code in `tools/art/models.py`.
- `make_icon.py` makes the launcher icon and the store's.
- `make_sounds.py` and `make_music.py` make `assets/sounds/`, one for each `Event`, and `assets/music/`: one tune, dressed anew for each blanket.

The other 3D games have no textures. This one has three at a time: a stitch that repeats over every model and is dyed by its vertex colours, a strip of ground for each kind of row, and Purl's jumper. Without them wool looks like plastic. They are small, and nothing is see-through but the shadows.

## What must not change

- The names in `Progress`, and the order of `Blanket`, `Pattern` and `Yarn`: they are how progress is saved. Only add at the end.
- The number of journeys on each blanket, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Sniglet font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Sniglet.txt`).
