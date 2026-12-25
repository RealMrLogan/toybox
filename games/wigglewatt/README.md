# Wigglewatt

A snake arena in neon lights. Grow a glowing wiggler among computer rivals, and close rings with your own tail to light up a night city. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.wigglewatt`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. The arena is drawn with OpenGL ES 3, and everything flat on a `Canvas`. minSdk 30.

## Playing

Put a thumb anywhere and slide it to steer. A second finger, or the round button, hurries, which burns light. Arrow keys and space work too.

Your own body never hurts you: touch it and you close a **ring**. Signs, moths, rivals and bosses inside are lit or caught, and sparks count double. Running into anybody else costs a fuse.

- **Noodle Alley** teaches it: grow, light signs, catch moths and rivals, and be the brightest for a while.
- **The Arcade** adds bumpers.
- **Glass Harbour** adds belts that carry you along.
- **The Funfair** adds spinning arms.
- **Midnight Station** adds trains. From here on, rivals can ring you as well.
- **The Power House** adds power cuts, and mixes everything.

There are 54 rounds, nine in each district. A round has three stars: get it done, lose no fuse, and be quick. One round that is too hard can be left for later. Lost goes make the rivals slower to think, and bring more fuses.

**Bosses** end each district. They're beaten by ringing them, each at its own right moment.

**Rush hour** opens after the last boss: all the rounds again, quicker, with fewer fuses. **All Night** opens after the first boss, and has one fuse and no end.

**Wigglers** are twelve looks, won with stars. There's nothing to buy.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :wigglewatt:testDebugUnitTest :wigglewatt:lintDebug :wigglewatt:assembleDebug
adb install -r games/wigglewatt/app/build/outputs/apk/debug/wigglewatt-debug.apk
```

The tests also play every screen at tablet and phone sizes. They have no graphics chip, so they write down what it would have been given. `node tools/shots/shoot.mjs` then draws that in Chromium with the game's own shaders, into `app/build/shots/`. It needs Playwright.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/wigglewatt/`

- `play/`: the rules, with no Android in them and unit-tested. `Arena` is one round (its tuning is at the top), `Mind` is how rivals think, `Boss` is how each boss moves, `Level` holds the table of rounds, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Painter` turns an arena into two lists of triangles, light and glass. `Renderer` hands them to the graphics chip: light goes into a small picture, the ground is lit by it, and the glass goes on top.
- `screens/`: the one activity, the arena's view, the flat layer with the steering, the cards, and the sounds.

Playing and drawing make no garbage. `ArenaTest` checks that for the rules.

## Changing how hard it is

`RoundsTest` has a scripted player get through every round. `Tune` prints how three players, from clumsy to good, get on:

```sh
./gradlew :wigglewatt:testDebugUnitTest --tests '*Tune*' -Ptune=all   # or rush, or a goal, such as boss
```

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/sheets.py` draws the wigglers, bosses, signs and things, `grounds.py` the six grounds, and `names.py` the name and the icon. They need skia-python, numpy and Pillow; `neon.py` is the glass and the glow.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

The font is Tilt Neon, under the [Open Font License](app/src/main/assets/fonts/OFL-TiltNeon.txt).

## What must not change

- The names in `Progress`, and the order of `Skin`, `District` and the rounds: they are how progress is saved. Only add at the end.
