# Jawbreaker

Side-on driving game for Android: a scrapyard machine with a steel jaw eats the machines that hunt it. Made for [Toybox](../../README.md). Works offline, with no ads and nothing to buy.

Eight worlds of eight tracks, each ending in a boss, an endless run, and eight machines to drive. Bolts pay for upgrades, stars open machines, and the three golden gears hidden on every track open gadgets and paint. Overdrive is a tougher second go at every finished track, and a jobs board gives small goals that pay bolts. The name is a working title.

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

- `run/`: the game. `Run`, `Machine`, `Hazards`, `Boss` (with one class for each boss) and `Track` are the rules, with no Android types. `World` lists the worlds, and has the `Layout` builder that tracks are written with. `RunScene` paints them and `RunView` runs the clock and reads thumbs.
- `garage/`: the upgrade rules (`Garage`), progress through the worlds and the machines they open (`Career`), both behind the `GarageStore` port, and the garage and map screens.
- `art/`: machines, bosses, hazards, scenery and metal panels, all drawn in code.
- `Sounds.kt`: plays `res/raw`, which `tools/make_sounds.py` generates. Change the recipe there, not the `.wav` files.

## Tuning

- Machines: `specOf` in `run/Machine.kt`. Bosses: the constants in each boss's own file.
- Pedals: `Thumbs` decides which one a finger holds, `throttle` in `run/Run.kt` what they ask for, and the top of `run/Machine.kt` how it tips and levels in the air. What the fourth button does: `run/Gadget.kt`.
- Hazards: how long each rests, warns and acts is in `Rig` in `run/Hazards.kt`. How much they hurt is at the top of `run/Run.kt`.
- Tracks: `run/Scrapyard.kt`, `Foundry.kt`, `Depot.kt`, `Refinery.kt`, `Shipyard.kt`, `Moonworks.kt`, `DeepFreeze.kt` and `Powerhouse.kt`. Each brings one new idea at most, says so in a hint, and sets how many machines to eat and how tough they are. A ramp more than 3.3 m high gets an upper road behind it by itself. `run/Endless.kt` has the pieces of the endless run, and `run/Overdrive.kt` says how much tougher a second go is.
- Prices: `Garage`. Stars and golden gears needed: `Ride` and `Coat` in `Career`, and `Gadget`. Star bonuses and the help for a player who keeps losing: `Career`. What the jobs ask for and pay: `Jobs`.

## Saved progress

Players have progress on their devices, in the preferences that `PrefsGarageStore` reads. Stars, gears and Overdrive crowns are saved by a track's place in the list, so new worlds only go at the end, and no track may be dropped or moved. Upgrades, machines, gadgets and paint are saved by name, so never rename one in the code (`title` is safe to change). Jobs are saved by number, so only add a `Task` with care: it changes what every number means. `ScreensTest` loads what versions 1.7 and 1.13 saved.

## Tests

`ScreensTest` opens every screen with Android's own drawing code and leaves pictures in `app/build/screens`.

`CareerTest` plays all eight worlds with two scripted drivers who buy upgrades as they go. It fails if a good driver has to grind, or if one who only holds the gas can never finish. `JobsTest` checks that a finished machine can beat every track in Overdrive.

## License

MIT, see [LICENSE](LICENSE). The bundled Saira Stencil One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-SairaStencilOne.txt`).
