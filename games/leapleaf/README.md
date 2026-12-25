# Leapleaf

Climbing game for kids, cut out of paper. Tuck the frog jumps up a pop-up book, and every page has a day side and a night side. Tap to turn the page: what's printed on a side is only there while that side is up. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.leapleaf`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Tuck jumps by himself. Slide to steer, and tap to turn the page. The round corner button and a second finger turn it too, so you can turn while you steer. Arrow keys and space work as well. It plays with the screen either way up.

- **Day and night.** Orange things are only real by day, blue ones only by night, and the rest always. The dotted outlines show what's on the other side.
- **Crisp.** Turn the page just before you land for a higher jump. Several in a row bring more confetti, and 50 confetti mend a heart.
- **Pages.** 60 of them, in six chapters: a meadow, a tissue paper sea, a windy wood, a town, a snowy peak and a castle in the clouds. Each chapter brings its own ledges and its own trouble. Every page has three stars: reach the top, find the three gold scraps, and lose no hearts.
- **The Drawer Gang** are things from a desk that are bad for paper. Jump on the clips, scissors, punches and rubbers. Keep off the tacks and the ink. A boss waits at the end of each chapter, and it can only be hit while its own side is up.
- **The Endless Scroll** opens after the first boss. The higher you get, the faster something climbs after you.
- **The back of the book** opens after the last boss: all 60 pages again, faster and tighter.
- **Papers** change what Tuck is cut from, never how he plays. Stars win them; there's nothing to buy.

Lost tries in a row bring more hearts, then a lucky crane that catches one fall, and bosses with fewer hits, until the page is climbed.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :leapleaf:testDebugUnitTest :leapleaf:lintDebug :leapleaf:assembleDebug
adb install -r games/leapleaf/app/build/outputs/apk/debug/leapleaf-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/leapleaf/`

- `play/`: the rules, with no Android in them and unit-tested. `Run` is one climb (its tuning is at the top), `Page` lists the pages and what each is made of, `Cutter` lays a page out, always the same way for the same page, `Boss` has the bosses, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws a climb and the first screen, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

In the tests, `Bot` is a scripted player. `PagesTest` has a good one climb every page eight times over, front and back, and checks that every scrap can be reached. A slow one, who lands wide and often forgets to turn, must get up every page within twelve tries. It takes a few minutes and prints how each page went, which is how the pages were tuned.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/things.py` cuts Tuck, the ledges, the gang and everything else on a page. It needs skia-python, numpy and Pillow.
- `python tools/art/places.py` cuts the places, the logo and the icon. Give it `sign` for only the last two.
- `python tools/make_sounds.py` makes the sound effects. It needs numpy.
- `python tools/make_music.py` makes the music. It needs numpy and ffmpeg.

## What must not change

- The names in `Progress`, and the order of `Paper`, `FoeKind` and `Page.ALL`: they are how progress is saved. Only add at the end.
- The number of pages in each chapter, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Londrina Solid font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-LondrinaSolid.txt`).
