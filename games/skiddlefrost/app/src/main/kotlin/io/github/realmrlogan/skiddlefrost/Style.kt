package io.github.realmrlogan.skiddlefrost

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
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
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.Place

object Palette {
    const val INK = 0xFF1C2A55.toInt()
    const val SOFT = 0xFF55659A.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val PALE = 0xFFEAF3FF.toInt()
    const val RED = 0xFFDB3350.toInt()
    const val GOLD = 0xFFFFC238.toInt()
    const val ZIP = 0xFFFF9A1F.toInt()
    const val BOUNCE = 0xFFFF5CA8.toInt()
    const val WARM = 0xFFFF8A3C.toInt()
    const val LOCKED = 0xFFC4CFE4.toInt()

    /** The window frame of each place. */
    fun frame(p: Place) = when (p) {
        Place.COTTAGE -> 0xFF9A5A34.toInt(); Place.TRAIN -> 0xFF8E2F45.toInt(); Place.GREENHOUSE -> 0xFF3E8A68.toInt()
        Place.LIGHTHOUSE -> 0xFF2F5C9C.toInt(); Place.CLOCK -> 0xFFB07A2C.toInt(); Place.DOME -> 0xFF5A469E.toInt()
    }
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Grandstander.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    STOP({ addRoundRect(6.5f, 6.5f, 17.5f, 17.5f, 1.5f, 1.5f, Path.Direction.CW) }),
    UNDO({ moveTo(8.5f, 4.5f); lineTo(4f, 9f); lineTo(8.5f, 13.5f); moveTo(4.5f, 9f); lineTo(14f, 9f); cubicTo(21.5f, 9f, 21.5f, 19f, 14f, 19f); lineTo(9f, 19f) }),
    WIPE({ moveTo(4f, 7f); lineTo(20f, 7f); moveTo(9f, 7f); lineTo(9.5f, 4f); lineTo(14.5f, 4f); lineTo(15f, 7f); moveTo(6f, 7f); lineTo(7.2f, 20f); lineTo(16.8f, 20f); lineTo(18f, 7f) }),
    RUB({ moveTo(13f, 4.5f); lineTo(20f, 11.5f); lineTo(12f, 19.5f); lineTo(8f, 19.5f); lineTo(4f, 15.5f); lineTo(4f, 13.5f); close(); moveTo(8.5f, 9f); lineTo(15.5f, 16f); moveTo(12f, 19.5f); lineTo(20.5f, 19.5f) }),
    HINT({ addArc(5.5f, 3f, 18.5f, 16f, 125f, 290f); moveTo(8.4f, 14.8f); lineTo(9.5f, 17.5f); lineTo(14.5f, 17.5f); lineTo(15.6f, 14.8f); moveTo(10f, 21f); lineTo(14f, 21f) }),
    WINDOWS({ addRoundRect(4f, 3.5f, 20f, 20.5f, 1.5f, 1.5f, Path.Direction.CW); moveTo(12f, 3.5f); lineTo(12f, 20.5f); moveTo(4f, 12f); lineTo(20f, 12f) }),
    PENCIL({ moveTo(4f, 20f); lineTo(5.5f, 14.5f); lineTo(16f, 4f); lineTo(20f, 8f); lineTo(9.5f, 18.5f); close(); moveTo(13.5f, 6.5f); lineTo(17.5f, 10.5f) }),
    HAT({ moveTo(5f, 15.5f); cubicTo(5f, 5f, 17f, 4f, 19f, 15.5f); moveTo(4f, 15.5f); lineTo(20f, 15.5f); lineTo(20f, 19.5f); lineTo(4f, 19.5f); close(); addOval(10.5f, 2.5f, 13.5f, 5.5f, Path.Direction.CW) }),
    DASH({ moveTo(3f, 17f); cubicTo(8f, 10f, 12f, 20f, 20.5f, 9f); moveTo(14.5f, 8.5f); lineTo(20.8f, 8.5f); lineTo(20.5f, 14.5f); moveTo(3.5f, 9f); lineTo(9f, 9f); moveTo(5.5f, 5f); lineTo(12f, 5f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** Anything that only has to draw. */
abstract class Plain : Drawable() {
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A plate of coloured glass: lit from above, with a bright edge, on a darker foot. */
class PlateDrawable(private val colour: Int, private val lip: Float, private val pressed: Boolean = false, private val round: Float = 0.34f, private val ring: Int = 0) : Plain() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF()
    private var shade: Shader? = null
    override fun onBoundsChange(b: android.graphics.Rect) { shade = LinearGradient(0f, b.top.toFloat(), 0f, b.bottom.toFloat(), lift(colour, 0.28f), lift(colour, -0.06f), Shader.TileMode.CLAMP) }
    override fun draw(c: Canvas) {
        val b = bounds; val k = minOf(b.width(), b.height()) * round; val down = if (pressed) lip * 0.8f else 0f
        r.set(b.left.toFloat(), b.top + lip, b.right.toFloat(), b.bottom.toFloat()); p.style = Paint.Style.FILL; p.color = if (ring != 0) lift(ring, -0.35f) else lift(colour, -0.48f); c.drawRoundRect(r, k, k, p)
        r.set(b.left.toFloat(), b.top + down, b.right.toFloat(), b.bottom - lip + down); p.color = if (ring != 0) ring else lift(colour, -0.34f); c.drawRoundRect(r, k, k, p)
        val e = lip * if (ring != 0) 0.95f else 0.5f; r.inset(e, e); p.shader = shade; c.drawRoundRect(r, k - e, k - e, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = lip * 0.34f; p.color = 0x9CFFFFFF.toInt(); r.inset(lip * 0.42f, lip * 0.42f); c.drawRoundRect(r, k - e - lip * 0.42f, k - e - lip * 0.42f, p)
    }
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = 0x33283A66) : Plain() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND; strokeWidth = size * 0.08f }; private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            val on = bits shr i and 1 == 1; starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.46f)
            p.style = Paint.Style.FILL; p.color = if (on) 0xFFFFCB3A.toInt() else off; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.STROKE; p.color = 0xFFB9641A.toInt(); c.drawPath(path, p) }
        }
    }
}

/** One gold star. */
class OneStar(private val size: Int) : Plain() {
    private val stars = StarsDrawable(size, 0).apply { bits = 1 }
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { c.save(); c.clipRect(bounds); stars.bounds = bounds; stars.draw(c); c.restore() }
}

/** A stroke of each kind of line, as it looks on the glass. */
class InkDrawable(private val ink: Ink, private val size: Int) : Plain() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val path = Path().apply { moveTo(3f, 9f); cubicTo(7f, 22f, 15f, 21f, 21f, 7f) }
    private val dots = floatArrayOf(4.4f, 12.4f, 7.4f, 16.6f, 12f, 18f, 16.6f, 15f, 19.6f, 10f)
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        c.save(); c.translate(bounds.left.toFloat(), bounds.top.toFloat()); c.scale(bounds.width() / 24f, bounds.width() / 24f)
        p.strokeWidth = 7.4f; p.color = Palette.WHITE; c.drawPath(path, p); p.strokeWidth = 5.6f; p.color = Palette.INK; c.drawPath(path, p)
        p.strokeWidth = 3.8f; p.color = when (ink) { Ink.ZIP -> Palette.ZIP; Ink.BOUNCE -> Palette.BOUNCE; else -> 0xFF3F86DA.toInt() }; c.drawPath(path, p)
        if (ink == Ink.ZIP) { p.color = 0xFFFFF0A8.toInt(); p.strokeWidth = 1.5f; for (i in 0..3) { val x = dots[i * 2 + 2]; val y = dots[i * 2 + 3]; c.drawLine(x - 1.3f, y + 0.4f, x + 0.6f, y - 0.4f, p) } }
        if (ink == Ink.BOUNCE) { p.strokeWidth = 5.6f; p.color = Palette.BOUNCE; c.drawPoints(dots, p); p.strokeWidth = 2f; p.color = 0xFFFFD9EC.toInt(); c.drawPoints(dots, p) }
        c.restore()
    }
}

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(Palette.RED, Palette.WHITE), SECONDARY(Palette.PALE, Palette.INK), LOCKED(Palette.LOCKED, Palette.SOFT) }

fun plateBack(c: Context, colour: Int, ring: Int = 0): Drawable {
    val lip = c.dp(5).toFloat()
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), PlateDrawable(lift(colour, 0.12f), lip, pressed = true, ring = ring))
        addState(intArrayOf(), PlateDrawable(colour, lip, ring = ring))
    }
}

fun plateButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(18), 0, c.dp(20), c.dp(6))
        minWidth = c.dp(48)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 2 else iconDp))
    dress(plateBack(context, style.colour), style.text, if (alone) null else drawn)
    if (alone && drawn != null) face(drawn)
}

/** A picture in the middle of the button's face. */
fun Button.face(d: Drawable) { foreground = InsetDrawable(d, 0, 0, 0, context.dp(5)); foregroundGravity = Gravity.CENTER }
/** For the tools: the one in use has a gold ring. */
fun Button.tool(d: Drawable, on: Boolean) { background = plateBack(context, if (on) 0xFFFFF3CF.toInt() else Palette.PALE, if (on) Palette.GOLD else 0); face(d); isSelected = on }
