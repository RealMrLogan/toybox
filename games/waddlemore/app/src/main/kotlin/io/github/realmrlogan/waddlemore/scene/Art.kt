package io.github.realmrlogan.waddlemore.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.github.realmrlogan.waddlemore.play.BossKind
import io.github.realmrlogan.waddlemore.play.Flock
import io.github.realmrlogan.waddlemore.play.Op
import io.github.realmrlogan.waddlemore.play.Place

/** The toys have this many pixels to a unit. As in tools/art/toys.py. */
const val PIXELS = 120f
/** The ground: units from side to side, behind the road and before it, and how flat it lies. As in tools/art/places.py. */
const val LONG = 16f
const val BACK = 1.5f
const val FRONT = 2.2f
const val SQUASH = 0.78f
const val PROPS = 4

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun AssetManager.small(path: String) = picture(path).apply { setHasMipMap(true); prepareToDraw() }
val Enum<*>.file get() = name.lowercase()

/** The pictures that every road needs. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    val snappers = Array(2) { assets.small("road/snapper-$it") }
    val cubes = Array(4) { assets.small("road/cube-$it") }
    val bricks = Array(2) { assets.small("road/brick-$it") }
    val balls = Array(6) { assets.small("road/ball-$it") }
    val tops = Array(3) { assets.small("road/top-$it") }
    val mallets = Array(5) { assets.small("road/mallet-$it") }
    val nests = Array(2) { assets.small("road/nest-$it") }
    val signs = Array(Op.entries.size) { assets.small("road/sign-${Op.entries[it].file}") }
    val signBack = assets.small("road/sign-back")
    val house = assets.small("road/house"); val post = assets.small("road/post")
    val shadow = assets.small("flat/shadow"); val glow = assets.small("flat/glow"); val shaving = assets.small("flat/shaving"); val cloud = assets.small("place/cloud")
}

/** What one road needs: its place, its boss, and the flock. */
class PlaceArt(assets: AssetManager, val place: Place, val boss: BossKind?, val flock: Flock) {
    val ground = assets.picture("place/ground-${place.file}").apply { setHasAlpha(false); prepareToDraw() }
    val backs = Array(2) { assets.small("place/back-${place.file}-$it") }
    val props = Array(PROPS) { assets.small("place/prop-${place.file}-$it") }
    /** Three paints, and the one with the crown. */
    val ducks = Array(4) { assets.small("flock/${flock.file}-$it") }
    val bosses = if (boss == null) emptyArray() else Array(3) { assets.small("boss/${boss.file}-$it") }
}
