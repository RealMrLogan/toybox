# Warblewall

Tap-the-tiles music game for kids, on a wall of glazed ceramic. Every tap plays the next note of a real old tune, paints the wall a little more and wakes a songbird. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.warblewall`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Tap the tiles in order, lowest first, before they roll off the wall. The song waits for the first tap. On a keyboard, `D` `F` `J` `K` are the four lanes. It plays with the screen either way up.

- **The gold line.** A tile tapped on it turns to gold. Three quarters of them earn a star.
- **The choir.** Playing well wakes two more birds, who sing the chords and then a high part. A slip sends them back to sleep.
- **Songs.** 30 of them in six halls, and each has a bird of its own. Every song has three stars: play it to the end, play it without a slip, and play it on the gold line.
- **Halls.** Each brings a new kind of tile: long ones to hold, pairs, floating ones, buds that open late, bells to ring more than once, and ribbons to slide along. A cat pushes tiles over in the last song of each hall, and naps in front of them.
- **Encores** open once every bird is awake: the same songs, faster.
- **The Long Song** runs songs that have been played into each other, a little faster each time, for a best score.
- **Tiles** change how the wall looks and which instrument plays: ten sets, from a piano to a choir of cats. Stars win them; there's nothing to buy.

Three slips end the song. Each lost try makes the next one a little slower, and after three there is an extra feather.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :warblewall:testDebugUnitTest :warblewall:lintDebug :warblewall:assembleDebug
adb install -r games/warblewall/app/build/outputs/apk/debug/warblewall-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/warblewall/`

- `play/`: the rules, with no Android in them and unit-tested. `Songbook` has the tunes, in a notation that `Song` explains. `Chart` lays a tune out as tiles, `Run` plays it (its tuning is at the top), and `Progress` is what the player keeps.
- `scene/`: the drawing. `SongArt` makes every tile once for the size of the screen, `Scene` draws a song and the first screen, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

A tap sounds the note at once, in `onTouchEvent`, and doesn't wait for the next frame. The notes that are too quick to tap follow by themselves, and stop if the next tile isn't tapped.

In the tests, `Bot` is a scripted player. `SongsTest` checks that every bar is full and that the chords fit the tune. `PlayTest` has a perfect player and a clumsy one play every song.

### Adding a song

Add it at the end of `Songbook`, with a bird at the end of `Bird` and its pictures in `tools/art/birds.py`. Only use tunes that are in the public domain, and write them out from the tune itself, not from somebody's arrangement.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/make_art.py [birds|cat|tiles|places|ui|icon]` paints the pictures, the logo and the icon. It needs numpy, scipy, Pillow and skia-python.
- `python tools/make_voices.py` makes the ten instruments, a recording for each note. It needs numpy, scipy and ffmpeg.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the first screen's music, from the instruments.

## What must not change

- The names in `Progress`, and the order of `Hall`, `Glaze` and the songs: they are how progress is saved. Only add at the end.
- The number of songs in each hall, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Sansita font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Sansita.txt`).
