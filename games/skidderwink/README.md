# Skidderwink

3D slot car racing for kids, on toy tracks laid over a rug, a breakfast table and a sleeping cat's corner. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.skidderwink`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. The 3D is OpenGL ES 3.0. minSdk 30.

## Playing

Hold anywhere to go, and let go to slow down. A bend taken too fast throws the car out of its slot, and it's back a moment later. Space, Enter and a TV remote's middle button work too.

- **Zips**: riding a bend close to the edge winds one up, and the next straight pays it out. The gauge round the button shows how close: yellow winds, red slides.
- **Races** are 30 tracks in six places, about a minute or less each. Every place brings something new: bends and bridges, spilt milk, a train, jumps, loops, and a cat's paw. The next one opens after any finish, and a new place also needs stars.
- **Stars**: three for winning, two for second, one for getting there. Winning without flying off gives a crown.
- **Cars** open with stars. They only look different, and any paint is free.
- **Two players** race on one tablet, each with their own half of the screen, in any race that is open. That gives no stars.

Whoever flies off gets a little more grip each time, up to three times in a race, and rivals wait a little for a player who is behind.

The sound button on the title goes from music and effects, to effects only, to silence.

Debug builds show the frame rate, the slowest frame's work and the number of triangles at the bottom.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :skidderwink:testDebugUnitTest :skidderwink:lintDebug :skidderwink:assembleDebug
adb install -r games/skidderwink/app/build/outputs/apk/debug/skidderwink-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

## Releasing

Follow [Releasing a game](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/skidderwink/`

- `play/`: the rules, with no Android in them and unit-tested. `Races.kt` lists the tracks as corners and things on them, `Track` turns one into points along the road, `Car` drives in its slot or flies out of it, `Race` runs them together with the rivals, the train and the paw, `Garage` lists the cars and paints, and `Progress` is what the player keeps.
- `scene/`: the 3D. `TableRenderer` draws a race or the garage, `Road` builds a track's mesh, `Scenery` finds room for what lies about, `Copies` gathers everything that shares a model into one draw call, `Table` holds a track with all that, made in the background before the race, `Camera` looks down at the table, and `Look` holds each place's light and things.
- `screens/`: the one activity, the 3D view, the tiles on its cards, and `HudView`, which draws everything flat and reads the fingers.

The drawing thread steps the game and the main thread steers it, so both lock `Game`.

Where the train and the paw are only depends on the time, which is how rivals see them coming. `RaceTest` lets a scripted player win every race without flying off, and checks that somebody who only ever holds loses all of them. `TracksTest` checks that no road runs through another one or off the table. If a change makes a race unfair, they fail.

`tools/find_layouts.py` looks for new tracks: it bends and mixes layouts until they fit the table, cross in the right places and differ from each other.

`ScreensTest` opens the real screens at five sizes and saves pictures of them in `app/build/screens/`, see-through where the 3D would be.

## Art and sound

Everything is made by scripts in `tools/`, which need Python with numpy and Pillow, and ffmpeg for the music.

- `make_models.py` writes `assets/models/` from the code in `tools/art/models.py`, and the manifest that `SceneTest` checks the game against.
- `make_tables.py` paints what the tracks stand on, and the road's plastic. A table's picture is only a quarter of it: the game mirrors it to all sides, so that it stays sharp.
- `make_icon.py` makes the name on the title, the launcher icon and the store's.
- `make_sounds.py` and `make_music.py` make `assets/sounds/`, one for each `Happening` and the motor, and `assets/music/`, a tune for each place.

## What must not change

- The names in `Progress`, and the order of `Place`, `Body` and `Coat`: they are how progress is saved. Only add at the end.
- The number of races in each place, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Shrikhand font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Shrikhand.txt`).
