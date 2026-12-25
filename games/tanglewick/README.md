# Tanglewick

Top-down maze game for kids, in pixel art. Orcs have tangled the land into mazes; Wick, a small lantern-bearer, slips past them, gathers the runes and untangles eight worlds a few percent at a time. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.tanglewick`. It can never change, or installed copies would stop updating.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Drag anywhere to walk; lift to stop; flick to walk to the next junction. Arrow keys work too. Gather every rune and the gate opens.

- **Worlds.** Eight places in nature, each with its own ground, orc and music. A cleared maze completes 4% of its world, or 5% with the chest. At 95% the warden wakes, and outrunning it completes the world. The next world opens at 75%.
- **Orcs** can't be fought. They see along open corridors only, and lose interest once Wick is out of sight.
- **Specials** go in the satchel, three of each at most: spring boots, mist cloak, pie and sleepy bell. **Boosts** start when they're picked up and run out.
- **The Everwild** opens when Greenhollow is complete: mazes without end, each harder than the last.
- **The wardrobe** has 127 things to wear. Coins buy looks and nothing else, and each warden gives up one that can't be bought.

After losing a maze more than once, the next try quietly slows the orcs, and later adds hearts and a smaller maze.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :tanglewick:testDebugUnitTest :tanglewick:lintDebug :tanglewick:assembleDebug
adb install -r games/tanglewick/app/build/outputs/apk/debug/tanglewick-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/tanglewick/`

- `play/`: the rules, with no Android in them and unit-tested. `World` holds the difficulty curve, `Maze` makes the mazes, `Run` plays one, `Walker` is Wick and the orcs, `Wardrobe` lists what there is to wear and `Progress` is what the player keeps. Saved progress stores worlds, specials and items by name, so never rename one.
- `scene/`: the drawing. `Atlas` cuts pictures from the one sheet, `Baker` puts a maze's ground and walls together once, `Light` is the dark, `Dress` is Wick in what they wear, and `Scene` draws the rest.
- `screens/`: the one activity, the game view, the map, the wardrobe and the sounds.

In the tests, `Bot` is a scripted player, sharp or about seven years old. `CareerTest` has both play the whole game, so a change that makes it too easy, or a maze nobody can win, fails the tests.

## Art and sound

Everything is made by scripts, so change those and not the files they write. They need Python 3 with numpy and Pillow; the music also needs ffmpeg.

- `python3 tools/make_art.py` draws every sprite, the worlds' tiles and the map.
- `python3 tools/make_icon.py` makes the launcher and store icons.
- `python3 tools/make_sounds.py` and `python3 tools/make_music.py` make the sounds and the music.

## License

MIT, see [LICENSE](LICENSE). The bundled Jersey 15 font (`app/src/main/assets/fonts/OFL-Jersey15.txt`) and Pixelify Sans, which the art script writes the name with (`tools/fonts/OFL-PixelifySans.txt`), are under the SIL Open Font License.
