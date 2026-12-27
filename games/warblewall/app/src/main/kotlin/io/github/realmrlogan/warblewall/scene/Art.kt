package io.github.realmrlogan.warblewall.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.warblewall.Palette
import io.github.realmrlogan.warblewall.play.Bird
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.Hall
import io.github.realmrlogan.warblewall.play.Kind
import io.github.realmrlogan.warblewall.play.LANES
import io.github.realmrlogan.warblewall.play.Run
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
private fun Enum<*>.low() = name.lowercase()

/** One bird, singing or not. */
class BirdArt(assets: AssetManager, val bird: Bird, size: Int) {
    val calm = assets.picture("bird/${bird.low()}-calm").fit(size); val sing = assets.picture("bird/${bird.low()}-sing").fit(size); val asleep = assets.picture("bird/${bird.low()}-asleep").fit(size)
}

/** Scaled once to the size it's shown at, so that it isn't on every frame. */
fun Bitmap.fit(w: Int, h: Int = (w * height / width.toFloat()).roundToInt()): Bitmap = if (w == width && h == height) this else Bitmap.createScaledBitmap(this, max(1, w), max(1, h), true)

/** The wall behind everything, painted and as bare clay. */
class WallArt(assets: AssetManager, val hall: Hall) { val painted = assets.picture("place/${hall.low()}"); val bare = assets.picture("place/${hall.low()}-bare") }

/** Where things are for one size of screen. */
class Layout(val w: Int, val h: Int, dp: Float, left: Float, right: Float) {
    val upright = h > w
    /** How wide a lane is, and where the first one begins. */
    val lane = if (upright) (w * .95f / LANES).toInt() else (min(w * .5f, h * .92f) / LANES).toInt()
    val x0 = ((w + left - right) / 2 - lane * LANES / 2f).roundToInt()
    val x1 = x0 + lane * LANES
    /** What the birds sit on takes this much of the top when the screen is upright. */
    val top = if (upright) h * .15f else 0f
    val side = min(x0 - left, w - right - x1)
    val lead = if (upright) (top * .92f).toInt() else min(side * .92f, h * .46f).toInt()
    val small = if (upright) (top * .74f).toInt() else min(side * .56f, h * .30f).toInt()
    val heart = (if (upright) min(w * .06f, 44 * dp) else minOf(side / 5.2f, 48 * dp, h * .1f)).toInt()
    val safeLeft = left; val safeRight = right
}

/** The birds that sit on the first screen, and the cat below them. */
class TitleArt(assets: AssetManager, val w: Int, val h: Int, birds: List<Bird>) {
    val upright = h > w
    private val size = (if (upright) min(w * .30f, h * .20f) else min(w * .155f, h * .30f)).toInt()
    val birds = birds.map { BirdArt(assets, it, size) }
    val perch = assets.picture("part/perch").fit((size * 2.95f).toInt())
    val cat = if (upright) null else assets.picture("cat/loaf").fit((size * 1.7f).toInt())
    val x = w * if (upright) .5f else .755f
    val y = h * if (upright) .40f else .56f
    val step = size * .92f
}

/** Everything a song needs, made for one size of screen. Takes a moment, so make it away from the main thread. */
class SongArt(private val assets: AssetManager, val layout: Layout, run: Run, glaze: Glaze, choir: List<Bird>) {
    private val lane = layout.lane
    val perSecond = layout.h * io.github.realmrlogan.warblewall.play.LINE / run.above
    /** A tile's size. Lanes have a little air between them. */
    val wide = (lane * .94f).toInt(); val tall = (run.chart.tall * perSecond).toInt()
    private val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val g = glaze.low()
    private fun part(name: String, w: Float) = assets.picture("part/$name").fit(w.toInt())

    /** A plate of any height: its corners stay as they are, and the rest stretches. */
    private fun plate(name: String, w: Int, h: Int): Bitmap {
        val from = assets.picture("tile/$name"); val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(out); val n = from.width; val rim = 44; val r = min(rim * w / n, h / 2)
        val sx = intArrayOf(0, rim, n - rim, n); val dx = intArrayOf(0, r, w - r, w); val dy = intArrayOf(0, r, h - r, h)
        for (i in 0..2) for (j in 0..2) c.drawBitmap(from, Rect(sx[i], sx[j], sx[i + 1], sx[j + 1]), Rect(dx[i], dy[j], dx[i + 1], dy[j + 1]), p)
        return out
    }
    /** A long plate: the top of a normal one, so that its shine is right, over a plain middle and a foot. */
    private fun longPlate(name: String): Bitmap {
        val top = plate(name, wide, tall); val out = Bitmap.createBitmap(wide, longest, Bitmap.Config.ARGB_8888); val c = Canvas(out); val foot = min(wide * 44 / 192, tall / 4); val y = tall - foot
        // The middle has the edges of a plate and one even colour, and the top fades into it.
        c.drawBitmap(top, Rect(0, y - 2, wide, y), Rect(0, foot, wide, longest - foot), p)
        val thin = Bitmap.createBitmap(top, foot, y - tall / 6, wide - 2 * foot, tall / 6); val even = Bitmap.createScaledBitmap(thin, 1, 1, true).getPixel(0, 0)
        c.drawRect(foot.toFloat(), foot.toFloat(), (wide - foot).toFloat(), (longest - foot).toFloat(), Paint().apply { color = even })
        val fade = Paint().apply { shader = LinearGradient(0f, head * .75f, 0f, head.toFloat(), -1, 0, Shader.TileMode.CLAMP); xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        fun ending(from: Int, to: Int, down: Int, soft: Paint?) {
            val piece = Bitmap.createBitmap(wide, to - from, Bitmap.Config.ARGB_8888); val k = Canvas(piece); k.drawBitmap(top, 0f, -from.toFloat(), null); if (soft != null) k.drawPaint(soft); c.drawBitmap(piece, 0f, down.toFloat(), null)
        }
        c.drawRect(0f, 0f, wide.toFloat(), foot.toFloat(), Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) })
        ending(0, head, 0, fade); ending(y, tall, longest - foot, null)
        return out
    }
    /** As much of the top of a long tile as has to stay as it is. */
    val head get() = (tall * .7f).toInt()
    private fun Bitmap.with(top: Bitmap, share: Float, y: Float = .5f): Bitmap {
        val s = min(wide * share, tall * share * 1.12f); val k = s / max(top.width, top.height); val w = top.width * k; val h = top.height * k; val out = copy(Bitmap.Config.ARGB_8888, true)
        Canvas(out).drawBitmap(top, null, RectF((width - w) / 2, height * y - h / 2, (width + w) / 2, height * y + h / 2), p); return out
    }

    val off = plate("$g-off", wide, tall); val on = plate("$g-on", wide, tall); val gold = plate("gold", wide, tall)
    private val dark = List(4) { assets.picture("tile/$g-$it") }; private val bright = List(4) { assets.picture("tile/$g-$it-on") }
    val offs = Array(4) { off.with(dark[it], .80f) }; val ons = Array(4) { on.with(bright[it], .80f) }; val golds = Array(4) { gold.with(bright[it], .80f) }
    private val rows = run.chart.rows
    private fun any(what: (io.github.realmrlogan.warblewall.play.Row) -> Boolean) = rows.any(what)
    val bell = if (any { it.kind == Kind.RING }) assets.picture("part/bell").fit((min(wide * .72f, tall * .95f)).toInt()) else null
    val slides = if (any { it.kind == Kind.GLIDE }) assets.picture("part/slide").let { s -> arrayOf(off.with(s.turned(), .66f), off.with(s, .66f)) } else null
    val float = if (any { it.floats }) part("float", wide * .8f) else null
    val bud = if (any { it.bud }) plate("bud", wide, tall).with(assets.picture("part/bud"), .84f) else null
    val cat = if (any { it.cat >= 0 }) plate("cat", wide, tall).with(assets.picture("cat/curl"), .98f) else null
    val loaf = if (run.chart.naps.isNotEmpty()) assets.picture("cat/loaf").fit((lane * 2.1f).toInt()) else null
    val paw = if (any { it.swat }) assets.picture("cat/swipe").fit((lane * 1.7f).toInt()) else null
    val pawBack = paw?.turned()
    val cross = assets.picture("cat/cross").fit((lane * .9f).toInt()); val wideEyed = assets.picture("cat/wide").fit((lane * .9f).toInt())
    /** Long tiles, as long as the longest. Shorter ones show the foot of it under a top of their own. */
    val longest = ((rows.maxOf { it.long } + run.chart.tall) * perSecond).toInt().coerceAtMost(layout.h * 2)
    val longOff: Bitmap?; val longOn: Bitmap?; val longGold: Bitmap?

    init {
        val long = any { it.kind == Kind.HOLD }
        longOff = if (long) longPlate("$g-off") else null; longOn = if (long) longPlate("$g-on") else null; longGold = if (long) longPlate("gold") else null
    }

    /** What is stamped on the foot of a long tile. */
    val dots = Array(4) { bright[it].fit((min(wide, tall) * .8f).toInt()) }; val dims = Array(4) { dark[it].fit((min(wide, tall) * .8f).toInt()) }

    /** The plain tiles that roll by behind the song, one square taller than the screen. */
    val field: Bitmap = Bitmap.createBitmap(lane * LANES, lane * (ceil(layout.h / lane.toFloat()).toInt() + 1), Bitmap.Config.ARGB_8888).also { b ->
        val sq = assets.picture("part/wall").fit(lane); val c = Canvas(b); for (x in 0 until LANES) for (y in 0..b.height / lane) c.drawBitmap(sq, (x * lane).toFloat(), (y * lane).toFloat(), null); b.setHasAlpha(false)
    }
    val cord = assets.picture("part/cord").fit((lane * LANES * 1.03f).toInt(), (lane * .16f).toInt().coerceAtLeast(8))
    val heart = part("heart", layout.heart.toFloat()); val noHeart = part("noheart", layout.heart.toFloat())
    val star = part("star", layout.heart.toFloat()); val noStar = part("nostar", layout.heart.toFloat())
    val lead = BirdArt(assets, choir[0], layout.lead); val second = BirdArt(assets, choir[1], layout.small); val third = BirdArt(assets, choir[2], layout.small)
    val perch = part("perch", if (layout.upright) layout.w * .94f else layout.side * .94f)
    /** Short-lived bits: glaze in this set's colour, clay chips, gold leaf and notes. */
    val bits = arrayOf(part("drop", lane * .13f).dyed(Palette.of(glaze)), part("chip", lane * .17f), part("leaf", lane * .20f), part("note", lane * .22f))

    init { for (b in offs + ons + golds) { b.prepareToDraw() } }
}

fun Bitmap.turned(): Bitmap = Bitmap.createBitmap(this, 0, 0, width, height, android.graphics.Matrix().apply { setScale(-1f, 1f) }, true)
fun Bitmap.dyed(colour: Int): Bitmap = copy(Bitmap.Config.ARGB_8888, true).also { b -> Canvas(b).drawBitmap(this, 0f, 0f, Paint().apply { colorFilter = PorterDuffColorFilter(colour, PorterDuff.Mode.MULTIPLY) }) }
