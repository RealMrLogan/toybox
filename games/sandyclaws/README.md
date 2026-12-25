# Sandy Claws

Beach slingshot Android game for kids: fling shells at sand castles until every crab scuttles back to the sea. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

Five beaches of 12 levels each, six things to throw, castles of sand, driftwood, glass and pebble, golden starfish to find, and slingshots, crab hats and shell trails to earn. No ads, purchases or network access. The [design document](https://claude.ai/artifact/Pf1ev7H4DgeGKkWvRjeiz9) (private) has the reasons.

- Package: `io.github.realmrlogan.sandyclaws`. It is released, so the name can never change.
- Kotlin with plain platform Views, no AndroidX. minSdk 30. [dyn4j](https://github.com/dyn4j/dyn4j) does the physics.

## Playing

Drag back from anywhere on the screen and let go. Tap while a shell flies to use its power: the scallop splits in three, the water balloon bursts and softens sand, the drill whelk dashes through driftwood, the coconut drops straight down and cracks pebble, and the conch toots a gust that shoves everything near it. The cockle has none.

Later beaches add wind that bends the throw (a flag shows which way), hermit crabs that only leave when they fall, beach balls, swinging signs, and a tide that comes in after every throw and softens the sand it reaches.

A level gives up to three starfish: one for sending every crab off, one for having a shell to spare, one for knocking the golden starfish. Every 10 starfish earn a present. Winning 9 levels opens the next beach. After three failed tries the aiming dots show the whole flight, and after five the level can be skipped.

Debug builds show the frame rate and the slowest frame's work in the bottom right corner while things move.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :sandyclaws:testDebugUnitTest :sandyclaws:lintDebug :sandyclaws:assembleDebug
adb install -r games/sandyclaws/app/build/outputs/apk/debug/sandyclaws-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

## Releasing

It's in the store. Merging a change to this folder releases it to players; see [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/sandyclaws/`

- `play/Play.kt`: the rules and physics of one try, with all the tuning at the top. Pure and unit-tested.
- `play/Level.kt`: what a level is made of, and the reader for the level files.
- `play/PlayView.kt`: draws a `Play` and turns drags and taps into moves.
- `progress/Progress.kt`: starfish, presents and what is open. Pure and unit-tested. `PrefsProfileStore.kt` saves it.
- `map/`: the beach map, which is the first screen, and the presents.
- `Beaches.kt`, `Sounds.kt`, `Style.kt`: each beach's pictures, the sound effects, and colours, font and buttons.

## Changing levels

Levels are text files, one per beach, in `app/src/main/assets/levels/`. `Level.kt` explains the format. The tests check that every level parses, fits the screen, stands by itself, and can still be won with its golden starfish by a known set of throws in `LevelTest.kt`. A new or changed level needs its throws added there.

## Pictures and sounds

The crayon pictures in `res/drawable-nodpi` are 150 px per metre, drawn ahead of time by the scripts in `art/`. `art/make-sounds.py` makes the sound effects.

## License

MIT, see [LICENSE](LICENSE). The bundled Fredoka font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Fredoka.txt`), and dyn4j is under the BSD 3-Clause License (`app/src/main/assets/licenses/dyn4j.txt`).
