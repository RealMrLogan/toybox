# How a Toybox game behaves

What a player can count on in every game, and how to build it. To set up, list and release a game, see [adding-a-game.md](adding-a-game.md).

Each game has its own art, rules and feel. These are the parts that stay the same.

## Before it goes in the store

- [ ] [Exit](#exit) on the first screen opens Toybox, also when the game was opened from the home screen
- [ ] [Back](#back) goes up one step, and never throws away a run without warning
- [ ] Everything in it [works offline](#offline)
- [ ] The game [pauses itself](#pausing) and goes quiet when it leaves the screen
- [ ] [Sound can be turned off](#sound), and stays off next time
- [ ] [Buttons](#buttons-and-words) make sense to a child who can't read
- [ ] It fits a [phone and a tablet](#screens)
- [ ] It [runs smoothly](#running-smoothly) on a slow tablet
- [ ] [Progress](#saved-progress) survives leaving half way, and an update
- [ ] The rules have [tests](#code-and-tests), and the game has a README
- [ ] Every font, library and sound that isn't ours has its [licence](#art-sound-and-licences) in the app

## Exit

The game's first screen has a button that goes back to Toybox:

```kotlin
import io.github.realmrlogan.gamekit.exitToToybox

pill(this, "Exit", ButtonStyle.SECONDARY, Icon.EXIT, says = "Exit to Toybox") { exitToToybox() }
```

- `exitToToybox()` opens Toybox and closes the game. Don't use `finish()` or `finishAndRemoveTask()` for this: they only close the game, which leaves a child who came from the home screen on the home screen. If Toybox isn't installed, `exitToToybox()` just closes the game.
- It needs nothing in the game's manifest. `gamekit` adds the `<queries>` entry that lets a game see Toybox.
- Use `Shapes.EXIT` for the icon, so that it looks the same everywhere. Add the word "Exit" where there's room. The button itself is in the game's own style.
- Keep it on the first screen only, away from Play. During a run a stray tap would end the game, so a run has Pause, and the pause card has the way to the first screen.
- Save before you show the first screen, because Exit doesn't ask "are you sure?".

## Back

Android's Back goes up one step: from a run to the pause card, from there to the first screen, and from any other card or screen to the one before it. On the first screen, leave Back to Android, which closes the game.

- With an activity for each screen, Android does most of this. The run still has to keep what was earned in `onPause`.
- With one activity and cards over it, use `BackListener` from `gamekit`, and turn it on whenever the first screen isn't showing. It covers Android 13 and later. Android 11 and 12 call `onBackPressed`, so override that too. `PlayActivity` in Scamper and Snack Horizon do both.

## Offline

Once a game is installed, all of it works with no connection: every level, picture, voice and reward, from the first start. Only Toybox uses the internet, to get and update games.

- Don't ask for `android.permission.INTERNET`. Without it Android gives the game no network, so nothing can depend on one by accident. The catalog refuses a game that has it, also when a library added it.
- Put everything in the APK: fonts, sounds, music, recorded voices, models and word lists. Nothing is downloaded on first use.
- Android's own text-to-speech and speech recognition may need a download or a connection, depending on the device. Don't build a game on them: ship recordings.
- Work out what is the same for everybody, such as a run of the day, from the date. Jawbreaker's `Challenge` does.

## Pausing

- Pause a live run in `onPause`, and when `onWindowFocusChanged` says the focus is gone: the notification shade or a call doesn't always pause the activity.
- Stop the clock, sounds and music. Come back to the pause card, not to a run that's already moving.
- Limit the time step after a stall, so nothing leaps: `coerceIn(0f, 1 / 20f)` on the seconds since the last frame. `GameSurface` does this.
- If a run can go for long without a touch, keep the screen on with `FLAG_KEEP_SCREEN_ON`.

## Sound

- A sound button on the first screen, saved with the progress. If there's music, it can be turned off by itself.
- Short effects: `gameSounds()`. Music: `Music`, which fades between pieces, and stays quiet while the player's own music or audiobook is on.
- Never rely on sound alone. Many children play with it off.

## Buttons and words

- Draw an icon on every button that matters, and give icon-only buttons a `contentDescription` for screen readers.
- Buttons are at least 48 dp each way, and the ones used most are bigger.
- Guard buttons that open a screen against a double tap, which would open it twice. See `leaving` in Flapjack's `MenuActivity`.
- Use few, short, kind words: "Nearly there!", not "Game over". Help a child who keeps losing, quietly.
- Say what is locked and what opens it.
- Links, accounts, ads and purchases have no place in a game.

## Screens

- Fullscreen: a `NoActionBar.Fullscreen` theme, and `goFullscreen()` each time the window gets the focus.
- Work in dp from the size you're given. Check at least 1280×800 (tablet), 800×360 and 640×360 (phones on their side), and 360×640 if the game turns upright. Buttons mustn't cover each other or the game.
- Turning the screen mustn't lose the run. List `orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden` in `android:configChanges`, and lay out again when the size changes.
- If the game only works one way up, use `sensorLandscape` with `android:appCategory="game"`. Large screens ignore the orientation of other apps.

A manifest to start from:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <!-- Only for a 3D game. -->
    <uses-feature android:glEsVersion="0x00030000" android:required="true" />
    <application android:label="${appLabel}" android:icon="@mipmap/ic_launcher" android:appCategory="game"
        android:theme="@android:style/Theme.Material.Light.NoActionBar.Fullscreen">
        <activity android:name=".screens.PlayActivity" android:exported="true"
            android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

## Running smoothly

The target is a steady 60 frames a second on an Amazon Fire HD 10 (2023). [performance.md](performance.md) has the limits, how every game does, and how to measure. That is 16 ms for everything in a frame, so aim to do the game's own work in 8 ms.

**Every game**

- Allocate nothing while a run is going: no new `Paint`, `Path`, `RectF`, list, string or lambda per frame. Make them once and reuse them. Garbage collection is what usually causes a stutter.
- Put a limit on everything that can pile up, such as sparks, coins and enemies, and recycle them from a fixed array.
- Skip what is off the screen, in the rules as well as the drawing.
- Load pictures, models and sounds before the run starts, not at first use.
- Stop drawing when nothing moves, and always in `onPause`. It saves the battery.

**Drawn with Canvas**

- Draw costly art ahead of time, as a picture or into a bitmap once per size. Blurs, shadow layers and big gradients are too slow for every frame.
- Keep pictures close to the size they're shown at. A full-screen one takes about 4 MB of memory at 1280×800, and four times that at twice the size.
- Ask for the next frame with `postInvalidateOnAnimation()`.

**Drawn in 3D**

- Use `GameSurface`. It draws at most 1600 pixels across and scales up, and it runs the game on the drawing thread. The main thread steers, so both must lock the game.
- Draw everything that shares a model in one call with `Mesh.drawMany`.
- Use vertex colours instead of textures, simple shaders, and as little see-through overlap as possible.

**Checking it**

1. Give the game a `BenchTest` ([how](performance.md#adding-it-to-a-game)). It fails when a scene asks too much of the tablet.
2. Show the frame rate and the slowest frame's work in a corner of debug builds. `GameSurface` has both as `fps` and `slowestMs`; Sandy Claws' `FrameMeter` does it for Canvas.
3. Play the busiest part of the game for a few minutes on a real, slow tablet, then look under Settings in Toybox: it says how smoothly the game ran. An emulator can't tell you: it draws with the computer's graphics card, or without one. Look for a steady 60, and a slowest frame under 16 ms.
4. `slowestMs` doesn't include the graphics chip's own time. If it's low but `fps` is too, there's too much to draw: try fewer pixels, less overlap or simpler shaders.
5. For a Canvas game, `adb shell dumpsys gfxinfo io.github.realmrlogan.mygame.debug` counts the slow frames. It doesn't see what `GameSurface` draws.

If nobody has tried the game on a real tablet yet, say so in the pull request.

## Saved progress

- Keep it in `SharedPreferences`, behind a small interface so that the rules can be tested without Android.
- Save as things happen, and pay out what was earned so far when a run is left half way. Pay it once.
- An update must read what older versions saved. Never rename a key. If you save something by its place in a list, never reorder or remove, and only add at the end. If you save it by name, never rename it.
- Something missing or unreadable means "not earned yet", never a crash.
- Debug builds install as another app, with their own progress.

Deleting a game doesn't lose its progress, and the game does nothing for it. `SaveProvider` in `gamekit` is merged into every game:

- Each time a screen of the game stops, it sends Toybox a copy of all the game's `SharedPreferences`. Toybox keeps the last one, also when the game is gone. **Only `SharedPreferences` are kept**, so don't save progress in files of your own.
- The first time a new install starts, before the game reads anything, it asks Toybox for the copy and puts it back. This happens once, and never replaces progress made in the same install.
- "Clear save data" in Toybox empties the game's `SharedPreferences` and closes the game.
- Both sides check that the other is signed with Toybox's key. Without Toybox, or with one too old to keep saves, the game plays as before.
- The provider names, the call names and the format in `SaveText` are shared between apps that update at different times. Only ever add to them.

## Code and tests

- Kotlin with plain platform Views. No AndroidX and no game engine: the games stay small and quick to open. Ask before adding a library.
- Keep the rules apart from the drawing, in a package that imports nothing from Android. The usual shape is `play/` for the rules, `screens/` for activities, and `scene/` or `art/` for drawing.
- Put the numbers that tune the game together, at the top of the file that uses them.
- Test the rules, and have a scripted player show that every level can be won. Jawbreaker's `CareerTest` and Scamper's `Autopilot` also check that it's never unfair or a grind.
- `ScreensTest` in Jawbreaker opens the real screens in a unit test and saves pictures of them. That's a quick way to check a layout without a device.
- Look in `gamekit/` first, and move something there once a second game needs it. A change there is checked against every game, but [releases none of them](adding-a-game.md#releasing).

Each game's `README.md` says what the game is, how to play, how to build it, where things are in the code, and what must not change. Copy the shape of another game's.

## Art, sound and licences

- Commit the script that makes the art, models or sounds, in the game's `tools/` or `art/`, and change the script rather than its output.
- The launcher icon and the store's `icon.png` show the same picture, and it looks like the game. Make the launcher icon adaptive, and check it in a circle.
- Fonts, libraries and anything else we didn't make need a licence that allows this, with its text in the app: `assets/fonts/OFL-<font>.txt` for fonts, `assets/licenses/` for the rest. Name them in the README.
- The game is inspired by others, never copied: its own name, characters, art, levels and sounds.
- The game's folder has a `LICENSE`.
