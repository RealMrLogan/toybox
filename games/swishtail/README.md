# Swishtail

Slicing game for kids, drawn in brush and ink. Your finger is the paintbrush tail of Smudge the ink cat: every fruit you slice splashes colour onto an ink drawing, until the whole picture is painted. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.swishtail`. It can never change, or installed copies would stop updating.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Swipe to slice. A stroke runs dry after a while, so lift and swipe again.

- **Pictures.** 30 of them, in five scrolls. Each has three seals to win: paint half, paint all of it, and make enough flourishes (three or more fruit in one stroke).
- **Ink blots** wash some colour off if you cut them. They never end a picture.
- **The Big Blot** ends each scroll. Slice along its dotted lines to burst it.
- **The Long Scroll** never ends: play for a best score, until three slips.
- **Brushes** change how the stroke looks, never how it cuts. Seals win them; there's nothing to buy.

After missing a picture more than once, the next try quietly starts with some of it already painted.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :swishtail:testDebugUnitTest :swishtail:lintDebug :swishtail:assembleDebug
adb install -r games/swishtail/app/build/outputs/apk/debug/swishtail-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/swishtail/`

- `play/`: the rules, with no Android in them and unit-tested. `Run` plays one picture (all the tuning is at its top), `Picture` lists the pictures and what flies in each, `Cover` keeps track of what's painted, and `Progress` is what the player keeps. Saved progress stores pictures and brushes by their place in the list, so only ever add new ones at the end.
- `scene/`: the drawing. `Painting` lets the colour through the ink, `Trails` draws the strokes, and `Scene` draws the rest.
- `screens/`: the one activity, the game view, the wall of pictures, and the sounds.

In the tests, `Hand` is a scripted player. A careful one must win every seal of every picture, so a change that makes one impossible fails the tests.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `node tools/art/export.mjs [things|bigblot|pictures|smudge|ui|icon]` paints the art. It needs Playwright with Chromium.
- `python3 tools/make_sounds.py` makes the sound effects. It needs numpy.
- `python3 tools/make_music.py` makes the music. It needs numpy and ffmpeg.

## License

MIT, see [LICENSE](LICENSE). The bundled Caveat Brush font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-CaveatBrush.txt`).
