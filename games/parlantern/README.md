# Parlantern

A game for learning another language, for older children. You keep a stall at a travelling night market where everybody speaks the language you're learning. English, Spanish, French, German and Danish, and any of them can be the one you speak or the one you learn. For about ages 8 to 12, who can read their own language. Built for low-end Android 11+ tablets (including Fire tablets), for the [Toybox](../../README.md) store.

- Package: `io.github.realmrlogan.parlantern`. Once it has been released, it can't change.
- Kotlin with plain platform Views, no AndroidX and no game engine. Everything is drawn on a `Canvas`. minSdk 30, landscape only.
- It works offline, voices included. It never uses the microphone and must not start to: that was asked for.

## Playing

- **Hand it over.** A customer says what they want, and you put it on the tray: the right things, as many as they said, in the colour they said.
- **Say it.** Answer from word tiles. The picture shows what to say: what to order, what it costs, whether you have it, where it stands, what the weather is like. Your sentence is said aloud before the customer reacts to it.
- **Show the way.** Somebody is lost. Build directions, and they walk exactly where you told them.
- **Put it there.** Under the table, in the box, on the chair. Tap the thing and then the place, or drag it.
- **When it's wrong** nobody is cross. They say what you gave them or what you said, and what that means, and ask again. After two slips the answer is shown to copy.
- **Help.** The magnifying glass shows the meaning and the next tile. The first uses in a night are free, and then each costs a coin of that tip.
- **Hearing.** Tap the speech bubble to hear it again, and once more to hear it slowly. Words that are known well are sometimes only said, not written.
- **The lantern** beside a customer burns down while they wait. When it's out they tip less, and that is all. It doesn't burn while a word is new.
- **Nights.** 48 of them, eight in each of six towns. A night teaches up to six new words, which can be heard before it starts. Three stars: finish, get three in four right the first time, and get all but one right. A night that is done can be done again by ear.
- **The Long Night** opens after the first town, and goes on until three slips.
- **The stall.** Coins buy tea, a tip bowl and a magnifying glass, and awnings, lanterns and company for the counter. Some can only be won with stars.
- **Regulars.** Twelve of them, each fond of the same words. They get fonder of the stall the more they are served.

### Remembering

`Memory` keeps how well each word is known, from 0 to 6, and the night it should come back. Right the first time moves it up and further away; wrong brings it back the same night. `Maker` picks what customers ask for: words that are new tonight first, then those that are due, then the rest.

Up to four players share a tablet, each with their own languages and stall. Each language a player learns has its own nights and words. Nothing leaves the tablet.

Debug builds show the frame rate during play.

## Build

From the repo's root, with JDK 21 and the Android SDK (platform 37; put its path in `local.properties`):

```sh
JAVA_HOME=/path/to/jdk21 ./gradlew :parlantern:testDebugUnitTest :parlantern:lintDebug :parlantern:assembleDebug
adb install -r games/parlantern/app/build/outputs/apk/debug/parlantern-debug.apk
```

The tests also draw every screen into `app/build/screens/`, at tablet and phone sizes.

## Releasing

It's in the store, so every merge to `main` that changes it reaches players. See [Releasing](../../docs/adding-a-game.md#releasing).

## Layout

`app/src/main/kotlin/io/github/realmrlogan/parlantern/`

- `play/`: the rules, with no Android in them and unit-tested. `Words` reads the books, `Night` lists the nights and what each teaches, `Visit` thinks up what customers want, `Shop` is one night at the stall, `Streets` is the map, `Memory` is what's known, and `Progress` is what each player keeps.
- `scene/`: the drawing. `Art` loads the pictures and dyes the goods, `Painter` and `Stall` draw, and `Lettering` sets text and tiles.
- `screens/`: the one activity, the stall's view, the cards, the voices and the sounds.

In the tests, `Bot` is a scripted player. `NightsTest` has it serve every customer of every night in every language, and `ScreensTest` does it with taps.

## Words and voices

Everything a customer or player can say is made by `python tools/words/sentences.py` out of `lexicon.py` (the words, their genders and their plurals) and the grammar in `sentences.py`. `menus.py` is what the buttons say. A row has the same name in every book, so any language can be paired with any other.

`python tools/voice.py` then has them spoken, listens back with a speech recogniser, speaks again what was misheard, and packs all clips of a language into one file. The top of the script says how.

The sentences were checked with dictionaries and grammar checkers, and the voices by machine. No native speaker has gone over them yet. Danish deserves it most, since there was no grammar checker for it.

The voices come from [Piper](https://github.com/OHF-Voice/piper1-gpl) models, listed with their licences in `assets/licenses/voices.txt`. The French, German and Danish models started out from Piper's English "lessac" model.

To add a language: add it to `Lang`, at the end, and follow the note at the top of `lexicon.py`.

## Art and sound

Made to look like screen-printed travel posters, by scripts, so change those and not the files they write:

- `python tools/make_art.py` draws and prints everything. The shapes are in `tools/art/goods.py`, `folk.py` and `places.py`, and `press.py` is the printing: flat inks with grain and spatter. It needs numpy, Pillow, Node and Playwright's Chromium.
- `python tools/make_sounds.py` makes the sound effects, and `python tools/make_music.py` the music. They need numpy, and the music needs ffmpeg.

The letters are [Jost](https://github.com/indestructible-type/Jost), under the SIL Open Font License in `assets/fonts/OFL-Jost.txt`.

## What must not change

- The names in `Progress`, `Lang`, `Extra` and `Tool`, the keys of the words in `lexicon.py`, and the order of `Folk` and `Night.ALL`: they are how progress is saved. Only add at the end.
