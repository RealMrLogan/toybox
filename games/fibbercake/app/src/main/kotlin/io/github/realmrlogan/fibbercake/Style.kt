package io.github.realmrlogan.fibbercake

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.Button
import io.github.realmrlogan.fibbercake.play.World
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.starPath

object Palette {
    const val COCOA = 0xFF4B2A24.toInt()
    const val SOFT = 0xFF8A6256.toInt()
    const val CREAM = 0xFFFFF8EC.toInt()
    const val PAPER = 0xFFFFF1DE.toInt()
    const val PINK = 0xFFF2587F.toInt()
    const val MINT = 0xFF3FB59A.toInt()
    const val BISCUIT = 0xFFD99A55.toInt()
    const val GOLD = 0xFFFFC23A.toInt()
    const val STALE = 0xFFB9A69A.toInt()
    const val STAR_OFF = 0x404B2A24

    fun of(w: World) = when (w) {
        World.CAFE -> 0xFFEF6A8A.toInt(); World.TOYS -> 0xFF4A9FE0.toInt(); World.SHED -> 0xFF5DA648.toInt()
        World.BEACH -> 0xFF22A7B5.toInt(); World.ATTIC -> 0xFFC98232.toInt(); World.CAMP -> 0xFF5B5FC4.toInt()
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
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/CherryBombOne.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    /** A slice, seen from the side. */
    SLICE({ moveTo(3f, 10.5f); lineTo(16f, 4.5f); cubicTo(19f, 5.5f, 21f, 8f, 21f, 10.5f); close(); moveTo(3f, 10.5f); lineTo(3f, 19.5f); lineTo(21f, 19.5f); lineTo(21f, 10.5f); moveTo(3f, 15f); lineTo(21f, 15f) }),
    KNIFE({ moveTo(3.5f, 20.5f); lineTo(9f, 15f); moveTo(9f, 15f); lineTo(18f, 4f); cubicTo(21.5f, 6f, 20.5f, 11f, 12.5f, 18.5f); close() }),
    CANDLE({ addRoundRect(8.5f, 10f, 15.5f, 20.5f, 1.5f, 1.5f, Path.Direction.CW); moveTo(12f, 8.5f); cubicTo(8.5f, 6.5f, 11f, 4f, 12f, 2.5f); cubicTo(13f, 4f, 15.5f, 6.5f, 12f, 8.5f); close() }),
    BULB({ addArc(6f, 3f, 18f, 15f, 125f, 290f); lineTo(14.5f, 17f); lineTo(9.5f, 17f); lineTo(8.6f, 13.9f); moveTo(10f, 20.5f); lineTo(14f, 20.5f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** Something drawn by us, that never changes with alpha or tint. */
abstract class Painted : Drawable() {
    protected val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** An iced biscuit: a baked edge, icing with a piped line round it, and light on its top. Pressed, it sinks onto its lip. */
class BiscuitDrawable(private val colour: Int, private val round: Float, private val pressed: Boolean = false, private val lip: Float = 0f) : Painted() {
    private val box = RectF(); private var icing: Shader? = null; private var light: Shader? = null; private var edge = 0f
    override fun onBoundsChange(b: Rect) {
        box.set(b); if (pressed) box.top += lip else box.bottom -= lip
        edge = (minOf(box.width(), box.height()) * .055f).coerceIn(2f, round * .22f + 2f)
        icing = LinearGradient(0f, box.top, 0f, box.bottom, lift(colour, .16f), lift(colour, -.06f), Shader.TileMode.CLAMP)
        light = LinearGradient(0f, box.top, 0f, box.top + box.height() * .45f, 0x70FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP)
    }
    private fun ring(c: Canvas, by: Float, r: Float) = c.drawRoundRect(box.left + by, box.top + by, box.right - by, box.bottom - by, (r - by).coerceAtLeast(2f), (r - by).coerceAtLeast(2f), p)
    override fun draw(c: Canvas) {
        val r = minOf(round, box.height() / 2)
        p.style = Paint.Style.FILL; p.shader = null
        if (lip > 0) { val y = if (pressed) 0f else lip; p.color = 0xFF9A5F2C.toInt(); c.drawRoundRect(box.left, box.top + y, box.right, box.bottom + y, r, r, p) }
        p.color = 0xFFEDBB78.toInt(); ring(c, 0f, r)
        p.color = Palette.COCOA; p.shader = icing; ring(c, edge * 1.1f, r)
        p.shader = light; val e = edge * 2.6f; c.drawRoundRect(box.left + e, box.top + e * .8f, box.right - e, box.top + box.height() * .46f, (r - e).coerceAtLeast(2f), (r - e).coerceAtLeast(2f), p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = maxOf(1.5f, edge * .55f); p.color = Color.PIPED; ring(c, edge * 1.9f, r)
    }
    private object Color { const val PIPED = 0xB0FFFFFF.toInt() }
}

/** A menu card: cream paper in a pink scalloped edge. */
class MenuDrawable(private val round: Float) : Painted() {
    private val r = RectF()
    override fun draw(c: Canvas) {
        val u = round * .30f; r.set(bounds); r.inset(u * .55f, u * .55f); p.style = Paint.Style.FILL; p.color = Palette.PINK
        val across = maxOf(4, (r.width() / u / 1.5f).toInt()); val down = maxOf(4, (r.height() / u / 1.5f).toInt())
        for (i in 0..across) { val x = r.left + r.width() * i / across; c.drawCircle(x, r.top, u * .55f, p); c.drawCircle(x, r.bottom, u * .55f, p) }
        for (i in 0..down) { val y = r.top + r.height() * i / down; c.drawCircle(r.left, y, u * .55f, p); c.drawCircle(r.right, y, u * .55f, p) }
        c.drawRect(r, p); r.inset(u * .35f, u * .35f); p.color = Palette.PAPER; c.drawRoundRect(r, round * .4f, round * .4f, p)
        r.inset(u * .45f, u * .45f); p.style = Paint.Style.STROKE; p.strokeWidth = u * .12f; p.color = 0xFFF4B9A6.toInt(); c.drawRoundRect(r, round * .3f, round * .3f, p)
    }
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = Palette.STAR_OFF) : Painted() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * .53f, size * .47f); val on = bits shr i and 1 == 1
            p.strokeJoin = Paint.Join.ROUND; p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = size * .1f; p.color = if (on) 0xFFB9701C.toInt() else 0; if (on) c.drawPath(path, p)
            p.style = Paint.Style.FILL; p.color = if (on) Palette.GOLD else off; c.drawPath(path, p)
        }
    }
}

/** One gold star. */
class OneStar(private val size: Int) : Painted() {
    private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        starPath(path, bounds.exactCenterX(), bounds.exactCenterY() + bounds.height() * .03f, bounds.width() * .46f)
        p.strokeJoin = Paint.Join.ROUND; p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = size * .1f; p.color = 0xFFB9701C.toInt(); c.drawPath(path, p); p.style = Paint.Style.FILL; p.color = Palette.GOLD; c.drawPath(path, p)
    }
}

enum class ButtonStyle(val colour: Int, val ink: Int) { PRIMARY(Palette.PINK, Palette.CREAM), SECONDARY(Palette.CREAM, Palette.COCOA), LOCKED(Palette.STALE, Palette.CREAM) }

fun biscuit(c: Context, colour: Int, round: Int = 22): Drawable = StateListDrawable().apply {
    val lip = c.dp(5).toFloat()
    addState(intArrayOf(android.R.attr.state_pressed), BiscuitDrawable(lift(colour, .1f), c.dp(round).toFloat(), pressed = true, lip = lip))
    addState(intArrayOf(), BiscuitDrawable(colour, c.dp(round).toFloat(), lip = lip))
}

fun biscuitButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(22), c.dp(6))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.ink, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(biscuit(context, style.colour), style.ink, if (alone) null else drawn)
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
}
