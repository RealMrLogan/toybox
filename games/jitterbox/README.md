# Jitterbox

One-tap rhythm platformer for kids, printed like an old jazz record sleeve. Skip the box never stops running, and every hop lands on the beat. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.jitterbox`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Tap anywhere to hop, or hold to hop on every beat. On a keyboard, the space bar does the same. It plays with the screen on its side.

- **Ways to get about.** On foot, on a record that flips to the ceiling, on cymbals that flap, on a trumpet that flies up while you hold, and on a paper dart that zigzags.
- **On the way** there are drums that throw Skip over walls, bells for another hop in the air, and arrows that turn everything upside down.
- **Flags.** Every song is in parts, printed in different colours. A crash goes back to the last flag. After four crashes in one part the taps are shown, and after eight the part can be skipped.
- **Songs.** 18 of them in six places. Each has three stars: play it to the end, find its three gold notes, and do it in one take.
- **The Jam Session** opens after three songs. It mixes parts of all the songs, harder as it goes on, and there are three takes.
- **Boxes.** 24 characters to hop as. Stars win them; there's nothing to buy.
- **The studio** makes songs: up to six lines of pictures, with room for three songs. Whatever is made there can be played to its end.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :jitterbox:testDebugUnitTest :jitterbox:lintDebug :jitterbox:assembleDebug
adb install -r games/jitterbox/app/build/outputs/apk/debug/jitterbox-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/jitterbox/`

- `play/`: the rules, with no Android in them and unit-tested. `Chart` lays riffs out as a course, `Run` plays it (its tuning is at the top), `Song` reads the song files, `Jam` mixes them, `Own` is a song from the studio, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Stage` makes every picture once for the size of the screen, `Course` draws what stands on the ground, `Scene` draws the rest, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, the studio, and the sounds.

**Staying on the beat.** Where Skip is follows from the time in beats, so a course fits its song by itself. `Track` plays the song and compares it with the game a few times a second. The game then runs up to 5% faster or slower until the two are together, which nobody sees.

In the tests, `Bot` is a scripted player. `SongsTest` has an exact one play every song in one take with all its notes, and a clumsy one get through. `OwnTest` plays 600 random songs from the studio.

### Adding a song

1. Write its course in `app/src/main/assets/songs/`. `Song.read` explains the lines and `Riff` has the signs. Every part is 16 beats, and there are three gold notes.
2. Add its name at the end of `Song.NAMES`, and a sleeve in `tools/art/sleeves.py`.
3. Run `python tools/make_music.py`, which composes the music from the course, so that the band plays an accent on every tap.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/make_art.py [places|parts|skips|sleeves|ui|icon]` prints the pictures, the logo and the icon. It needs numpy, scipy, Pillow and skia-python. The places are plates of one ink each, and the game picks the colours (`Palette` in `Style.kt`).
- `python tools/make_music.py` makes the music and `python tools/make_sounds.py` the sound effects, from the instruments in `tools/band.py`. They need numpy, scipy and ffmpeg.

## What must not change

- The names in `Progress`, and the order of `Song.NAMES`, `Look` and `Lesson`: they are how progress is saved. Only add at the end.
- The signs of `Riff` and the names of `Mode` and `Place`: songs from the studio are saved with them.

## License

MIT, see [LICENSE](LICENSE). The bundled Boogaloo font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Boogaloo.txt`).
