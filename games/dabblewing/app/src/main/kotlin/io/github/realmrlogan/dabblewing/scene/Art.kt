package io.github.realmrlogan.dabblewing.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.dabblewing.play.BossKind
import io.github.realmrlogan.dabblewing.play.Coat
import io.github.realmrlogan.dabblewing.play.FoeKind
import io.github.realmrlogan.dabblewing.play.Place

/** Every small picture has this many pixels to a unit. Same as U in tools/art/wash.py. */
const val PIXELS = 72f
/** The same for what the near hills are filled with, and how far down in it the line is that Dab slides on. As in tools/art/places.py. */
const val HILL_PIXELS = 64f
const val HILL_TOP = 48f
const val STANDS = 4

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun AssetManager.small(path: String) = picture(path).apply { setHasMipMap(true); prepareToDraw() }
val Enum<*>.file get() = name.lowercase()

enum class Pose { GLIDE0, GLIDE1, TUCK, SLIDE0, SLIDE1, DIZZY, CHEER }

/** The pictures that every run needs. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    val foes = Array(FoeKind.entries.size) { assets.small("foe/${FoeKind.entries[it].file}") }
    val bolt = assets.small("foe/bolt")
    val drops = Array(5) { assets.small("item/drop$it") }
    val sun = assets.small("item/sun"); val kite = assets.small("item/kite"); val beam = assets.small("item/beam")
    val shroom = assets.small("item/shroom"); val wisp = assets.small("item/wisp"); val home = assets.small("item/home")
    val splats = Array(4) { assets.small("bit/splat$it") }
    val trail = fill(assets, "bit/trail"); val sketch = fill(assets, "hill/sketch"); val drift = fill(assets, "hill/drift"); val water = fill(assets, "hill/water")
    val rain = assets.small("place/rain"); val cloud = assets.small("place/cloud")
}

/** Paints with the picture at [path], over and over from side to side. */
private fun fill(assets: AssetManager, path: String) = Paint(Paint.FILTER_BITMAP_FLAG).apply { shader = BitmapShader(assets.picture(path).apply { prepareToDraw() }, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP) }

/** What one place needs, for one size of screen, with Dab in one coat. */
class PlaceArt(assets: AssetManager, val place: Place, val moon: Boolean, boss: BossKind?, coat: Coat, val w: Int, val h: Int) {
    val sky = sky(assets, "place/${place.file}-${if (moon) "moon" else "day"}")
    val far = Array(2) { assets.small("far/${place.file}-$it") }
    val hill = fill(assets, "hill/${place.file}")
    /** Each thing that stands on the hills in pencil and then in paint. */
    val stands = Array(STANDS * 2) { assets.small("scenery/${place.file}-${it / 2}${if (it % 2 == 0) "-pencil" else ""}") }
    val sails = if (place == Place.MILLS) assets.small("scenery/sails") else null
    val boss = if (boss == null) emptyArray() else Array(3) { assets.small("boss/${boss.file}-${MOODS[it]}") }
    val dab = Array(Pose.entries.size) { assets.small("dab/${coat.file}-${Pose.entries[it].file}") }

    /** The part of the picture that this screen shows, at its size. */
    private fun sky(assets: AssetManager, path: String): Bitmap {
        val whole = assets.picture(path); val k = maxOf(w / whole.width.toFloat(), h / whole.height.toFloat())
        val sw = (w / k).toInt().coerceAtMost(whole.width); val sh = (h / k).toInt().coerceAtMost(whole.height); val x = (whole.width - sw) * 3 / 4
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
            b.setHasAlpha(false); Canvas(b).drawBitmap(whole, Rect(x, 0, x + sw, sh), RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG)); whole.recycle(); b.prepareToDraw()
        }
    }
    companion object { val MOODS = arrayOf("run", "hit", "rest") }
}
