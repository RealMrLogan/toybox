package io.github.realmrlogan.fizzwhisker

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
import android.widget.TextView
import io.github.realmrlogan.fizzwhisker.play.Jet
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import kotlin.math.min

/** The same inks as in tools/art/ink.py. */
object Palette {
    const val INK = 0xFF1B1430.toInt()
    const val SOFT = 0xFF6B6280.toInt()
    const val PAPER = 0xFFFFF6DF.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val RED = 0xFFEE3A35.toInt()
    const val YELLOW = 0xFFFFD02B.toInt()
    const val BLUE = 0xFF2D8CEB.toInt()
    const val TEAL = 0xFF19B7A6.toInt()
    const val PINK = 0xFFFF7FAE.toInt()
    const val ORANGE = 0xFFFF8A2A.toInt()
    const val PURPLE = 0xFF7A4BD0.toInt()
    const val GREEN = 0xFF5CBF3A.toInt()
    const val LOCKED = 0xFFD5CEDD.toInt()

    /** The wall of each place. */
    fun of(p: Place) = PLACES[p.ordinal]
    private val PLACES = intArrayOf(0xFF3C86A8.toInt(), 0xFFD08A56.toInt(), 0xFF8373BE.toInt(), 0xFF4E9A78.toInt(), 0xFF97528A.toInt(), 0xFF33407F.toInt())

    /** What comes out of each jet, and the colours that the rainbow goes through. */
    val DRINKS = intArrayOf(0xFFFFDDB0.toInt(), 0xFFFFA24A.toInt(), 0xFFB4EE6A.toInt(), 0xFFC08BFF.toInt(), 0xFFFF6E93.toInt(), 0xFF7FDCFF.toInt(), 0xFFFFA9DA.toInt(), 0xFFDDB391.toInt(), 0xFFE8F8FF.toInt(), 0xFF6C5F9A.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFE27A.toInt())
    val RAINBOW = intArrayOf(0xFFFF6A5E.toInt(), 0xFFFFB04A.toInt(), 0xFFFFE65A.toInt(), 0xFF8BE36A.toInt(), 0xFF6CC4FF.toInt(), 0xFFC38BFF.toInt())
    fun drink(j: Jet) = DRINKS[j.ordinal]
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}
fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    lateinit var text: Typeface private set
    fun load(assets: AssetManager) { if (!::text.isInitialized) { display = Typeface.createFromAsset(assets, "fonts/Bangers.ttf"); text = Typeface.createFromAsset(assets, "fonts/ComicNeue.ttf") } }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    TICK({ moveTo(4.5f, 12.5f); lineTo(10f, 18f); lineTo(19.5f, 6.5f) }),
    MASK({ moveTo(2.5f, 8f); cubicTo(7f, 6f, 10f, 7.5f, 12f, 8.5f); cubicTo(14f, 7.5f, 17f, 6f, 21.5f, 8f); cubicTo(21.5f, 14f, 18.5f, 17f, 15.5f, 16.5f); cubicTo(13.5f, 16f, 13f, 14.5f, 12f, 14.5f); cubicTo(11f, 14.5f, 10.5f, 16f, 8.5f, 16.5f); cubicTo(5.5f, 17f, 2.5f, 14f, 2.5f, 8f); close() }),
    BOTTLE({ moveTo(10f, 3f); lineTo(14f, 3f); lineTo(14f, 7f); cubicTo(14.5f, 10f, 17f, 10.5f, 17f, 13.5f); lineTo(17f, 21f); lineTo(7f, 21f); lineTo(7f, 13.5f); cubicTo(7f, 10.5f, 9.5f, 10f, 10f, 7f); close(); moveTo(7f, 15f); lineTo(17f, 15f) }),
    GADGET({ moveTo(13f, 2.5f); lineTo(5f, 13.5f); lineTo(11f, 13.5f); lineTo(10f, 21.5f); lineTo(19f, 9.5f); lineTo(12.5f, 9.5f); close() }),
    LIST({ moveTo(4f, 6f); lineTo(5.5f, 7.5f); lineTo(8f, 4.5f); moveTo(4f, 12.5f); lineTo(5.5f, 14f); lineTo(8f, 11f); moveTo(4f, 19f); lineTo(5.5f, 20.5f); lineTo(8f, 17.5f); moveTo(12f, 6f); lineTo(20f, 6f); moveTo(12f, 12.5f); lineTo(20f, 12.5f); moveTo(12f, 19f); lineTo(20f, 19f) }),
    DAY({ addRoundRect(3.5f, 5f, 20.5f, 20.5f, 2f, 2f, Path.Direction.CW); moveTo(3.5f, 10f); lineTo(20.5f, 10f); moveTo(8f, 2.8f); lineTo(8f, 6.5f); moveTo(16f, 2.8f); lineTo(16f, 6.5f); moveTo(8.5f, 15f); lineTo(11f, 17.5f); lineTo(15.5f, 13f) }),
    WHEEL({ addCircle(12f, 12f, 9f, Path.Direction.CW); addCircle(12f, 12f, 2.4f, Path.Direction.CW); moveTo(12f, 9.6f); lineTo(12f, 3f); moveTo(9.9f, 13.2f); lineTo(4.2f, 16.5f); moveTo(14.1f, 13.2f); lineTo(19.8f, 16.5f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A box with a thick ink line that throws a hard shadow, like a caption in a comic. Pressed, it drops onto its shadow. */
class PanelDrawable(private val colour: Int, private val drop: Float, private val pressed: Boolean = false, private val round: Float = 0.24f, private val line: Float = drop * 0.62f) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val at = RectF()
    override fun draw(c: Canvas) {
        val l = line / 2; val w = bounds.width() - drop - line; val h = bounds.height() - drop - line; val r = min(min(w, h) * round, drop * 5)
        val o = if (pressed) drop * 0.8f else 0f
        at.set(bounds.left + l + drop, bounds.top + l + drop, bounds.left + l + drop + w, bounds.top + l + drop + h); p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = line; p.color = Palette.INK; c.drawRoundRect(at, r, r, p)
        at.set(bounds.left + l + o, bounds.top + l + o, bounds.left + l + o + w, bounds.top + l + o + h); p.style = Paint.Style.FILL; p.color = colour; c.drawRoundRect(at, r, r, p)
        if (h > drop * 4) { p.color = lift(colour, 0.35f); val e = line * 1.3f; c.drawRoundRect(at.left + r * 0.7f + e, at.top + e, at.right - r * 0.7f - e, at.top + e + line * 0.9f, line, line, p) }
        p.style = Paint.Style.STROKE; p.color = Palette.INK; c.drawRoundRect(at, r, r, p)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class ButtonStyle(val colour: Int, val text: Int) { PRIMARY(Palette.RED, Palette.WHITE), SECONDARY(Palette.WHITE, Palette.INK), BUY(Palette.YELLOW, Palette.INK), LOCKED(Palette.LOCKED, Palette.SOFT) }

fun comicButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { setPadding(c.dp(18), 0, c.dp(23), c.dp(5)); minWidth = c.dp(54); letterSpacing = 0.04f; roomForSlant(); look(style, icon, if (textSp >= 22f) 32 else 26) }

/** Bangers leans over the edge of its box, where the last letter would be cut off. A shadow that can't be seen makes Android leave room. */
fun TextView.roomForSlant() { if (text.isNotEmpty()) setShadowLayer(context.dp(6).toFloat(), 0f, 0f, 0) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty(); val drop = context.dp(5).toFloat()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 3 else iconDp))
    dress(StateListDrawable().apply { addState(intArrayOf(android.R.attr.state_pressed), PanelDrawable(lift(style.colour, 0.15f), drop, pressed = true)); addState(intArrayOf(), PanelDrawable(style.colour, drop)) }, style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0, 0, context.dp(5), context.dp(5)) else null
    foregroundGravity = Gravity.CENTER
}
