# Scamper

3D jungle runner for kids: swipe to dodge, jump and slide down three lanes, grab coins and reach the flag. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.scamper`. It has been released, so it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. The 3D is OpenGL ES 3.0. minSdk 30.

## Playing

Swipe left or right to change lane, up to jump and down to slide. Arrow keys work too.

- **Trails** are 28 short runs over seven zones, with three stars to earn in each. Stars open the next zone.
- **Wild Run** has no flag and keeps getting faster. It opens after Jungle 4.
- **Gentle** is a switch on the title: everything runs slower and hearts never run out.

Coins count even when a run ends early. They buy new animals, each with a small perk that no trail needs, and hats, which only look good. After two falls on the same trail, the next try starts in a bubble.

The sound button on the title goes from music and effects, to effects only, to silence.

Debug builds show the frame rate and the slowest frame's work in the bottom right corner.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :scamper:testDebugUnitTest :scamper:lintDebug :scamper:assembleDebug
adb install -r games/scamper/app/build/outputs/apk/debug/scamper-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

## Releasing

Follow [Releasing a game](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/scamper/`

- `play/`: the rules, with no Android in them and unit-tested. `World` holds the tuning for zones, trails, animals and hats, `Course` lays out a trail from small hand-made pieces, `Run` plays it, and `Progress` is what the player keeps.
- `scene/`: the 3D. `TrailRenderer` draws a run, `Model` reads `.glb` files, `Pose` plays an animal's clips, `Camera` follows it, `Seat` says where a hat sits on each animal, and `Look` holds each zone's colours and scenery.
- `screens/`: the one activity, the 3D view, and `HudView`, which draws everything flat and reads the swipes.

The drawing thread steps the game and the main thread steers it, so both lock `Game`.

`Autopilot`, in the tests, plays every trail as every animal without a hit. If a tuning change makes a trail unfair, it fails.

Each trail's seed in `World` was picked from hundreds of layouts for how hard it plays and how varied it is. Changing the pieces or the speeds in `Course` changes every trail, so check the difficulty tests and pick new seeds after.

`tools/make_sounds.py` makes the sound effects in `app/src/main/assets/sounds/`, and `tools/make_music.py` makes the music in `app/src/main/assets/music/`: one tune, arranged for the title and for each zone. It needs numpy and ffmpeg.

`app/src/main/assets/models/` is written by `tools/art/export.mjs`, which has every model as code. Things have one mesh, vertex colours whose alpha means glow, and no textures. Animals have a node per body part and six clips. `app/src/test/resources/manifest.json` lists every obstacle's size, and a test checks that the rules agree with it.

## License

MIT, see [LICENSE](LICENSE). The bundled Lilita One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-LilitaOne.txt`).
