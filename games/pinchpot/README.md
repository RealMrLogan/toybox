# Pinchpot

Defence game for kids, in modelling clay. The Crumbles, dried-up clay with a grudge, come across the table to get into the pot. Press clay onto the tiles to make creatures that stop them, and press a second colour into the first to make something new. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.pinchpot`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas` from pictures of clay models. minSdk 30.

## Playing

Drag clay from a tub to a tile, or tap the tub and then the tile. The screen is always wide.

- **Mixing.** There are only four tubs: red, yellow, blue and white. Each makes something by itself, and any two pressed together make something else, so there are 14 creatures. The Colour book keeps the ones you've found.
- **Clay.** Lumps fall now and then, and yellow makes more. Tap them, or wait: they come by themselves. The scraper peels a creature off again and gives some clay back.
- **The mallet** fills up as Crumbles are beaten. Then it flattens whatever is under it.
- **Rolling pins** save each row once. The next Crumble to get through ends the level.
- **Levels.** 40 of them, on five tables, with a boss at the end of each. In the Rockpools the tide comes in, in the Kiln hot tiles make clay work faster, in the Midnight Attic it's dark, and the Potter's Wheel turns your clay round. Every level has three stars: win, keep every rolling pin, and lose hardly any clay.
- **Fire again** opens after the last boss: all 40 levels again, tougher, with stars of their own.
- **The Long Table** never ends until they get through: how many waves can you stand?
- **The Workbench** has tools to bring along, one at a time. Stars win them; there's nothing to buy.

Each lost try makes the next one a little kinder.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :pinchpot:testDebugUnitTest :pinchpot:lintDebug :pinchpot:assembleDebug
adb install -r games/pinchpot/app/build/outputs/apk/debug/pinchpot-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/pinchpot/`

- `play/`: the rules, with no Android in them and unit-tested. `Run` plays one level (its tuning is at the top), `Level` lists the levels, `Piece` has the clay creatures and what mixes into what, `Foe` the Crumbles, `Boss` the bosses, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws a level and the first screen, `Board` paints a table once for its size, `Hud` is the shelf and the bars, and `Sparks` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

In the tests, `Bot` is a scripted player. `LevelsTest` has a good one play every level six times, and a slow one has to get through every level within 12 tries. It prints how each level went, which is how the levels were tuned.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/folk.py build/folk`, `python tools/art/places.py build/places` and `python tools/art/sign.py build/sign` model the creatures, the tables, and the logo and icon in Blender. They need `bpy` (Blender as a Python module) and take a while.
- `python tools/make_art.py [folk|places|flat|sign]` shrinks those pictures into the game. It needs numpy and Pillow, and what the step before left in `build/`.
- `python tools/make_sounds.py` makes the sound effects. It needs numpy.
- `python tools/make_music.py` makes the music. It needs numpy and ffmpeg.

## What must not change

- The names in `Progress`, and the order of `Kind`, `FoeKind`, `Tool` and `Level.ALL`: they are how progress is saved. Only add at the end.
- The number of levels in each place, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Gluten font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Gluten.txt`).
