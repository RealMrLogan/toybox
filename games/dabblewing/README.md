# Dabblewing

Hill gliding game for kids, painted in watercolour. Dab the flying squirrel slides down hills that are only drawn in pencil, takes off from the next one, and leaves paint wherever a paw touches the ground. A rain cloud comes behind and washes everything away. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.dabblewing`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Hold anywhere to curl up: Dab gets heavy, rushes down slopes and dives. Let go to spread the wings and glide. Space, enter and the down key work as well.

- **Swoops.** Land on a slope that goes down, curled up, and the paint runs ahead over the next hill. Three swoops in a row make a flow: faster, with a rainbow behind, and Smudges pop when Dab touches them. A clumsy landing ends it.
- **The rain** never stops. Dab can stand about a second of it.
- **Hills.** 54 of them, in six places: poppy fields, lily lakes, a toadstool wood, a windy coast, snowy fells and a canyon full of gaps. Each place brings its own ground and its own trouble. Every hill has three stars: get home, find the three suns, and paint enough of it. Suns add up over several runs.
- **The Smudges** are what goes wrong in a painting. Dive on Blots and Puffs, fly over Slicks, and wait for a Crackle to strike. A boss runs away at the end of each place. Catch it up to hit it; it has to rest now and then.
- **The Long Way** opens after the first boss. It goes on until the rain wins.
- **By moonlight** opens after the last boss: 54 other hills, steeper and with faster rain.
- **Coats** change Dab's colours, never how Dab flies. Stars win them; there's nothing to buy.

Lost tries in a row slow the rain down and tire the bosses sooner, until the hill is won.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :dabblewing:testDebugUnitTest :dabblewing:lintDebug :dabblewing:assembleDebug
adb install -r games/dabblewing/app/build/outputs/apk/debug/dabblewing-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/dabblewing/`

- `play/`: the rules, with no Android in them and unit-tested. `Run` is one run (its tuning is at the top), `Level` lists the hills and what each is made of, `Hills` makes the ground and puts things on it, always the same way for the same level, `Boss` has the bosses, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws a run, `Mesh` is the bent sheet that hills, water, snow and the rainbow are made of, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

In the tests, `Bot` is a scripted player. `LevelsTest` has a good one run over every hill eight times, by day and by moonlight, and checks that every sun can be reached and enough can be painted. A slow one, up to 0.4 seconds late and often doing nothing, must win every hill within twelve tries. It prints how each hill went, which is how they were tuned.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/dab.py` paints Dab in every coat.
- `python tools/art/things.py` paints the Smudges, the bosses, and everything on the hills.
- `python tools/art/places.py` paints the places, the logo and the icon. Give it `logo` or `icon` for only those.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

`tools/art/wash.py` is the paint itself: layers of colour that dry darker at the edge, run into wet paper and settle in its grain. The art scripts need skia-python, numpy, scipy and Pillow.

## What must not change

- The names in `Progress`, and the order of `Coat`, `FoeKind`, `Place` and `Level.ALL`: they are how progress is saved. Only add at the end.
