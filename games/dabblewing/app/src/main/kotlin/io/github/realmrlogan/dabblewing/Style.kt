package io.github.realmrlogan.dabblewing

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.Button
import io.github.realmrlogan.dabblewing.play.Place
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.starPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object Palette {
    const val INK = 0xFF2B2740.toInt()
    const val SOFT = 0xFF6C6A86.toInt()
    const val PAPER = 0xFFFDFAF1.toInt()
    const val SHEET = 0xFFF1EADB.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val RED = 0xFFD94A2B.toInt()
    const val GOLD = 0xFFF2AE2B.toInt()
    const val BLUE = 0xFF2F79B0.toInt()
    const val RAIN = 0xFF5C6286.toInt()
    const val STAR_OFF = 0x2E2B2740

    fun of(p: Place) = when (p) {
        Place.POPPIES -> 0xFF568A3A.toInt(); Place.LAKES -> 0xFF26857D.toInt(); Place.WOOD -> 0xFFB3622B.toInt()
        Place.MILLS -> 0xFF8C62A8.toInt(); Place.SNOW -> 0xFF4C7CB0.toInt(); Place.CANYON -> 0xFFB5402F.toInt()
    }
    /** The paints in the box, in the order of the rainbow. */
    val BOX = intArrayOf(0xFFE4572E.toInt(), 0xFFF08A2E.toInt(), 0xFFF2B632.toInt(), 0xFF5FA85A.toInt(), 0xFF3E8FC4.toInt(), 0xFFA05FB8.toInt())
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/ChelseaMarket.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    HILLS({ moveTo(2.5f, 18.5f); cubicTo(5f, 9f, 9f, 9f, 11.5f, 14.5f); cubicTo(14f, 5f, 19f, 5f, 21.5f, 18.5f); close() }),
    BRUSH({ moveTo(20f, 4f); lineTo(11f, 13f); moveTo(11.5f, 12.5f); cubicTo(8f, 11f, 5.5f, 13.5f, 6f, 16.5f); cubicTo(6f, 18.5f, 4.5f, 19.5f, 3.5f, 19.5f); cubicTo(7f, 21.5f, 13f, 20f, 12.5f, 14.5f) }),
    SMUDGE({ moveTo(4f, 19f); cubicTo(5.5f, 15f, 4f, 5f, 12f, 4.5f); cubicTo(20f, 5f, 18.5f, 15f, 20f, 19f); lineTo(16f, 17.8f); lineTo(12f, 19.5f); lineTo(8f, 17.8f); close(); moveTo(9.5f, 10f); lineTo(9.5f, 11.5f); moveTo(14.5f, 10f); lineTo(14.5f, 11.5f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 5.5f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18.5f, 12f, 12f); cubicTo(16f, 5.5f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18.5f, 12f, 12f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A dab of paint with a wavering edge that has dried darker than its middle. */
class DabDrawable(private val colour: Int, private val lip: Float, private val pressed: Boolean = false, private val seed: Int = 1, private val round: Float = 0.42f, private val line: Int = 0) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path(); private val glaze = Path()

    override fun onBoundsChange(b: Rect) {
        val w = b.width() - lip; val h = b.height() - lip * 1.5f; if (w <= 0 || h <= 0) return
        trace(path, w, h, 0f, lip * 0.42f, seed); trace(glaze, w, h, lip * 0.9f, lip * 0.5f, seed + 9)
    }

    /** Round corners, and points that stray by up to [off]. */
    private fun trace(out: Path, w: Float, h: Float, inset: Float, off: Float, seed: Int) {
        val r = Random(seed * 31 + w.toInt()); val k = min(w, h) * round; val n = 5; out.rewind()
        fun j() = (r.nextFloat() - 0.5f) * 2 * off
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        fun corner(cx: Float, cy: Float, from: Double) { for (i in 0 until n) { val a = from + PI / 2 * i / (n - 1); xs += cx + (k - inset) * cos(a).toFloat() + j() * 0.6f; ys += cy + (k - inset) * sin(a).toFloat() + j() * 0.6f } }
        fun side(x0: Float, y0: Float, x1: Float, y1: Float) { val m = (maxOf(kotlin.math.abs(x1 - x0), kotlin.math.abs(y1 - y0)) / (min(w, h) * 0.7f)).toInt(); for (i in 1..m) { val t = i / (m + 1f); xs += x0 + (x1 - x0) * t + if (x0 == x1) j() else 0f; ys += y0 + (y1 - y0) * t + if (y0 == y1) j() else 0f } }
        corner(w - k, k, -PI / 2); side(w - inset, k, w - inset, h - k); corner(w - k, h - k, 0.0); side(w - k, h - inset, k, h - inset); corner(k, h - k, PI / 2); side(inset, h - k, inset, k); corner(k, k, PI); side(k, inset, w - k, inset)
        out.moveTo((xs.last() + xs[0]) / 2, (ys.last() + ys[0]) / 2)
        for (i in xs.indices) { val q = (i + 1) % xs.size; out.quadTo(xs[i], ys[i], (xs[i] + xs[q]) / 2, (ys[i] + ys[q]) / 2) }
        out.close()
    }

    override fun draw(c: Canvas) {
        c.save(); c.translate(bounds.left + lip * 0.5f, bounds.top + if (pressed) lip * 0.9f else 0f)
        if (!pressed) { p.style = Paint.Style.FILL; p.color = 0x2A2B2740; c.save(); c.translate(0f, lip * 0.9f); c.drawPath(path, p); c.restore() }
        p.style = Paint.Style.FILL; p.color = colour; c.drawPath(path, p)
        p.color = lift(colour, 0.22f).fade(90); c.drawPath(glaze, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = lip * 0.5f; p.color = if (line != 0) line else lift(colour, -0.28f); c.drawPath(path, p)
        c.restore()
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = Palette.STAR_OFF) : Drawable() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND; strokeWidth = size * 0.07f }; private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            val on = bits shr i and 1 == 1; starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.48f)
            p.style = Paint.Style.FILL; p.color = if (on) 0xFFFAC934.toInt() else off; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.STROKE; p.color = 0xFFC9781C.toInt(); c.drawPath(path, p) }
        }
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** One gold star. */
class OneStar(private val size: Int) : Drawable() {
    private val stars = StarsDrawable(size, 0).apply { bits = 1 }
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { c.save(); c.clipRect(bounds); stars.bounds = bounds; stars.draw(c); c.restore() }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(Palette.RED, Palette.WHITE), SECONDARY(Palette.PAPER, Palette.INK), LOCKED(0xFFD9D6DE.toInt(), Palette.SOFT) }

fun dabBack(c: Context, colour: Int, seed: Int = 1): Drawable {
    val lip = c.dp(5).toFloat(); val line = if (colour == Palette.PAPER) 0xFF9A98A8.toInt() else 0
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), DabDrawable(lift(colour, 0.12f), lip, pressed = true, seed = seed, line = line))
        addState(intArrayOf(), DabDrawable(colour, lip, seed = seed, line = line))
    }
}

fun dabButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(18), 0, c.dp(20), c.dp(6))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(dabBack(context, style.colour, text.length + (icon?.ordinal ?: 0)), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0, 0, context.dp(3), context.dp(7)) else null
    foregroundGravity = Gravity.CENTER
}
