package io.github.realmrlogan.dangledusk

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RadialGradient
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
import io.github.realmrlogan.dangledusk.play.Act
import kotlin.math.min

object Palette {
    const val INK = 0xFF2A1218.toInt()
    const val SOFT = 0xFF7A5148.toInt()
    const val CREAM = 0xFFFFE9BE.toInt()
    /** Behind the lists. */
    const val SHEET = 0xFF4A1C22.toInt()
    /** Behind the words over a scene. */
    const val CARD = 0xFFFFD893.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val RED = 0xFFC93A22.toInt()
    const val AMBER = 0xFFFFB52E.toInt()
    const val GREY = 0xFFA98B7C.toInt()

    /** Dark enough for cream words. */
    fun of(a: Act) = when (a) {
        Act.LANTERNS -> 0xFFAA4A16.toInt(); Act.BAMBOO -> 0xFF37733F.toInt(); Act.SEA -> 0xFF176C8A.toInt()
        Act.DUNES -> 0xFFA83C4E.toInt(); Act.CLOCK -> 0xFF8A3E80.toInt(); Act.STORM -> 0xFF44429A.toInt()
    }
    /** The dyes, for scraps that fly about. */
    val DYES = intArrayOf(0xFFEE4A2C.toInt(), 0xFFFF8A2B.toInt(), 0xFFFFC23A.toInt(), 0xFF35B588.toInt(), 0xFF25A5BD.toInt(), 0xFF8F5FD0.toInt(), 0xFFEA5A92.toInt())
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Aladin.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    /** A little theatre with its curtains open. */
    SCENES({ moveTo(3f, 4f); lineTo(21f, 4f); lineTo(21f, 20f); lineTo(3f, 20f); close(); moveTo(3f, 8f); lineTo(21f, 8f); moveTo(7.5f, 8f); cubicTo(7.5f, 12f, 6f, 13f, 3f, 14f); moveTo(16.5f, 8f); cubicTo(16.5f, 12f, 18f, 13f, 21f, 14f) }),
    /** A mask on a stick. */
    FRIENDS({ moveTo(5f, 4f); cubicTo(9f, 6f, 15f, 6f, 19f, 4f); cubicTo(20.5f, 12f, 16f, 16.5f, 12f, 16.5f); cubicTo(8f, 16.5f, 3.5f, 12f, 5f, 4f); close(); moveTo(12f, 16.5f); lineTo(12f, 21.5f); moveTo(9f, 9f); lineTo(9.4f, 9.2f); moveTo(15f, 9f); lineTo(14.6f, 9.2f) }),
    SCISSORS({ addOval(3f, 14.5f, 9f, 20.5f, Path.Direction.CW); addOval(15f, 14.5f, 21f, 20.5f, Path.Direction.CW); moveTo(7.6f, 15f); lineTo(16.5f, 3.5f); moveTo(16.4f, 15f); lineTo(7.5f, 3.5f) }),
    HINT({ addArc(5.5f, 2.5f, 18.5f, 15.5f, 125f, 290f); moveTo(8.3f, 14.4f); lineTo(9f, 17.5f); lineTo(15f, 17.5f); lineTo(15.7f, 14.4f); moveTo(10f, 21f); lineTo(14f, 21f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 5.5f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18.5f, 12f, 12f); cubicTo(16f, 5.5f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18.5f, 12f, 12f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A lit pane in a dark frame of hide, with a hole punched near each corner. It drops a little when it's pressed. */
class PaneDrawable(private val colour: Int, private val lip: Float, private val pressed: Boolean = false, private val round: Float = 0.3f) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(); private var k = 0f; private var rim = 0f
    private val light = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onBoundsChange(b: Rect) {
        val w = b.width().toFloat(); val h = b.height() - lip; if (w <= 0 || h <= 0) return
        k = min(w, h) * round; rim = lip * 0.8f
        light.shader = RadialGradient(w / 2, h * 0.42f, maxOf(w, h) * 0.62f, intArrayOf(lift(colour, 0.22f), colour, lift(colour, -0.13f)), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
    }

    override fun draw(c: Canvas) {
        val w = bounds.width().toFloat(); val h = bounds.height() - lip
        c.save(); c.translate(bounds.left.toFloat(), bounds.top + if (pressed) lip * 0.7f else 0f)
        p.color = 0x55200A10; r.set(0f, lip * 0.5f, w, h + if (pressed) lip * 0.3f else lip); c.drawRoundRect(r, k, k, p)
        p.color = Palette.INK; r.set(0f, 0f, w, h); c.drawRoundRect(r, k, k, p)
        r.inset(rim, rim); c.drawRoundRect(r, k - rim * 0.6f, k - rim * 0.6f, light)
        p.color = Palette.AMBER; val d = rim * 0.24f; val q = rim * 0.5f + k * 0.16f
        c.drawCircle(q, q, d, p); c.drawCircle(w - q, q, d, p); c.drawCircle(q, h - q, d, p); c.drawCircle(w - q, h - q, d, p)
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

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(Palette.RED, Palette.CREAM), SECONDARY(Palette.CREAM, Palette.INK), LOCKED(Palette.GREY, Palette.SOFT) }

fun paneBack(c: Context, colour: Int): Drawable {
    val lip = c.dp(5).toFloat()
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), PaneDrawable(lift(colour, 0.1f), lip, pressed = true))
        addState(intArrayOf(), PaneDrawable(colour, lip))
    }
}

fun paneButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(16), 0, c.dp(18), c.dp(5))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(paneBack(context, style.colour), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0, 0, 0, context.dp(5)) else null
    foregroundGravity = Gravity.CENTER
}
