# Skiddlefrost

Sled drawing game for kids. The window is frosted over; a finger draws lines on it, and Teasel the hedgehog sleds down them on a teaspoon. Wherever a line is, the view outside shows through. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.skiddlefrost`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Draw with a finger, then press the red button to ride. A ride that goes wrong starts again with every line still there. Two fingers move the window and bring it closer. Space or enter rides and stops, and backspace takes back a line.

- **Lines.** Blue slides, orange is fast, and pink bounces. They needn't be neat: the sled keeps its speed round corners, and Teasel pushes along when it gets slow. Lines join up when they end close together, and drawing along a line again only changes what it is. Undo, an eraser and a clean sheet are on the window frame.
- **Windows.** 48 of them, in six places. Each has three stars: get to the cocoa, pick up the three marshmallows, and use little warmth. A finger draws only while it's warm, and rubbing out warms it again. Lines don't hold where the frost has melted.
- **On the glass:** suction cups that bounce, prickly ice, prickly ice on a chain, draughts, bells that open bars, and keyholes that lead to each other. Teasel can fall off, and may still roll home.
- **The light bulb** shows a way in dots. A finger that follows them draws exactly that way, so it always gets home. After three rides that didn't, a window can be skipped from the pause card.
- **My own windows.** Twelve big ones with no aim, to draw anything on, even during a ride. What's drawn is kept.
- **The big thaw** opens after window 4 and never ends: draw while Teasel rides, with the thaw coming behind.
- **Hats and sleds** are only for looks. Stars win them; there's nothing to buy.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :skiddlefrost:testDebugUnitTest :skiddlefrost:lintDebug :skiddlefrost:assembleDebug
adb install -r games/skiddlefrost/app/build/outputs/apk/debug/skiddlefrost-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/skiddlefrost/`

- `play/`: the rules, with no Android in them and unit-tested. `Pane` holds the lines, `Pen` turns a finger into them, `Body` is what slides, `Run` is one window with its ride (its tuning is at the top), `Levels` lists the windows, `Course` makes the endless one as it goes, `Sketch` writes a drawing down, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws the window, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

The same lines always give the same ride. Each window in `Levels` has a `way`: lines that lead home past all three marshmallows. `LevelsTest` draws them with the real pen and rides every window for all three stars, and once more by tracing the dots with a shaky finger. Then it draws every window 40 times roughly, from a few turning points that are up to 1.4 units off. At least 24 of those must get home, and 30 in the first house. After a change to `Body`, `Pen` or a window, run it first.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/teasel.py` paints Teasel, the hats and the sleds.
- `python tools/art/things.py` paints what is on the glass, the frost, the logo and the icon. Give it `things`, `frost`, `logo` or `icon` for only those.
- `python tools/art/places.py` paints the views, and how they look through the frost.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy and scipy, and the music needs ffmpeg.

`tools/art/glass.py` has what the art scripts share. They need skia-python, numpy, scipy and Pillow. The font is Grandstander, under the licence beside it in `assets/fonts/`.

## What must not change

- The names in `Progress`, and the order of `Hat`, `Ride`, `Place` and `Level.ALL`: they are how progress is saved. Only add at the end.
- What `Sketch` can read, and the names in `ThingKind` and the order of `Ink`: players' drawings are kept with them.
- `GRAINS`, `STEP_S` and the numbers in `Body`, as far as possible: with others, a ride on a window that somebody drew goes another way.
