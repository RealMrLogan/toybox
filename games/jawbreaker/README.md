# Jawbreaker

Side-on driving game for Android: a scrapyard machine with a steel jaw eats the machines that hunt it. Made for [Toybox](../../README.md). Works offline, with no ads and nothing to buy.

Eight worlds of 16 tracks and eight machines to drive. The first eight tracks of a world lead to its boss; behind it wait eight that each ask for something else, such as a race, a hunt or a climb. Bolts pay for upgrades, stars open machines, and the three golden gears hidden on every track open gadgets. Nearly 90 cosmetics are bought, earned or come with a finished upgrade.

There is more to do than the worlds: Overdrive (a tougher second go at every finished track), an endless road, a scrap run (a roguelike of nine stops with a machine built on the way), a daily and a weekly run that are the same for everybody, jobs that pay bolts, and rebuilding (trade ten finished parts for a power that stays). The name is a working title.

- Package: `io.github.realmrlogan.jawbreaker` (never change it once released, or installed copies stop updating)
- Kotlin with plain platform Views. No AndroidX, no game engine. minSdk 30 (Android 11, so Fire tablets on Fire OS 8 work).

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :jawbreaker:testDebugUnitTest :jawbreaker:lintDebug :jawbreaker:assembleDebug
adb install -r games/jawbreaker/app/build/outputs/apk/debug/jawbreaker-debug.apk
```

Every CI run that touches the game also keeps its debug APK in the `debug-apks` artifact. Each run signs with a fresh debug key, so uninstall the last one before installing the next.

Debug builds install as `io.github.realmrlogan.jawbreaker.debug` ("Jawbreaker Dev").

## Releasing

Merging a change to this folder releases it to players once the game is listed in `catalog/`. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/jawbreaker/`

- `run/`: the game. `Run`, `Machine`, `Hazards`, `Boss` (with one class for each boss) and `Track` are the rules, with no Android types. `World` lists the worlds, and has the `Layout` builder that tracks are written with. `Goal` says what a track can ask for, and `Trail` puts a track for any goal together out of pieces, for the back halves (`BackHalf`), scrap runs and challenges. `RunScene` paints them and `RunView` runs the clock and reads thumbs.
- `garage/`: the upgrade rules (`Garage`), progress through the worlds and the machines they open (`Career`), cosmetics (`Look`), scrap runs (`Scrap`), daily and weekly runs (`Challenge`) and rebuilding (`Rebuild`), all behind the `GarageStore` port.
- `menu/`: every screen outside a drive. `Ui` has the plates, buttons and words that they are all made of, `Menu` the frame they share, and there is one class for each page. A page draws a button and says what it does in the same call.
- `art/`: machines, bosses, hazards, scenery and metal panels, all drawn in code.
- `Sounds.kt`: plays `res/raw`, which `tools/make_sounds.py` generates. Change the recipe there, not the `.wav` files.

## Tuning

- Machines: `specOf` in `run/Machine.kt`. Bosses: the constants in each boss's own file.
- Pedals: `Thumbs` decides which one a finger holds, `throttle` in `run/Run.kt` what they ask for, and the top of `run/Machine.kt` how it tips and levels in the air. What the fourth button does: `run/Gadget.kt`.
- Hazards: how long each rests, warns and acts is in `Rig` in `run/Hazards.kt`. How much they hurt is at the top of `run/Run.kt`.
- Tracks: `run/Scrapyard.kt`, `Foundry.kt`, `Depot.kt`, `Refinery.kt`, `Shipyard.kt`, `Moonworks.kt`, `DeepFreeze.kt` and `Powerhouse.kt`. Each brings one new idea at most, says so in a hint, and sets how many machines to eat and how tough they are. A ramp more than 3.3 m high gets an upper road behind it by itself. `run/Endless.kt` has the pieces of the endless run, and `run/Overdrive.kt` says how much tougher a second go is.
- Scrap runs: parts are in `Find`, and how tough each stop and tier is in `ScrapRun`. Challenges: `Challenge`. Changing how either picks its roads changes the one that players see today, and a run they are in the middle of.
- Prices: `Garage`. Stars and golden gears needed: `Ride` in `Career`, `Gadget`, and the `Need` of each cosmetic in `Look`. A page of the Style screen holds 15 cosmetics of a kind. Star bonuses and the help for a player who keeps losing: `Career`. What the jobs ask for and pay: `Jobs`.

## Saved progress

Players have progress on their devices, in the preferences that `PrefsGarageStore` reads. Stars, gears and Overdrive crowns are saved by a track's place in the list, so new worlds only go at the end, and no track may be dropped or moved. Upgrades, machines, gadgets, cosmetics, keepsakes and the parts of a scrap run are saved by name, so never rename one in the code (`title` is safe to change). Jobs are saved by number, so only add a `Task` with care: it changes what every number means. `ScreensTest` loads what versions 1.7, 1.13 and 1.27 saved.

## Tests

`ScreensTest` opens every screen with Android's own drawing code and leaves pictures in `app/build/screens`.

`CareerTest` plays all eight worlds with scripted drivers who buy upgrades as they go. It fails if a good driver has to grind, if one who pays ordinary attention gets stuck, or if one who only holds the gas gets through. `GoalsTest` does the same for the back halves, `ScrapTest` for scrap runs and `KeepPlayingTest` for challenges. `JobsTest` checks that a finished machine can beat every track in Overdrive.

## License

MIT, see [LICENSE](LICENSE). The bundled Saira Stencil One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-SairaStencilOne.txt`).
