package io.github.realmrlogan.parlantern

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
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
import io.github.realmrlogan.parlantern.play.Good
import io.github.realmrlogan.parlantern.play.Town

/** The inks of the posters. As in tools/art/goods.py. */
object Palette {
    const val INK = 0xFF1D2440.toInt()
    const val SOFT = 0xFF5B5F78.toInt()
    const val PAPER = 0xFFF7ECD2.toInt()
    const val SHEET = 0xFFEAD9B4.toInt()
    const val WHITE = 0xFFFFFAF0.toInt()
    const val RED = 0xFFC93A2A.toInt()
    const val GOLD = 0xFFF2B632.toInt()
    const val GREEN = 0xFF3F7D2C.toInt()
    const val TEAL = 0xFF1F746E.toInt()
    const val BLUE = 0xFF2A67A0.toInt()
    const val ORANGE = 0xFFEA7D2C.toInt()
    const val PINK = 0xFFEC8F8A.toInt()
    const val PLUM = 0xFF73437E.toInt()
    const val WOOD = 0xFF8A5231.toInt()
    const val GREY = 0xFFCDBF9F.toInt()

    fun of(t: Town) = when (t) { Town.ORCHARD -> GREEN; Town.BAKERS -> 0xFFB4552A.toInt(); Town.HARBOUR -> BLUE; Town.MENAGERIE -> RED; Town.MOUNTAIN -> 0xFF44619B.toInt(); Town.LANTERNS -> PLUM }
    /** The colours a customer can ask for. */
    fun paint(name: String) = when (name) { "red" -> 0xFFD8412F.toInt(); "green" -> 0xFF5C9A3C.toInt(); "yellow" -> GOLD; "blue" -> 0xFF2F76B8.toInt(); "black" -> 0xFF2A2C38.toInt(); "white" -> 0xFFF7F0DF.toInt(); else -> 0 }
    fun of(g: Good, paint: String?) = (if (paint == null) 0 else paint(paint)).let { if (it == 0) g.colour else it }
    val LIGHTS = intArrayOf(0xFFE0452F.toInt(), GOLD, 0xFF2B8A83.toInt(), ORANGE, 0xFFE87BA0.toInt(), 0xFF2F76B8.toInt(), 0xFF6BA83F.toInt())
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var text: Typeface private set
    lateinit var bold: Typeface private set
    fun load(assets: AssetManager) { if (!::bold.isInitialized) { text = Typeface.createFromAsset(assets, "fonts/Jost-600.ttf"); bold = Typeface.createFromAsset(assets, "fonts/Jost-800.ttf") } }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    OK({ moveTo(4.5f, 12.5f); lineTo(10f, 18f); lineTo(19.5f, 6.5f) }),
    /** A folded map. */
    TOWNS({ moveTo(3.5f, 6.5f); lineTo(9f, 4f); lineTo(15f, 6.5f); lineTo(20.5f, 4f); lineTo(20.5f, 17.5f); lineTo(15f, 20f); lineTo(9f, 17.5f); lineTo(3.5f, 20f); close(); moveTo(9f, 4f); lineTo(9f, 17.5f); moveTo(15f, 6.5f); lineTo(15f, 20f) }),
    /** A stall under its awning. */
    STALL({ moveTo(5f, 4f); lineTo(19f, 4f); lineTo(21f, 10f); lineTo(3f, 10f); close(); moveTo(5f, 10f); lineTo(5f, 20f); moveTo(19f, 10f); lineTo(19f, 20f); moveTo(5f, 15.5f); lineTo(19f, 15.5f) }),
    WORDS({ moveTo(12f, 6f); cubicTo(9.5f, 4f, 6f, 4f, 3.5f, 5f); lineTo(3.5f, 18.5f); cubicTo(6f, 17.5f, 9.5f, 17.5f, 12f, 19.5f); cubicTo(14.5f, 17.5f, 18f, 17.5f, 20.5f, 18.5f); lineTo(20.5f, 5f); cubicTo(18f, 4f, 14.5f, 4f, 12f, 6f); lineTo(12f, 19.5f) }),
    HEART({ moveTo(12f, 20f); cubicTo(2f, 13.5f, 2.5f, 5f, 7.5f, 5f); cubicTo(10f, 5f, 11.5f, 6.8f, 12f, 8f); cubicTo(12.5f, 6.8f, 14f, 5f, 16.5f, 5f); cubicTo(21.5f, 5f, 22f, 13.5f, 12f, 20f); close() }),
    WHO({ addOval(8f, 3.5f, 16f, 11.5f, Path.Direction.CW); moveTo(4f, 20.5f); cubicTo(4f, 12.5f, 20f, 12.5f, 20f, 20.5f); close() }),
    /** Two speech bubbles. */
    TALK({ moveTo(4f, 4f); lineTo(15f, 4f); lineTo(15f, 11.5f); lineTo(8.5f, 11.5f); lineTo(5.5f, 14.5f); lineTo(5.5f, 11.5f); lineTo(4f, 11.5f); close(); moveTo(18f, 9f); lineTo(20.5f, 9f); lineTo(20.5f, 17f); lineTo(19f, 17f); lineTo(19f, 20f); lineTo(16f, 17f); lineTo(10f, 17f); lineTo(10f, 14.8f) }),
    EAR({ moveTo(6.5f, 9.5f); cubicTo(6.5f, 1.5f, 18f, 1.5f, 18f, 9.5f); cubicTo(18f, 14f, 14.5f, 14f, 14f, 17f); cubicTo(13.5f, 21.5f, 8.5f, 21.5f, 8.5f, 17.5f); moveTo(9.8f, 9.5f); cubicTo(9.8f, 5.5f, 14.7f, 5.5f, 14.7f, 9.5f); cubicTo(14.7f, 11.5f, 12f, 11.5f, 11.8f, 14f) }),
    HINT({ addOval(3.5f, 3.5f, 15.5f, 15.5f, Path.Direction.CW); moveTo(14f, 14f); lineTo(20.5f, 20.5f) }),
    LEFT({ moveTo(18f, 20f); lineTo(18f, 9f); lineTo(5f, 9f); moveTo(10f, 4f); lineTo(5f, 9f); lineTo(10f, 14f) }),
    RIGHT({ moveTo(6f, 20f); lineTo(6f, 9f); lineTo(19f, 9f); moveTo(14f, 4f); lineTo(19f, 9f); lineTo(14f, 14f) }),
    AHEAD({ moveTo(12f, 20f); lineTo(12f, 4f); moveTo(6.5f, 9.5f); lineTo(12f, 4f); lineTo(17.5f, 9.5f) }),
    BRIDGE({ moveTo(2.5f, 17f); cubicTo(7f, 7f, 17f, 7f, 21.5f, 17f); moveTo(2.5f, 11f); cubicTo(8f, 3f, 16f, 3f, 21.5f, 11f); moveTo(2.5f, 11f); lineTo(2.5f, 17f); moveTo(21.5f, 11f); lineTo(21.5f, 17f); moveTo(12f, 5.2f); lineTo(12f, 9.5f) }),
    FOUNTAIN({ moveTo(4f, 15f); lineTo(20f, 15f); lineTo(17f, 20f); lineTo(7f, 20f); close(); moveTo(12f, 15f); lineTo(12f, 6f); moveTo(12f, 6f); cubicTo(9f, 2.5f, 6f, 5f, 6f, 10.5f); moveTo(12f, 6f); cubicTo(15f, 2.5f, 18f, 5f, 18f, 10.5f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 5.5f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18.5f, 12f, 12f); cubicTo(16f, 5.5f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18.5f, 12f, 12f) });

    fun drawable(colour: Int, size: Int, filled: Boolean = false) = IconDrawable(shape, colour, size, filled)
}

abstract class Drawn : Drawable() {
    protected val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A paper label: flat colour with a thin line inside its edge, like a printed ticket, on a flat shadow of [lip] px. */
class TicketDrawable(private val colour: Int, private val lip: Float, private val line: Int = 0, private val round: Float = 3f, private val pressed: Boolean = false, private val under: Int = lift(colour, -0.45f)) : Drawn() {
    private val r = RectF()
    override fun draw(c: Canvas) {
        val b = bounds; val k = lip * round; val down = if (pressed) lip * 0.75f else 0f
        p.style = Paint.Style.FILL; r.set(b.left.toFloat(), b.top + lip, b.right.toFloat(), b.bottom.toFloat()); p.color = under; c.drawRoundRect(r, k, k, p)
        r.set(b.left.toFloat(), b.top + down, b.right.toFloat(), b.bottom - lip + down); p.color = colour; c.drawRoundRect(r, k, k, p)
        if (line != 0) { val i = lip * 0.95f; r.inset(i, i); p.style = Paint.Style.STROKE; p.strokeWidth = lip * 0.36f; p.color = line; c.drawRoundRect(r, k - i * 0.6f, k - i * 0.6f, p) }
    }
}

/** Up to three stars in a row. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = 0x33000000) : Drawn() {
    var n = 0; set(v) { field = v; invalidateSelf() }
    var of = 3
    private val path = Path()
    init { p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = size * 0.1f }
    override fun getIntrinsicWidth() = size * of + gap * (of - 1)
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) = paint(c, bounds.left.toFloat(), bounds.top.toFloat())
    fun paint(c: Canvas, x: Float, y: Float) {
        for (i in 0 until of) {
            starPath(path, x + size / 2f + i * (size + gap), y + size * 0.53f, size * 0.44f)
            p.style = Paint.Style.FILL_AND_STROKE; p.color = if (i < n) 0xFF9A5A0C.toInt() else off; c.drawPath(path, p)
            if (i < n) { p.style = Paint.Style.FILL; p.color = 0xFFFFCB3D.toInt(); c.drawPath(path, p) }
        }
    }
}

/** A coin with a star cut into it. */
class CoinDrawable(private val size: Int) : Drawn() {
    private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) = coin(c, bounds.exactCenterX(), bounds.exactCenterY(), size * 0.46f, p, path)
}

fun coin(c: Canvas, x: Float, y: Float, r: Float, p: Paint, path: Path) {
    p.style = Paint.Style.FILL; p.color = 0xFF9A5A0C.toInt(); c.drawCircle(x, y + r * 0.12f, r, p)
    p.color = 0xFFFFCB3D.toInt(); c.drawCircle(x, y, r * 0.94f, p); p.color = 0xFFD9921C.toInt(); c.drawCircle(x, y, r * 0.74f, p)
    p.color = 0xFFFFE08A.toInt(); c.drawPath(starPath(path, x, y, r * 0.56f), p)
}

enum class ButtonStyle(val colour: Int, val text: Int, val line: Int) {
    PRIMARY(Palette.RED, Palette.WHITE, 0x99FFFAF0.toInt()), SECONDARY(Palette.PAPER, Palette.INK, 0x591D2440), CHOSEN(Palette.TEAL, Palette.WHITE, 0x99FFFAF0.toInt()), LOCKED(Palette.GREY, Palette.SOFT, 0x331D2440)
}

fun ticketBack(c: Context, colour: Int, line: Int): Drawable {
    val lip = c.dp(4).toFloat()
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), TicketDrawable(lift(colour, 0.12f), lip, line, pressed = true, under = lift(colour, -0.45f)))
        addState(intArrayOf(), TicketDrawable(colour, lip, line))
    }
}

fun ticketButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.bold, says, textSp, onClick).apply {
        setPadding(c.dp(16), 0, c.dp(18), c.dp(4)); minWidth = c.dp(54); includeFontPadding = false
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(ticketBack(context, style.colour, style.line), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0, 0, 0, context.dp(4)) else null
    foregroundGravity = Gravity.CENTER
}
