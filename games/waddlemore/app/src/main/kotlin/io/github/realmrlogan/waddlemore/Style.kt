package io.github.realmrlogan.waddlemore

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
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
import io.github.realmrlogan.waddlemore.play.Op
import io.github.realmrlogan.waddlemore.play.Place
import io.github.realmrlogan.waddlemore.play.Stage
import kotlin.math.min
import kotlin.random.Random

object Palette {
    const val INK = 0xFF3A2330.toInt()
    const val SOFT = 0xFF7D6470.toInt()
    const val CREAM = 0xFFFBF4E4.toInt()
    const val SHEET = 0xFFE9C48F.toInt()
    /** Behind the words over a road. */
    const val CARD = 0xFFF2D9AE.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val RED = 0xFFD63C2C.toInt()
    const val YELLOW = 0xFFFBC52D.toInt()
    const val GREEN = 0xFF3B8A3E.toInt()
    const val BLUE = 0xFF2673B3.toInt()
    const val PURPLE = 0xFF7D4FB5.toInt()
    const val ORANGE = 0xFFC9650F.toInt()
    const val GREY = 0xFFCFC3B8.toInt()

    fun of(p: Place) = when (p) {
        Place.POND -> GREEN; Place.TOWN -> 0xFFB0482C.toInt(); Place.QUAY -> 0xFF1F7E99.toInt()
        Place.FAIR -> 0xFFC2457A.toInt(); Place.FROST -> 0xFF4A6FA8.toInt(); Place.ROCKET -> 0xFF544C96.toInt()
    }
    fun of(o: Op) = when (o) { Op.PLUS -> GREEN; Op.MINUS -> RED; Op.TIMES -> PURPLE; Op.DIVIDE -> ORANGE }
    fun of(s: Stage) = when (s) { Stage.COUNT -> GREEN; Stage.ADD -> BLUE; Stage.TENS -> ORANGE; Stage.TIMES -> PURPLE; Stage.MASTER -> RED }
    /** The paint pots, for shavings and flags. */
    val POTS = intArrayOf(0xFFE0402F.toInt(), 0xFFF28A24.toInt(), YELLOW, 0xFF4FA64A.toInt(), 0xFF2F86C9.toInt(), 0xFF8A5CC0.toInt())
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/TitanOne.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    /** A road that winds to a flag. */
    ROADS({ moveTo(5f, 20.5f); cubicTo(16f, 19f, 3f, 12.5f, 13f, 11f); moveTo(16f, 12.5f); lineTo(16f, 3f); lineTo(21f, 5.5f); lineTo(16f, 8f) }),
    DUCK({ moveTo(3f, 12f); cubicTo(5f, 14f, 8f, 13f, 10f, 11f); cubicTo(8f, 6f, 11f, 3.5f, 14f, 3.5f); cubicTo(17f, 3.5f, 18.5f, 6f, 18f, 8f); lineTo(21.5f, 9f); lineTo(17f, 10.5f); cubicTo(20f, 15f, 17f, 20f, 11f, 20f); cubicTo(6f, 20f, 3.5f, 17f, 3f, 12f); close(); moveTo(14.5f, 7f); lineTo(14.5f, 7.2f) }),
    SUMS({ moveTo(7f, 3.5f); lineTo(7f, 10.5f); moveTo(3.5f, 7f); lineTo(10.5f, 7f); moveTo(14f, 7f); lineTo(20.5f, 7f); moveTo(4.5f, 14.5f); lineTo(9.5f, 19.5f); moveTo(9.5f, 14.5f); lineTo(4.5f, 19.5f); moveTo(14f, 17f); lineTo(20.5f, 17f); moveTo(17.2f, 13.6f); lineTo(17.2f, 13.8f); moveTo(17.2f, 20.2f); lineTo(17.2f, 20.4f) }),
    WHO({ addOval(8f, 3.5f, 16f, 11.5f, Path.Direction.CW); moveTo(4f, 20.5f); cubicTo(4f, 12.5f, 20f, 12.5f, 20f, 20.5f); close() }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 5.5f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18.5f, 12f, 12f); cubicTo(16f, 5.5f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18.5f, 12f, 12f) }),
    UP({ moveTo(12f, 20f); lineTo(12f, 4f); moveTo(5.5f, 10.5f); lineTo(12f, 4f); lineTo(18.5f, 10.5f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A painted board with rounded corners on a darker edge, and a little of its grain. */
class BoardDrawable(private val colour: Int, private val lip: Float, private val pressed: Boolean = false, private val round: Float = 0.34f) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private val shape = Path(); private val grain = Path(); private var k = 0f

    override fun onBoundsChange(b: Rect) {
        val w = b.width().toFloat(); val h = b.height() - lip; if (w <= 0 || h <= 0) return
        k = min(w, h) * round; r.set(0f, 0f, w, h); shape.rewind(); shape.addRoundRect(r, k, k, Path.Direction.CW); grain.rewind()
        val dice = Random(w.toInt() * 31 + h.toInt()); val lines = (h / (lip * 2.6f)).toInt().coerceIn(3, 60)
        for (i in 0 until lines) { val y = h * (i + dice.nextFloat()) / lines; val x = w * dice.nextFloat() * 0.8f - w * 0.1f; val l = w * (0.25f + dice.nextFloat() * 0.5f); grain.moveTo(x, y); grain.cubicTo(x + l * 0.3f, y + lip * 0.35f, x + l * 0.6f, y - lip * 0.35f, x + l, y) }
    }

    override fun draw(c: Canvas) {
        c.save(); c.translate(bounds.left.toFloat(), bounds.top + if (pressed) lip * 0.7f else 0f)
        p.style = Paint.Style.FILL; p.color = lift(colour, -0.36f); c.save(); c.translate(0f, if (pressed) lip * 0.3f else lip); c.drawPath(shape, p); c.restore()
        p.color = colour; c.drawPath(shape, p)
        c.save(); c.clipPath(shape); p.style = Paint.Style.STROKE; p.strokeWidth = lip * 0.22f; p.color = lift(colour, -0.3f).fade(38); c.drawPath(grain, p); p.color = lift(colour, 0.5f).fade(150); p.strokeWidth = lip * 0.7f; r.set(0f, 0f, bounds.width().toFloat(), bounds.height() + k); c.drawRoundRect(r, k, k, p); c.restore()
        c.restore()
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = 0x33000000) : Drawable() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND; strokeWidth = size * 0.09f }; private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            val on = bits shr i and 1 == 1; starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.44f)
            p.style = Paint.Style.FILL_AND_STROKE; p.color = if (on) 0xFFB36A10.toInt() else off; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.FILL; p.color = 0xFFFFD23F.toInt(); c.drawPath(path, p) }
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

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(Palette.RED, Palette.WHITE), SECONDARY(Palette.CREAM, Palette.INK), LOCKED(Palette.GREY, Palette.SOFT) }

fun boardBack(c: Context, colour: Int): Drawable {
    val lip = c.dp(5).toFloat()
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), BoardDrawable(lift(colour, 0.1f), lip, pressed = true))
        addState(intArrayOf(), BoardDrawable(colour, lip))
    }
}

fun boardButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(16), 0, c.dp(18), c.dp(5))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(boardBack(context, style.colour), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0, 0, 0, context.dp(5)) else null
    foregroundGravity = Gravity.CENTER
}
