package io.github.realmrlogan.fibbercake.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.fibbercake.lift
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.Hunt
import io.github.realmrlogan.fibbercake.play.Knife
import io.github.realmrlogan.fibbercake.play.Outlines
import io.github.realmrlogan.fibbercake.play.SIDE
import io.github.realmrlogan.fibbercake.play.Shape
import io.github.realmrlogan.fibbercake.play.Stage
import io.github.realmrlogan.fibbercake.play.World
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

fun AssetManager.picture(path: String): Bitmap = open("art/$path.webp").use(BitmapFactory::decodeStream)
fun Enum<*>.low() = name.lowercase()

/** Scaled once to the size it's shown at, so that it isn't on every frame. */
fun Bitmap.fit(w: Int, h: Int = (w * height / width.toFloat()).roundToInt()): Bitmap = if (w == width && h == height) this else Bitmap.createScaledBitmap(this, max(1, w), max(1, h), true)

/** Who comes to eat. Two live at each table. */
enum class Species(val fur: Int) {
    MOOCH(0xFFF48BB0.toInt()), CRUMBLE(0xFFEFA850.toInt()), ZIB(0xFF4C93E8.toInt()), BONGO(0xFF74C85C.toInt()), MULCH(0xFF8A5C38.toInt()), NETTLE(0xFFA56ADF.toInt()),
    BRINE(0xFF3FC4BC.toInt()), DUNE(0xFFF0CB7C.toInt()), SPROCKET(0xFF8E97AB.toInt()), RUST(0xFFE35C48.toInt()), GLOAM(0xFF4148A8.toInt()), YETI(0xFFD5E4F2.toInt());

    companion object {
        /** The [i]th guest of a level: the two of that table take turns, and the last table has everyone. */
        fun of(world: World, level: Int, i: Int) = if (world == World.CAMP) entries[(10 + level * 5 + i * 3) % 12] else entries[world.ordinal * 2 + (level + i) % 2]
    }
}

/** Where things are for one size of screen. */
class Layout(val w: Int, val h: Int, val dp: Float, val left: Float, val right: Float, guests: Int, title: Boolean = false) {
    val upright = h > w
    /** How wide the cake's square is. */
    val side = if (title) (if (upright) min(w * .72f, h * .38f) else min(h * .86f, w * .52f)) else if (upright) min(w * .90f, h * (if (guests > 2) .46f else .50f)) else min(h * (if (guests > 2) .78f else .86f), w * .50f)
    val unit = side / SIDE
    val x = if (upright) w / 2f else if (title) w * .735f - right else left + max(side * .54f, w * .295f)
    val y = if (upright) (if (title) h * .545f else h * .97f - side / 2 - 24 * dp) else h * .52f
    /** What the guests share. */
    val room = if (upright) RectF(0f, 58 * dp, w.toFloat(), y - side * .47f) else RectF(x + side * .5f, 0f, w - right, h.toFloat())

    /** The middle of guest [i] of [n], and how big it may be at most. */
    fun place(i: Int, n: Int, out: FloatArray) {
        val cx = room.centerX(); val cy = room.centerY(); val rw = room.width(); val rh = room.height()
        when {
            n == 1 -> { out[0] = cx + if (upright) 0f else rw * .02f; out[1] = cy + if (upright) 0f else rh * .04f; out[2] = min(rw * 1.15f, rh * .95f) }
            upright -> { out[0] = room.left + rw * (i + .5f) / n; out[1] = cy + if (n > 2 && i == 1) rh * .10f else 0f; out[2] = min(rw / n * 1.14f, rh * .95f) }
            n == 2 -> { out[0] = cx + rw * (if (i == 0) -.17f else .12f); out[1] = rh * (if (i == 0) .30f else .755f); out[2] = min(rw * .98f, rh * .53f) }
            else -> { out[0] = cx + rw * (if (i == 1) .23f else -.20f); out[1] = rh * (.19f + i * .315f); out[2] = min(rw * .62f, rh * .40f) }
        }
    }
}

/** An open mouth of one shape: lips, the dark inside and a tongue. Its middle is the middle of the hole. */
class MouthArt(shape: Shape, unit: Float, fur: Int) {
    private val pad = 34 * unit
    val x0 = (shape.left - shape.cx) * unit - pad; val y0 = (shape.top - shape.cy) * unit - pad
    val picture: Bitmap = Bitmap.createBitmap(ceil((shape.right - shape.left) * unit + 2 * pad).toInt(), ceil((shape.bottom - shape.top) * unit + 2 * pad).toInt(), Bitmap.Config.ARGB_8888)
    /** The hole as a line, from the picture's corner. */
    val path = Path().apply { for (i in 0 until shape.n) { val x = (shape.x[i] - shape.left) * unit + pad; val y = (shape.y[i] - shape.top) * unit + pad; if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }

    init {
        val c = Canvas(picture); val p = Paint(Paint.ANTI_ALIAS_FLAG); val w = picture.width.toFloat(); val h = picture.height.toFloat()
        p.strokeJoin = Paint.Join.ROUND; p.style = Paint.Style.STROKE
        p.color = 0x50200812; p.strokeWidth = 40 * unit; p.maskFilter = BlurMaskFilter(9 * unit, BlurMaskFilter.Blur.NORMAL); c.drawPath(path, p); p.maskFilter = null
        p.color = lift(fur, -.42f); p.strokeWidth = 34 * unit; c.drawPath(path, p)
        p.color = lift(fur, .05f); p.strokeWidth = 25 * unit; c.save(); c.translate(-1.5f * unit, -2.5f * unit); c.drawPath(path, p)
        p.color = lift(fur, .42f); p.strokeWidth = 6 * unit; c.translate(-4 * unit, -6 * unit); c.drawPath(path, p); c.restore()
        c.save(); c.clipPath(path); p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, h, 0xFF3A0E1E.toInt(), 0xFF7A2038.toInt(), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, h, p); p.shader = null
        p.color = 0xFFE8647C.toInt(); c.drawOval(w * .20f, h * .62f, w * .80f, h * 1.30f, p); p.color = 0xFFF58A9C.toInt(); c.drawOval(w * .28f, h * .68f, w * .66f, h * 1.10f, p); p.color = 0xFFD04C68.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = 5 * unit; c.drawLine(w / 2, h * .70f, w / 2, h, p)
        // The far side of the hole keeps the light out.
        p.color = 0xB0180510.toInt(); p.strokeWidth = 60 * unit; p.maskFilter = BlurMaskFilter(18 * unit, BlurMaskFilter.Blur.NORMAL); c.translate(-16 * unit, -26 * unit); c.drawPath(path, p); p.maskFilter = null; c.restore()
    }
}

/** One guest at its place: its body, and a mouth for each thing it wants. */
class GuestArt(assets: AssetManager, val species: Species, holes: List<Shape>, val x: Float, middle: Float, room: Float, layout: Layout, big: Boolean) {
    private val u = layout.unit
    private val wide = holes.maxOf { it.right - it.left } * u; private val high = holes.maxOf { it.bottom - it.top } * u
    val size = max(max(wide / .66f, high / .58f), min(room, layout.side * if (big) .78f else .50f)).coerceAtMost(room * 1.12f).toInt()
    /** All of it stays on the screen. */
    val y = middle.coerceIn(min(size * .49f, layout.h / 2f), max(layout.h - size * .49f, layout.h / 2f))
    val body = assets.picture("guest/${species.low()}").fit(size)
    val mouths = holes.map { MouthArt(it, u, species.fur) }
    /** From the guest's middle to the middle of a mouth, so that each mouth is centred as a whole. */
    val mouthX = FloatArray(holes.size) { val s = holes[it]; (s.cx - (s.left + s.right) / 2) * u }; val mouthY = FloatArray(holes.size) { val s = holes[it]; (s.cy - (s.top + s.bottom) / 2) * u + size * .07f }
    val eye = size * .098f
    /** Its thoughts stay below this. */
    val ceiling = (if (layout.upright) 54 else 6) * layout.dp
    /** Above the highest mouth, but on the head. */
    val eyeY = (size * .07f - high / 2 - eye * 1.05f).coerceIn(-size * .40f, -size * .20f)
    /** What comes after the first mouth, small, for the thought above its head. */
    val next = holes.map { s -> val k = size * .13f / max(s.right - s.left, s.bottom - s.top); val b = Bitmap.createBitmap(ceil((s.right - s.left) * k + 6).toInt(), ceil((s.bottom - s.top) * k + 6).toInt(), Bitmap.Config.ARGB_8888); val p = Path(); for (i in 0 until s.n) { val px = (s.x[i] - s.left) * k + 3; val py = (s.y[i] - s.top) * k + 3; if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.close(); Canvas(b).drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7A3A4A.toInt() }); b }
}

/** The table with everything on it that never moves. */
fun table(assets: AssetManager, world: World, l: Layout, guests: List<GuestArt>, plate: Boolean, dim: Boolean = false): Bitmap {
    val out = Bitmap.createBitmap(l.w, l.h, Bitmap.Config.ARGB_8888); val c = Canvas(out); val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG); val from = assets.picture("place/${world.low()}")
    val k = max(l.w / from.width.toFloat(), l.h / from.height.toFloat()); val sw = (l.w / k).toInt(); val sh = (l.h / k).toInt(); val sx = (from.width - sw) / 2; val sy = (from.height - sh) / 2
    c.drawBitmap(from, Rect(sx, sy, sx + sw, sy + sh), Rect(0, 0, l.w, l.h), p)
    val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66200C10 }
    val r = l.side * .54f
    if (plate || dim) { dark.maskFilter = BlurMaskFilter(l.side * .025f, BlurMaskFilter.Blur.NORMAL); c.drawCircle(l.x + l.side * .018f, l.y + l.side * .035f, r * .97f, dark) }
    if (plate) c.drawBitmap(assets.picture("part/plate"), null, RectF(l.x - r, l.y - r, l.x + r, l.y + r), p)
    for (g in guests) { dark.maskFilter = BlurMaskFilter(g.size * .05f, BlurMaskFilter.Blur.NORMAL); dark.color = 0x70200C10; c.drawOval(g.x - g.size * .39f, g.y - g.size * .28f, g.x + g.size * .45f, g.y + g.size * .49f, dark) }
    out.setHasAlpha(false); return out
}

/** The small things every scene uses. */
class Parts(assets: AssetManager, unit: Float, dp: Float, knife: Knife) {
    val knife = assets.picture("knife/${knife.low()}").fit((330 * unit).toInt())
    val pip = assets.picture("knife/${knife.low()}").let { b -> Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { setRotate(90f) }, true) }.fit((34 * dp).toInt())
    val eye = assets.picture("part/eye"); val heart = assets.picture("part/heart").fit((30 * dp).toInt()); val pebble = assets.picture("part/pebble").fit((74 * unit).toInt().coerceAtLeast(12))
}

/** Everything one cake needs, made for one size of screen. Takes a moment, so make it away from the main thread. */
class StageArt(assets: AssetManager, val layout: Layout, stage: Stage, world: World, number: Int, filling: Filling, knife: Knife) {
    val cake = CakeArt(assets.picture("cake/${stage.level.cake.file}"), filling)
    val filling = filling.layers.map { it or (0xFF shl 24) }.toIntArray()
    val parts = Parts(assets, layout.unit, layout.dp, knife)
    val guests = FloatArray(3).let { at -> stage.guests.mapIndexed { i, g -> layout.place(i, stage.guests.size, at); GuestArt(assets, Species.of(world, number, i), g.holes.map { it.shape }, at[0], at[1], at[2], layout, stage.level.big) } }
    val turns = stage.level.spin != 0f
    val back = table(assets, world, layout, guests, plate = !turns, dim = turns)
    val turntable = if (turns) assets.picture("part/turntable").fit((layout.side * 1.10f).toInt()) else null
    init { back.prepareToDraw(); cake.picture.prepareToDraw(); for (g in guests) g.body.prepareToDraw() }
}

/** A table full of the same thing. */
class HuntArt(assets: AssetManager, outlines: Outlines, val w: Int, val h: Int, val dp: Float, hunt: Hunt, filling: Filling, knife: Knife) {
    private val upright = h > w
    private val layout = Layout(w, h, dp, 0f, 0f, 0)
    val outline = outlines[hunt.level.cake]
    val cake = CakeArt(assets.picture("cake/${hunt.level.cake.file}"), filling)
    val filling = filling.layers.map { it or (0xFF shl 24) }.toIntArray()
    val back = table(assets, hunt.level.world, layout, emptyList(), plate = false)
    val parts = Parts(assets, layout.unit * .7f, dp, knife)
    /** How big things are in each round, how many go in a row, and one of them standing there. */
    val across = intArrayOf(if (upright) 1 else 3, if (upright) 2 else 3, if (upright) 2 else 4)
    private val things = intArrayOf(3, 6, 8)
    val down = IntArray(3) { (things[it] + across[it] - 1) / across[it] }
    val top = 78 * dp
    val size = FloatArray(3) { min(w * .94f / across[it], (h * .93f - top) / down[it]) }
    val thing: Bitmap; val pale: Bitmap; val at = FloatArray(2)
    init {
        val s = size.max().toInt(); val pad = HIGH * 1.4f
        fun standing(tint: Boolean): Bitmap { val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888); val k = s / (SIDE + pad); Slab(outline, cake).apply { pose(0f); draw(Canvas(b), (outline.cx + pad * .2f) * k, outline.cy * k, k) }; if (tint) Canvas(b).drawColor(0x46FFF3E6, android.graphics.PorterDuff.Mode.SRC_ATOP); return b }
        thing = standing(false); pale = standing(true)
    }
    fun place(round: Int, i: Int): FloatArray { val n = things[round]; val r = i / across[round]; val inRow = min(across[round], n - r * across[round]); at[0] = w / 2f + (i % across[round] - (inRow - 1) / 2f) * size[round]; at[1] = top + (h * .97f - top) / down[round] * (r + .5f); return at }
}

/** The first screen's show: cakes that are cut by themselves. */
class TitleArt(assets: AssetManager, val layout: Layout, world: World, val shows: List<Stage>, fillings: List<Filling>, knife: Knife) {
    val back = table(assets, world, layout, emptyList(), plate = true)
    val cakes = shows.mapIndexed { i, s -> CakeArt(assets.picture("cake/${s.level.cake.file}"), fillings[i]) }
    val crumbs = fillings.map { f -> f.layers.map { it or (0xFF shl 24) }.toIntArray() }
    val parts = Parts(assets, layout.unit, layout.dp, knife)
}

