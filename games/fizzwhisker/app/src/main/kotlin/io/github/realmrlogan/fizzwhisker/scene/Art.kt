package io.github.realmrlogan.fizzwhisker.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Suit

/** Every picture of a thing has this many pixels to a unit, as U in tools/art/ink.py. Walls and what stands before them have fewer. */
const val PIXELS = 120f
const val WALL_PIXELS = 100f
/** Where the captain's middle is on their own picture, in units from the top left, and how big they are shown. As W, H, OX and OY in tools/art/hero.py. */
const val HERO_X = 1.45f
const val HERO_Y = 1.62f

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun AssetManager.small(path: String) = picture(path).apply { setHasMipMap(true); prepareToDraw() }
val Enum<*>.file get() = name.lowercase()

/** How the captain can be drawn, and how far they lean, which the bottles do with them. */
enum class Pose(val lean: Float) { FLY0(14f), FLY1(14f), FALL0(2f), RUN0(8f), RUN1(8f), RUN2(8f), RUN3(8f), RUN4(8f), RUN5(8f), SIT(0f), OUCH(-24f), CHEER(-2f) }

enum class Bit { PUFF, STAR, DROP, BUBBLE, HEART, FLAKE, SCRAP }
enum class Word { ZAP, POW, CLONK, SPLAT, BOOM, MINTY, WHISKER, POP, HIT, YES }

/** The pictures that every run needs. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    val caps = Array(6) { assets.small("pick/cap$it") }
    val bubble = assets.small("pick/bubble"); val magnet = assets.small("pick/magnet"); val mint = assets.small("pick/mint"); val shaken = assets.small("pick/shaken"); val crate = assets.small("pick/crate")
    val bulb = assets.small("trap/bulb"); val zaps = Array(3) { assets.small("trap/zap$it") }
    val cork = assets.small("trap/cork"); val warn = assets.small("trap/warn"); val hot = assets.small("trap/warnhot")
    val lamp = assets.small("trap/lamp"); val beam = assets.small("trap/beam"); val aim = assets.small("trap/aim")
    val rod = assets.small("trap/rod"); val press = assets.small("trap/press")
    val heavies = Array(Place.entries.size) { assets.small("trap/heavy$it") }
    val shot = assets.small("boss/shot"); val blot = assets.small("boss/blot")
    /** For each of the two robots: two steps of walking, two of running away, and foamed. */
    val bots = Array(10) { assets.small("bot/${it / 5}-${BOTS[it % 5]}") }
    val ballBack = assets.small("ride/ball-back"); val ball = assets.small("ride/ball"); val shine = assets.small("ride/ball-shine")
    val legs = Array(2) { assets.small("ride/leg$it") }; val stompBack = assets.small("ride/stomp-back"); val stomp = assets.small("ride/stomp")
    val copterBack = assets.small("ride/copter-back"); val copter = assets.small("ride/copter"); val blades = Array(3) { assets.small("ride/blade$it") }
    val scoot = assets.small("ride/scoot"); val wheel = assets.small("ride/wheel")
    val boothBack = assets.small("ride/booth-back"); val booth = assets.small("ride/booth")
    val whale = assets.small("ride/whale"); val basket = assets.small("ride/basket")
    val bits = Array(Bit.entries.size) { assets.small("bit/${Bit.entries[it].file}") }
    val words = Array(Word.entries.size) { assets.small("word/${Word.entries[it].file}") }
    val shield = assets.small("bit/shield"); val blast = assets.small("bit/blast")
    private companion object { val BOTS = arrayOf("walk0", "walk1", "run0", "run1", "foam") }
}

/** The captain in one suit, with one jet, in every pose. */
class HeroArt(assets: AssetManager, val suit: Suit, val jet: Jet) {
    val poses = Array(Pose.entries.size) { assets.captain(suit, jet, Pose.entries[it]).apply { setHasMipMap(true); prepareToDraw() } }
}

/** The bottles go between what is behind them and what is in front. */
fun AssetManager.captain(suit: Suit, jet: Jet, pose: Pose): Bitmap {
    val back = picture("hero/${suit.file}-${pose.file}-back"); val bottles = picture("jet/${jet.file}"); val front = picture("hero/${suit.file}-${pose.file}-front")
    val all = Bitmap.createBitmap(back.width, back.height, Bitmap.Config.ARGB_8888); val c = Canvas(all)
    c.drawBitmap(back, 0f, 0f, null); c.save(); c.rotate(pose.lean, HERO_X * PIXELS, HERO_Y * PIXELS); c.drawBitmap(bottles, 0f, 0f, null); c.restore(); c.drawBitmap(front, 0f, 0f, null)
    back.recycle(); bottles.recycle(); front.recycle()
    return all
}

/** What one place looks like, and who waits there. */
class PlaceArt(assets: AssetManager, val place: Place) {
    val wall = assets.small("place/${place.file}-wall"); val floor = assets.small("place/${place.file}-floor"); val ceiling = assets.small("place/${place.file}-ceiling")
    val props = Array(3) { assets.small("place/${place.file}-prop$it") }
    /** The boss as it is, as it throws, and as it's hit. */
    val boss = Array(3) { assets.small("boss/${BOSSES[place.ordinal]}-${MOODS[it]}") }
    companion object { val BOSSES = arrayOf("crimper", "waffler", "steamer", "bookworm", "roller", "flatt"); val MOODS = arrayOf("calm", "bite", "hurt") }
}
