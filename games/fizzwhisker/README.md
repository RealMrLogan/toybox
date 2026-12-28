# Fizzwhisker

One-button flying game for kids, drawn like a comic book. Captain Fizzwhisker, a guinea pig with two bottles of soda for a jetpack, flies through the lairs of Doctor Flatt, who wants everything in the world to be flat. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.fizzwhisker`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Hold anywhere to fly, and let go to fall. Space, enter, W and the up key work as well.

- **Six places**, 420 metres each: the Fizz Works, the Pancake Kitchens, the Ironing Works, the Pressed Garden, the Printing House and the Flat Moon. Each brings new traps: sparkers, corks that aim, beams, presses that go up and down, and heavy things on balloons. After the last it goes round again, faster and with tougher bosses.
- **Bosses** wait at the end of each place. After every trick a shaken bottle comes by. Grabbing it fires it. Beating a boss opens the next place as a place to start from.
- **Rides** come in crates, and take a knock for the captain. All have one button too: the ball flips to the ceiling, the stomper hops and floats, the copter flaps, the scooter jumps twice, the booth zips to its arrow and the whale dives. Three steps of tuning each; a ride that is fully tuned brings a suit.
- **Gifts**: a bubble takes a knock, a magnet pulls in caps, and a mint starts FIZZ TIME, when the captain smashes through everything.
- **By a whisker**: getting past a trap very closely pays caps.
- **Last gasp**: shaken bottles that were picked up on the way are used once the captain is down. Tapping in the green gives a second wind, once a run, and more metres after that.
- **Missions**, three at a time, make an issue. After 20 issues a new volume begins, which asks for more and pays more.
- **Run of the day**: the same for everybody, worked out from the date, with a twist and three stars.
- **Gadgets** help a little, two at a time. **Suits** and **drinks** are only for looks. Caps are only found in the game.

Whoever is new, or had three short runs in a row, starts with a bubble.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :fizzwhisker:testDebugUnitTest :fizzwhisker:lintDebug :fizzwhisker:assembleDebug
adb install -r games/fizzwhisker/app/build/outputs/apk/debug/fizzwhisker-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/fizzwhisker/`

- `play/`: the rules, with no Android in them and unit-tested. `Run` is one flight, `Things` has the traps and gifts and how the captain moves in each ride, `Course` lays out the way, `Boss` has the bosses and their tricks, `Missions` and `Shop` are lists, and `Progress` is what the player keeps.
- `scene/`: the drawing. `Scene` draws a run, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

`Course` keeps to a line that can be flown and puts the traps around it, so there is always a way through. In the tests, `Bot` is a scripted player that looks ahead. `RunTest` has a sharp one fly more than 5 kilometres, checks that clumsier ones get less far but far enough to have fun, and that just holding on gets nobody anywhere.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/hero.py` draws the captain in every suit and pose, and the bottles.
- `python tools/art/things.py` draws the traps, gifts, robots, rides and words, and `python tools/art/bosses.py` the bosses.
- `python tools/art/places.py` draws the places, and `python tools/art/title.py` the logo, the icon and the opening strip.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

`tools/art/ink.py` is the pen: thick ink lines, flat colours, and dots for the shade. The art scripts need skia-python, numpy and Pillow.

The fonts are Bangers and Comic Neue, both under the SIL Open Font License, which is in the app beside them.

## What must not change

- The names in `Progress`, and the order of `Suit`, `Jet`, `Gadget`, `Ride`, `Place` and `Mission.ALL`: they are how progress is saved. Only add at the end.
