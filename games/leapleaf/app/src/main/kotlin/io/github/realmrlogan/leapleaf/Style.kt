package io.github.realmrlogan.leapleaf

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
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.leapleaf.play.Chapter
import kotlin.random.Random

object Palette {
    const val INK = 0xFF2A1B47.toInt()
    const val SOFT = 0xFF7A6A92.toInt()
    const val CREAM = 0xFFFFF8EA.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    /** The two sides of every page. Same colours as in tools/art/things.py. */
    const val DAY = 0xFFFF7A4D.toInt()
    const val NIGHT = 0xFF4A4FC4.toInt()
    const val GOLD = 0xFFFFB81F.toInt()
    const val STAR_OFF = 0x302A1B47
    const val GREY = 0xFFB9B0C4.toInt()

    fun of(c: Chapter) = when (c) {
        Chapter.MEADOW -> 0xFF5DAF57.toInt(); Chapter.SEA -> 0xFF2F9BB5.toInt(); Chapter.WOOD -> 0xFFC9713A.toInt()
        Chapter.TOWN -> 0xFFC4577F.toInt(); Chapter.PEAK -> 0xFF5B8FD0.toInt(); Chapter.CLOUDS -> 0xFF9A6AC8.toInt()
    }
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/LondrinaSolid.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    BOOK({ moveTo(12f, 6.5f); lineTo(4f, 4f); lineTo(4f, 17.5f); lineTo(12f, 20f); lineTo(20f, 17.5f); lineTo(20f, 4f); lineTo(12f, 6.5f); lineTo(12f, 20f) }),
    PAPERS({ moveTo(9f, 4f); lineTo(3.5f, 7.5f); lineTo(5.5f, 11.5f); lineTo(8f, 10.5f); lineTo(8f, 20f); lineTo(16f, 20f); lineTo(16f, 10.5f); lineTo(18.5f, 11.5f); lineTo(20.5f, 7.5f); lineTo(15f, 4f); cubicTo(14f, 7f, 10f, 7f, 9f, 4f); close() }),
    GANG({ addOval(3.5f, 14f, 9.5f, 20f, Path.Direction.CW); addOval(14.5f, 14f, 20.5f, 20f, Path.Direction.CW); moveTo(8.5f, 15f); lineTo(17f, 3.5f); moveTo(15.5f, 15f); lineTo(7f, 3.5f) }),
    ENDLESS({ moveTo(12f, 20.5f); lineTo(12f, 4f); moveTo(6f, 10f); lineTo(12f, 4f); lineTo(18f, 10f); moveTo(6f, 16f); lineTo(12f, 10f); lineTo(18f, 16f) }),
    TURN({ moveTo(4f, 9f); lineTo(18f, 9f); lineTo(13.5f, 4.5f); moveTo(20f, 15f); lineTo(6f, 15f); lineTo(10.5f, 19.5f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A piece of card snipped by hand: the cuts are a little off, there's a pale edge, and its shadow falls on what's under it. */
class CardDrawable(private val colour: Int, private val lift: Float, private val pressed: Boolean = false, private val seed: Int = 1) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()

    override fun onBoundsChange(b: Rect) {
        val r = Random(seed * 31 + b.width()); val w = b.width() - lift; val h = b.height() - lift * 1.6f; val k = minOf(h, w) * 0.13f; val off = minOf(lift * 0.7f, h * 0.05f)
        fun j() = r.nextFloat() * off
        path.rewind(); path.moveTo(k + j(), j()); path.lineTo(w * 0.52f, j()); path.lineTo(w - k, j()); path.lineTo(w - j(), k); path.lineTo(w - j(), h * 0.55f); path.lineTo(w - j(), h - k)
        path.lineTo(w - k, h - j()); path.lineTo(w * 0.44f, h - j()); path.lineTo(k, h - j()); path.lineTo(j(), h - k); path.lineTo(j(), h * 0.48f); path.lineTo(j(), k); path.close()
    }

    override fun draw(c: Canvas) {
        c.save(); c.translate(bounds.left + lift * 0.3f, bounds.top.toFloat())
        val down = if (pressed) lift * 0.8f else 0f
        p.color = 0x24180C30
        for (i in 1..3) { c.save(); c.translate(lift * 0.12f * i, maxOf(down, lift * 0.45f * i)); c.drawPath(path, p); c.restore() }
        c.translate(0f, down)
        p.color = lift(colour, -0.3f); c.save(); c.translate(0f, lift * 0.22f); c.drawPath(path, p); c.restore()
        p.color = lift(colour, 0.6f); c.save(); c.drawPath(path, p); c.translate(0f, lift * 0.14f); p.color = colour; c.clipPath(path); c.drawPath(path, p); c.restore()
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
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            val on = bits shr i and 1 == 1; val x = bounds.left + size / 2f + i * (size + gap); val y = bounds.top + size * 0.53f
            if (on) { p.color = 0x50180C30; c.drawPath(starPath(path, x, y + size * 0.06f, size * 0.52f), p) }
            p.color = if (on) Palette.GOLD else off; c.drawPath(starPath(path, x, y, size * 0.52f), p)
            if (on) { p.color = 0xFFFFE28A.toInt(); c.drawPath(starPath(path, x, y, size * 0.26f), p) }
        }
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** One gold star. */
class OneStar(private val size: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.GOLD }; private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) = c.drawPath(starPath(path, bounds.exactCenterX(), bounds.exactCenterY(), bounds.width() * 0.52f), p)
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(0xFFF2603A.toInt(), Palette.WHITE), SECONDARY(Palette.CREAM, Palette.INK), NIGHT(Palette.NIGHT, Palette.WHITE), LOCKED(0xFFD9CFDC.toInt(), Palette.SOFT) }

fun cardBack(c: Context, colour: Int, seed: Int = 1): Drawable = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_pressed), CardDrawable(lift(colour, 0.1f), c.dp(6).toFloat(), pressed = true, seed = seed))
    addState(intArrayOf(), CardDrawable(colour, c.dp(6).toFloat(), seed = seed))
}

fun paperButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(18), 0, c.dp(22), c.dp(6))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(cardBack(context, style.colour, text.length + (icon?.ordinal ?: 0)), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) android.graphics.drawable.InsetDrawable(drawn, 0, 0, context.dp(4), context.dp(8)) else null
    foregroundGravity = Gravity.CENTER
}
