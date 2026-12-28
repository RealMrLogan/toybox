# Performance

Every game has to run smoothly on the tablet we build for: the **Amazon Fire HD 10 (2023)**. It has a slow graphics chip for its 1920×1200 screen, so painting too much is the first thing that hurts.

There are two kinds of numbers, and only the second is what a player sees:

| | Where it comes from | What it's for |
|---|---|---|
| [The workload](#the-workload) | Counted on a computer by each game's `BenchTest`. **Not a tablet, and not a speed.** | Catches a game that got heavier before it is released. |
| [Real smoothness](#real-smoothness) | Timed by the games themselves on a real tablet, and shown in Toybox under Settings | Says whether a game really is smooth. When the two disagree, this one is right. |

## Real smoothness

Play a game for a minute or more, leave it, and open **Settings** in Toybox. **How smoothly games run** lists each game with the numbers from its last five plays of the same version. **Share these results** sends the list as text. Nothing leaves the tablet otherwise.

| | Smooth | Small hiccups | Stutters |
|---|---|---|---|
| Pictures shown, of those the screen had time for | 95% or more | 85% or more | less |
| The slowest second | at least 45 of 60 | at least 30 of 60 | less |
| The longest time one picture stayed | up to 0.1 s | up to 0.25 s | more |

The worst of the three decides. **Every game should be Smooth.** This is stricter than Google, whose [slow sessions](https://developer.android.com/games/optimize/vitals/slow-session) only count pictures that take longer than 1/20 s.

How it works: `Meter` in `gamekit` is part of every game, release builds too. Canvas games are timed by Android's `FrameMetrics`, and 3D games by when `GameSurface` gets to draw the next picture. It leaves out the first two seconds of a screen, anything under ten seconds, and screens that stand still. When a screen is left, it sends a few numbers to Toybox through the provider that also keeps the saves. An older Toybox ignores them.

## The workload

`BenchTest` in each game plays its busiest scenes as they would be on the Fire HD 10's screen, and counts what each picture asks of the tablet. The number that counts is the average over the busiest second.

| A picture may use | At most | Why |
|---|--:|---|
| Screens painted | 4 | How many times the whole screen is painted over. The chip (Mali-G52 MC2) manages roughly 7 to 10 in 1/60 s, and half of that leaves room. |
| Things drawn | 250 | Each costs the processor time. Lines, points or stamps of one picture drawn right after each other count as one. |
| Shapes among them | 25 | A `Path` or outlined text is worked out again every time. |
| Blurs, soft shadows, layers | 1 | Each is painted at least twice. |
| 3D draws | 100 | |
| Triangles | 100,000 | |
| Garbage | 1 KB | Memory thrown away. Cleaning it up is what causes sudden stutters. |

These limits are estimates, worked out from what the chip can do on paper. **They haven't been checked against a real Fire HD 10 yet.** Once there are real results, adjust them in `bench/`, in `Targets`: a game that stutters within the limits means that they are too loose.

### Scoreboard

Each number is the game's worst scene. A Canvas game's few 3D columns are empty.

<!-- scoreboard -->
| Game | Screens painted | Things drawn | Shapes | 3D draws | Triangles | Garbage |
|---|--:|--:|--:|--:|--:|--:|
| Dabblewing | 3.2 | 76 | 9 | – | – | 7 B |
| Dangledusk | 2.9 | 83 | 8 | – | – | 398 B |
| Fibbercake | 3.1 | 134 | 10 | – | – | 773 B |
| Fizzwhisker | 1.9 | 45 | 6 | – | – | 7 B |
| Flapjack | 2.0 | 231 | 24 | – | – | 0 B |
| Hopstitch | 1.0 | 43 | 4 | 41 | 98k | 15 B |
| Jawbreaker | 3.7 | 230 | 10 | – | – | 89 B |
| Jitterbox | 3.4 | 64 | 3 | – | – | 7 B |
| Leapleaf | 2.1 | 64 | 10 | – | – | 22 B |
| Moonmelt | 3.5 | 89 | 6 | – | – | 33 B |
| Parlantern | 3.1 | 111 | 15 | – | – | 44 B |
| Pinchpot | 3.1 | 167 | 10 | – | – | 53 B |
| Sandy Claws | 2.2 | 47 | 1 | – | – | 74 KB |
| Scamper | 1.0 | 28 | 17 | 36 | 56k | 303 B |
| Skiddlefrost | 3.7 | 117 | 17 | – | – | 340 B |
| Skidderwink | 1.1 | 35 | 6 | 40 | 52k | 22 B |
| Snack Horizon | 1.1 | 28 | 7 | 42 | 53k | 177 B |
| Sparklode | 2.2 | 59 | 11 | – | – | 287 B |
| Swishtail | 3.3 | 86 | 3 | – | – | 27 B |
| Tanglewick | 2.6 | 20 | 0 | – | – | 79 B |
| Waddlemore | 2.7 | 137 | 15 | – | – | 148 B |
| Warblewall | 1.4 | 50 | 1 | – | – | 7 B |
| Wigglewatt | 2.1 | 67 | 16 | 6 | 2k | 162 B |
<!-- /scoreboard -->

When the targets were set, 12 of the first 15 games were over a limit. The furthest were Jawbreaker (5.6 screens, 457 things drawn, 10 KB of garbage), Moonmelt (5.4 screens), Pinchpot (5.0 screens) and Snack Horizon (22 KB of garbage). Jawbreaker was compared picture by picture with how it was: it drives the same, and only which piece of flying scrap overlaps which has changed.

**One exception:** Sandy Claws may make 96 KB of garbage a picture. Nearly all of it comes from its physics library, dyn4j, in hundreds of places, and only while a castle is falling. Look at this game first on a real tablet. If it stutters, the way out is another physics library or our own.

### Measuring

```
./gradlew testDebugUnitTest --tests '*BenchTest*' --continue --no-build-cache   # all games, a few minutes; or :jawbreaker:testDebugUnitTest
python3 -I tools/performance.py                                # puts the results into the table above
```

A game over a limit fails its test, so CI refuses the change and the game isn't released. With `-i`, the test also prints which lines of the game paint the most, draw the most and make the garbage. The time in `build/bench.json` (`ms`) is this computer's and says nothing about a tablet.

### Adding it to a game

Copy the `BenchTest` of a game that is drawn the same way: Leapleaf's for Canvas, Scamper's for 3D. Play the real screens, not a part of them, and pick the scenes with the most going on: the last level, the last boss, an endless mode after a while, and the player in the most elaborate outfit. The scene has to go on for as long as it's measured, on a slow computer too: if the game loads in the background, wait for its own clock and don't count frames (Moonmelt), and if the bot can lose, let it try again (Pinchpot). Cards that open over a game, such as Pause, aren't measured; Pinchpot's paints 4.5 screens.

## What helped so far

- **Don't paint what nobody sees.** Call `paintsEverything()` from `gamekit` in a screen that paints every pixel itself, or Android fills the window with the theme's colour first. Don't `drawColor` under a full-screen picture. Cut a sliding skyline down to the part that shows.
- **Paint fixed things once.** Jawbreaker's pedals and gauges were a hundred small pieces a picture; now each is one stamp.
- **Draw the same things together.** One `drawLines` for all the sparks, and all scrap of one colour before the next.
- **Make nothing big on the main thread.** On a real Fire HD 10, the first pauses probably came from the moments between play: Jawbreaker painted every machine and the skyline again for each new run, and Pinchpot loaded its cards' pictures while drawing them. Take over what the last scene had, and make what comes next in the background while the result is on the screen (`SceneArt` in Jawbreaker).
- **Loop by index** in what runs every frame: `for (i in list.indices)`. `for (x in list)`, `any {}` and `forEachIndexed` on a list make an object each time.
- **No words made on the go.** Build names like `"path-$zone"` once.
