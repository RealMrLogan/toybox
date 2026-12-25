# Dangledusk

A rope-snipping puzzle game set in a shadow puppet theatre. A glowing spark hangs on threads, and a hungry baby dragon waits for it. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.dangledusk`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Swipe across a thread to snip it. The spark swings and falls the way a weight on a string does.

- **Lantern Street** has threads, boards, drums that bounce, and thorns that put the spark out.
- **Whispering Bamboo** adds spools, which throw a thread at the spark when it comes near, and fans to tap.
- **The Moonlit Sea** adds jellyfish, which carry it up until they're popped.
- **Caravan Dunes** adds the lamp. Slide it, and everything that hangs far from the screen moves its shadow. There are pins on rails as well.
- **The Clockwork Palace** adds doors, mills, and reels that wind while they're held.
- **Storm Peak** adds wind and moths, and mixes everything.

There are 72 scenes, twelve in each act. A scene has three stars: feed the friend, get all three fireflies in one go, and use no more touches than it takes. One scene that is too hard can be left for later. After two lost tries, "Show me how" stops time at every right moment and shows the touch, for one star.

**Bosses** end each act. They have the spark, and sandbags knock it out of them. The candle is the time that's left: a hit gives some back, and a miss takes some away. Each boss moves in its own way, and the last one in three. Lost tries make a boss slower to win.

**The Long Swing** opens after the first boss: from spool to spool, with the dark behind.

**Friends** are ten puppets to feed, only for looks. Stars win them; there's nothing to buy.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :dangledusk:testDebugUnitTest :dangledusk:lintDebug :dangledusk:assembleDebug
adb install -r games/dangledusk/app/build/outputs/apk/debug/dangledusk-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/dangledusk/`

- `play/`: the rules, with no Android in them and unit-tested. `Stage` is one go at a scene (its tuning is at the top), `Boss` is how each boss moves, `Level` reads a scene, `Scenes` holds all of them, and `Progress` is what the player keeps. `Strand` is how a thread looks, and changes nothing.
- `scene/`: the drawing. `Painter` draws a stage, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

## Making scenes

`tools/scenes.txt` says what each scene is made of, one to a line. `Director`, in the tests, makes `Scenes.kt` from it: it moves things about, has `Solver` play every version thousands of times at random, keeps the best one, and hangs the fireflies on a way through that is hard to find. Run its `main` with the two files, and the numbers of the scenes to make again. A stage always goes the same way for the same touches, so **a change to the physics in `Stage` means making every scene again**.

`ScenesTest` replays the touches that `Director` found, and has scripted players of every skill fight the bosses. `Tune` prints how the bosses go.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/friends.py`, `things.py` and `places.py` cut the puppets, the props, the places, the name and the icon. They need skia-python, numpy and Pillow; `shadow.py` is the leather and the light.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

The font is Aladin, under the [Open Font License](app/src/main/assets/fonts/OFL-Aladin.txt).

## What must not change

- The names in `Progress`, and the order of `Friend`, `Act` and the scenes: they are how progress is saved. Only add at the end.
