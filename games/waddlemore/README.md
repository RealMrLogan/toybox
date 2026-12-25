# Waddlemore

Crowd runner for kids that is made of sums, with a world of painted wooden toys. A flock of ducks on wheels rolls along a toy road. Signs with numbers hang across it, the flock grows or shrinks by the one it goes under, and behind every pair of signs is a wall or a gap that only lets an exact number through. For about ages 5 to 10: the player picks what kind of sums, and the game finds how hard. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.waddlemore`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30.

## Playing

Slide up and down anywhere to steer. Tap a sign to run to it. The arrow keys, W and S steer as well, and space, enter and the right key hurry on.

- **Signs.** `+ 5` or `+ 2+4`? What the flock must come to hangs behind them, such as `= 10`, so it can be worked out before choosing. The flock slows down for that, almost to a stop, and nobody has to rush. Afterwards each sign turns to show what it would have made, and the whole sum floats up.
- **Walls and bridges** are behind every pair of signs on every road. With just the right number the wall bursts open, or the bridge builds itself. With any other the flock bounces back to the signs with as many as it had, and the sign it tried stays shut, so the next go is easier and nobody is ever stuck.
- **Golden nests** want an exact number too, but there is only one go. Later ones take two signs in a row to get there. Each has an egg.
- **Trouble.** Snappers, which are clothes-peg crocodiles, take one duck each, so the side with fewer is better. Toy blocks, rolling balls, holes, spinning tops and mallets are steered around.
- **A rush** comes after three right signs in a row.
- **Roads.** 48 of them, eight in each of six places. Every road has three stars: get home, hatch every egg, and get every sum but one right the first time. Eggs add up over several runs.
- **Bosses** wait on every eighth road. Every duck knocks one off a boss's number if the sign before it was right the first time, and every other duck if not.
- **Home.** The flock lines up in rows of ten, so it can be counted.
- **The Long Parade** opens after the first boss. It goes on until the flock runs out.
- **Flocks** are ten kinds of toy, only for looks. Stars win them; there's nothing to buy.

### The sums

There are five stages: Count, Add, Tens, Times and Master. Each has six steps, and `Learner` moves a player up and down them so that about four in five choices are right. It never leaves the stage that was picked; at the top of one, the game offers the next. Lost tries in a row make a road easier, until it's done.

Up to four players share a tablet, each with their own sums, roads and flock. The page with the sums shows how much of each kind was right. Nothing leaves the tablet.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :waddlemore:testDebugUnitTest :waddlemore:lintDebug :waddlemore:assembleDebug
adb install -r games/waddlemore/app/build/outputs/apk/debug/waddlemore-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/waddlemore/`

- `play/`: the rules, with no Android in them and unit-tested. `Sums` makes the signs and the numbers to reach, `Learner` picks how hard they are, `Run` is one run (its tuning is at the top), `Road` lists the roads and what each is made of, `Things` is what lies on them, and `Progress` is what each player keeps.
- `scene/`: the drawing. `Scene` draws a run, `Art` loads the pictures, and `Bits` is everything short-lived.
- `screens/`: the one activity, the game view, the cards, and the sounds.

In the tests, `Bot` is a scripted player. `RoadsTest` has some good ones walk every road at every stage, and checks that every star can be won. One that only guesses must get down every road too, and one that is always wrong must beat bosses far less often than one that is mostly right. It prints how each road went, which is how they were tuned.

## Art and sound

Everything is made by scripts, so change those and not the files they write:

- `python tools/art/toys.py build/toys` renders the flocks, the bosses, and everything on the road.
- `python tools/art/places.py build/places` renders the places, and `python tools/art/sign.py build/sign` the name and the icon.
- `python tools/make_art.py` then shrinks them into the game.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

`tools/art/wood.py` is the paint and the wood itself, with the lights and the camera. The art scripts need bpy, which is Blender as a Python module, and `make_art.py` needs numpy and Pillow. A full render takes well over an hour without a graphics card, so each script can be given the names of what to render.

## What must not change

- The names in `Progress`, and the order of `Stage`, `Skill`, `Flock`, `Place`, `BossKind` and `Road.ALL`: they are how progress is saved. Only add at the end.
