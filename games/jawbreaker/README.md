# Jawbreaker

Side-on driving game for Android: a scrapyard machine with a steel jaw eats the machines that hunt it. Made for [Toybox](../../README.md). Works offline, with no ads and nothing to buy.

Four worlds of eight tracks, each ending in a boss, and four machines to drive. The name is a working title.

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
- Hazards: how long each rests, warns and acts is in `Rig` in `run/Hazards.kt`. How much they hurt is at the top of `run/Run.kt`.
- Tracks: `run/Scrapyard.kt`, `Foundry.kt`, `Depot.kt` and `Refinery.kt`. Each brings one new idea at most, says so in a hint, and sets how many machines to eat and how tough they are. Progress is saved by position, so never add, drop or reorder tracks.
- Prices: `Garage`. Star bonuses and the help for a player who keeps losing: `Career`.

`ScreensTest` opens every screen with Android's own drawing code and leaves pictures in `app/build/screens`.

`CareerTest` plays all four worlds with two scripted drivers who buy upgrades as they go. It fails if a good driver has to grind, or if one who only holds the gas can never finish.

## License

MIT, see [LICENSE](LICENSE). The bundled Saira Stencil One font is under the SIL Open Font License (`app/src/main/assets/fonts/OFL-SairaStencilOne.txt`).
