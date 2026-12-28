# Sparklode

Gem swapping game for kids. Mudge the mole digs down to the heart of a mountain, through walls full of cut stones. Swap two to line up three, and the rest come tumbling down. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.sparklode`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`, from pictures that were made in 3D beforehand. minSdk 30.

## Playing

Drag a stone onto its neighbour, or tap one and then the other. Arrow keys work too: space or enter grips a stone, and M calls the mole. It plays with the screen either way up, and shows a move if nothing happens for a while.

- **Powers.** Four in a line makes a **beam** that clears a row or a column. A corner or a T makes a **burst**. Five in a line makes a **prism**, which clears all of one colour. Two powers swapped with each other go off together, and bigger.
- **Mudge** sleeps beside the wall. Stones that go fill his bar, and when it's full he wakes up: tap him, then a stone, and he comes up right there. That doesn't cost a move.
- **Levels.** 48 of them, in six places. Each has three stars: finish, keep some moves, and set off enough powers. Moves that are left over turn into powers and all go off at the end.
- **Places.** Lantern Row to learn on, bones and rocks, a frozen hollow, Lodestone Hall where stones fall whichever way you swap, embers that spread if nobody puts them out, and the Heart, which has everything.
- **Treasures.** 24 of them, under the earth. What has been dug up is kept in a collection.
- **The Deep** has no goal: break rocks to go down, and every row gives a little more oil for the lamp. It opens after level 8.
- **The Quiet Seam** has no end, no moves to count and nothing to lose. It opens after level 3.
- **Cuts** change how the stones look, never their outlines or how they play. Stars win them; there's nothing to buy.

Every stone has a shape of its own as well as a colour. Each lost try gives three more moves the next time, so nobody stays stuck.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :sparklode:testDebugUnitTest :sparklode:lintDebug :sparklode:assembleDebug
adb install -r games/sparklode/app/build/outputs/apk/debug/sparklode-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/sparklode/`

- `play/`: the rules, with no Android in them and unit-tested. `Board` is the wall: what matches, what goes off and what falls. `Run` plays one level (its tuning is at the top), `Level` lists the levels as little maps, `Eye` finds good moves, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Backdrop` paints the place and the empty wall once for a screen's size, `Scene` draws the stones and Mudge over it, `Sparks` is everything short-lived, and `Hud` is the numbers. `Layout` says where things go.
- `screens/`: the one activity, the game view, the cards, and the sounds.

`Eye` gives the player hints, and it plays in the tests too. `LevelsTest` has a careful player go through every level 24 times: it must win nearly all of them, and each star at least once. A careless one must get through every level after a few tries. It prints how many moves they took, which is how the moves were set.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/stones.py build/art/stones`, `python tools/art/things.py build/art/things` and `python tools/art/caves.py build/art/caves` render the stones, Mudge and the treasures, and the places. They need `bpy` (Blender as a Python module) and take about an hour together.
- `python tools/make_art.py build/art [stones|wall|places|rest|icon]` packs those into sheets, and draws the logo and the icon. It needs numpy and Pillow.
- `python tools/make_sounds.py` makes the sound effects. It needs numpy.
- `python tools/make_music.py` makes the music. It needs numpy and ffmpeg.

A match rings in the key of the music that's playing, so if a piece changes key, change `KEYS` in `Sounds` too.

## What must not change

- The names in `Progress` and of the `Treasure`s, and the order of `Cut` and `Level.ALL`: they are how progress is saved. Only add at the end.
- The number of levels in each place, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Lilita One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-LilitaOne.txt`).
