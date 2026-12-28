# Fibbercake

A puzzle game of cakes that pretend to be something else. Furry guests have mouths of the oddest shapes, and the player cuts each cake so that a piece fits. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.fibbercake`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Draw a line across the cake to cut it, straight through and out at the other side. Start beside the cake: a finger on a piece picks that piece up. Drag a piece to a guest, or tap it, and it turns to the way it fits best. The mouth is exactly as big as the piece it wants.

- **Corner Café**: one mouth, then turned mouths and more cuts.
- **Toy Shelf**: two guests share one cake.
- **Potting Shed**: gobstoppers in the cake stop the knife.
- **Beach Hut**: shy guests shut their mouths. Remember them, or tap for another look.
- **Clockwork Attic**: the cake turns all the time.
- **Moonlight Camp**: three guests, and everything together.

There are 72 levels, twelve at each table. A level has three stars: feed everyone, fit every piece snugly, and make no more cuts than it takes. There are always two cuts to spare. One level that is too hard can be left for later. A stroke close to a good one is drawn a little towards it, more so after lost tries, and after two of those the bulb shows where to cut, for one star.

**Big guests** end each table. They want one piece after the other from the same cake, and think of the next ones.

**Spot the Fibber** comes twice at each table: which of these things is the cake? It wobbles, crumbles, drips, is pale or faces the wrong way.

**The Late Rush** opens after eight levels in the café. New cakes are made up without end, and the guests get less patient.

**Fillings and knives** only change how things look. Stars win them; there's nothing to buy.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :fibbercake:testDebugUnitTest :fibbercake:lintDebug :fibbercake:assembleDebug
adb install -r games/fibbercake/app/build/outputs/apk/debug/fibbercake-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/fibbercake/`

- `play/`: the rules, with no Android in them and unit-tested. `Shape` cuts outlines and finds how a piece fits a hole. `Stage` is one go at a cake (its tuning is at the top), `Level` reads the levels in `Levels.kt`, `Maker` makes up new ones, `Hunt` is Spot the Fibber and the Late Rush, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Slab` turns a flat picture of a cake into a solid piece of any shape, with its layers showing where it was cut. `Scene` draws a stage and its guests, `Shows` the first screen and Spot the Fibber, and `Art` loads the pictures.
- `screens/`: the one activity, the game view, the cards, and the sounds.

Everything is seen from straight above, so that a hole on the screen has exactly the shape of the piece in the rules. The sides of a cake lean to the lower right to show how high it is.

## Making levels

`MakeLevels`, in the tests, has a wish for each level: how many cuts, guests and gobstoppers, and how far the mouths are turned. `Maker` cuts the cake at random hundreds of times and keeps the most interesting way. `Chef`, a scripted player, has to win it with every star, and with shaking hands nearly every time. Run its `main` from `app/` with the path of `Levels.kt`, and the numbers of the levels to make again.

**A cake with a new outline needs its levels made again.**

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/cakes.py [names]` models the cakes and writes their outlines, `guests.py` the guests, `things.py` the tables, plates and knives, and `sign.py` the name and the icon. `icing.py` is the sugar paste and the camera. They need `bpy` (Blender as a Python module), numpy, scipy, Pillow, skia-python, contourpy and shapely, and take a while.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music, on the instruments in `band.py`. They need numpy, and the music needs ffmpeg.

## What must not change

- The names in `Progress`, and the order of `World`, `Cake`, `Filling`, `Knife` and the levels: they are how progress is saved. Only add at the end.
- The number of levels at each table, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Cherry Bomb One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-CherryBombOne.txt`).
