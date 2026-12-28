package io.github.realmrlogan.skiddlefrost.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import io.github.realmrlogan.skiddlefrost.Palette
import io.github.realmrlogan.skiddlefrost.fade
import io.github.realmrlogan.skiddlefrost.lift
import io.github.realmrlogan.skiddlefrost.play.Hat
import io.github.realmrlogan.skiddlefrost.play.Place
import io.github.realmrlogan.skiddlefrost.play.Ride
import kotlin.random.Random

/** Every small picture has this many pixels to a unit. Same as U in tools/art/glass.py. */
const val PIXELS = 90f
/** The sheet of frost covers this many units before it starts again. */
const val FROST_UNITS = 21f

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun AssetManager.small(path: String) = picture(path).apply { setHasMipMap(true); prepareToDraw() }
val Enum<*>.file get() = name.lowercase()

enum class Pose { SIT, FAST, AIR, CHEER, WAIT, BALL, DIZZY }

/** The pictures that every ride needs. Takes a moment to load, so make it away from the main thread. */
class Art(assets: AssetManager) {
    val mallow = assets.small("thing/mallow"); val mug = assets.small("thing/mug"); val steam = assets.small("thing/steam"); val cup = assets.small("thing/cup"); val burr = assets.small("thing/burr")
    val bell = assets.small("thing/bell"); val hole = assets.small("thing/hole"); val hole2 = assets.small("thing/hole2"); val wisp = assets.small("thing/wisp"); val thaw = assets.small("thing/thaw")
    val star = assets.small("thing/star"); val drop = assets.small("thing/drop"); val flake = assets.small("thing/flake")
    val poses = Array(Pose.entries.size) { assets.small("teasel/${Pose.entries[it].file}") }
    val corner = assets.small("glass/corner")
    val frost = BitmapShader(assets.picture("glass/frost").apply { setHasMipMap(true); prepareToDraw() }, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
}

/** What Teasel has on, and sits on. */
class Outfit(assets: AssetManager, val hat: Hat, val ride: Ride) { val cap = assets.small("hat/${hat.file}"); val bobble = assets.small("hat/${hat.file}-bobble"); val sled = assets.small("ride/${ride.file}") }

/** How much of the screen the window frame takes on each side, in pixels. */
data class Frame(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** What one place needs, for one size of screen: the view, the same through the frost, and the window frame. */
class PlaceArt(assets: AssetManager, val place: Place, val w: Int, val h: Int, val frame: Frame) {
    val view = assets.picture("place/${place.file}").apply { setHasMipMap(true); prepareToDraw() }
    /** The view, for lines to show it. Turned round at its edges, so that it never ends. */
    val clear = BitmapShader(view, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
    private val soft = assets.picture("place/${place.file}-frost")
    val pale = BitmapShader(soft, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR)
    val softScale = view.width / soft.width.toFloat()
    val glassW = w - frame.left - frame.right; val glassH = h - frame.top - frame.bottom

    val left = beam(frame.left, h, upright = true, 1); val right = beam(frame.right, h, upright = true, 2)
    val top = beam(glassW, frame.top, upright = false, 3); val bottom = beam(glassW, frame.bottom, upright = false, 4)

    /** One side of the frame, with its grain, painted once. */
    private fun beam(bw: Int, bh: Int, upright: Boolean, seed: Int): Bitmap {
        val b = Bitmap.createBitmap(maxOf(1, bw), maxOf(1, bh), Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val base = Palette.frame(place); val across = (if (upright) bw else bh).toFloat(); val long = (if (upright) bh else bw).toFloat()
        val tones = intArrayOf(lift(base, 0.22f), base, lift(base, -0.10f), lift(base, -0.34f))
        p.shader = if (upright) LinearGradient(0f, 0f, across, 0f, tones, null, Shader.TileMode.CLAMP) else LinearGradient(0f, 0f, 0f, across, tones, null, Shader.TileMode.CLAMP); c.drawPaint(p); p.shader = null
        val r = Random(seed); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        repeat((across / 5).toInt() + 3) { // grain
            val a = r.nextFloat() * across; val from = r.nextFloat() * long; val to = from + long * (0.15f + 0.4f * r.nextFloat()); p.strokeWidth = 1f + 2f * r.nextFloat(); p.color = (if (it % 3 == 0) lift(base, 0.4f) else lift(base, -0.4f)).fade(46 + r.nextInt(40))
            if (upright) c.drawLine(a, from, a + r.nextFloat() * 4, to, p) else c.drawLine(from, a, to, a + r.nextFloat() * 4, p)
        }
        b.setHasAlpha(false); b.prepareToDraw()
        return b
    }

    /** Puts the view behind the glass, moved by ([ox], [oy]) of its spare edge. [bigger] than the glass, so that there's room to move. */
    fun aim(ox: Float, oy: Float, m: Matrix) {
        val k = maxOf(glassW / view.width.toFloat(), glassH / view.height.toFloat()) * BIGGER; val x = frame.left + glassW / 2f - view.width * k / 2 - ox; val y = frame.top + glassH / 2f - view.height * k / 2 - oy
        m.setScale(k, k); m.postTranslate(x, y); clear.setLocalMatrix(m); m.setScale(k * softScale, k * softScale); m.postTranslate(x, y); pale.setLocalMatrix(m)
    }
    private companion object { const val BIGGER = 1.08f }
}
