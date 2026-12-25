# Moonmelt

Drop and merge game for kids, in glowing glass. Luna the moth drops glass animals into a jar. Two that match melt into the next one up, from a Spark to the Moon. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.moonmelt`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`, and the physics is our own. minSdk 30.

## Playing

Slide to aim, and let go to drop. Arrow keys and space work too. It plays with the screen either way up.

- **Heat.** Glass that has just melted stays hot for a moment. If it melts again while it's hot, that's a streak, which counts for more. Hot glass also thaws frosted animals and burns away soot. A streak of four earns a **prism**, which melts with whatever it touches first.
- **Breath.** Melting fills a breath. Blow to throw everything up and let it land somewhere new.
- **Nights.** 30 of them, in five places, and the Moon grows a little fuller with each. Every night has three stars: reach the goal, use few drops, and melt a long enough streak.
- **Places.** Rooftops to learn on, a frosty pond, a clock tower with turning gears, a lagoon where the jar is upside down and glass floats up, and a harbour in the clouds where the jar rocks.
- **The Long Night** never ends until the jar is full: play for a best score.
- **Jars** change how the glass looks, never how it plays. Stars win them; there's nothing to buy.

If glass stays above the line for three seconds, the jar is full. Each lost try makes the next one's drops a little luckier.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :moonmelt:testDebugUnitTest :moonmelt:lintDebug :moonmelt:assembleDebug
adb install -r games/moonmelt/app/build/outputs/apk/debug/moonmelt-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/moonmelt/`

- `play/`: the rules, with no Android in them and unit-tested. `Pile` is the physics: round pieces only, in four small steps for each 1/120 s. `Run` plays one night (its tuning is at the top), `Night` lists the nights, `Jar` has the shapes, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws a night and the first screen, `JarArt` paints a jar once for its size, `Sparks` is everything short-lived, and `MoonPhase` is the Moon.
- `screens/`: the one activity, the game view, the cards, and the sounds.

In a jar that's turned over, the rules still think that glass falls. Only the drawing is upside down.

In the tests, `Bot` is a scripted player. `NightsTest` has a careful one play every night 12 times: it must win most of them, and each star at least once. A careless one must get through every night within eight tries. It prints how many drops they took, which is how the pars were set.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/glass.py build/glass` blows the glass animals in Blender. It needs `bpy` (Blender as a Python module) and takes a few minutes.
- `python tools/make_art.py [glims|places|ui|icon]` adds the faces and marbles, and paints the places, the logo and the icon. It needs numpy and Pillow, and the animals from the step before in `build/glass`.
- `python tools/make_sounds.py` makes the sound effects. It needs numpy.
- `python tools/make_music.py` makes the music. It needs numpy and ffmpeg.

## What must not change

- The names in `Progress`, and the order of `Glim`, `Tint` and `Night.ALL`: they are how progress is saved. Only add at the end.
- The number of nights in each place, for the same reason.

## License

MIT, see [LICENSE](LICENSE). The bundled Comfortaa font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-Comfortaa.txt`).
