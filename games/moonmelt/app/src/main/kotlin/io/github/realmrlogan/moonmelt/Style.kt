package io.github.realmrlogan.moonmelt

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
import io.github.realmrlogan.moonmelt.play.Glim
import io.github.realmrlogan.moonmelt.play.Place
import io.github.realmrlogan.moonmelt.play.Tint

object Palette {
    const val NIGHT = 0xFF140F33.toInt()
    const val TEXT = 0xFFFFF6E3.toInt()
    const val SOFT = 0xFFC9BEEA.toInt()
    const val GOLD = 0xFFFFD25A.toInt()
    const val PINK = 0xFFFF6FA8.toInt()
    const val ALARM = 0xFFFF5470.toInt()
    const val STAR_OFF = 0x40FFFFFF
    /** Behind text over a picture. */
    const val PANEL = 0xB01A1244.toInt()

    /** The light each animal gives. Same colours as in tools/make_art.py. */
    fun of(g: Glim) = GLOWS[g.ordinal]
    private val GLOWS = intArrayOf(
        0xFFFFB81F.toInt(), 0xFFA6F04A.toInt(), 0xFFFF3B4A.toInt(), 0xFF2FE0D0.toInt(), 0xFF8B4DFF.toInt(), 0xFF2FD878.toInt(),
        0xFFFF7A1F.toInt(), 0xFFFF6FB5.toInt(), 0xFF3F86FF.toInt(), 0xFFB84DFF.toInt(), 0xFFFFE9A8.toInt(),
    )

    fun of(p: Place) = when (p) {
        Place.ROOFTOPS -> 0xFF6A3FB0.toInt(); Place.POND -> 0xFF2A83B0.toInt(); Place.TOWER -> 0xFFB0563F.toInt()
        Place.LAGOON -> 0xFF14808F.toInt(); Place.HARBOUR -> 0xFFB45FA8.toInt()
    }

    /** A jar's glass, from its rim to its foot. */
    fun of(t: Tint): IntArray = when (t) {
        Tint.CLEAR -> intArrayOf(0xFFDDF2FF.toInt(), 0xFFA9C8FF.toInt()); Tint.ROSE -> intArrayOf(0xFFFFD0E0.toInt(), 0xFFFF6FA8.toInt())
        Tint.AMBER -> intArrayOf(0xFFFFE9B0.toInt(), 0xFFFF9A2E.toInt()); Tint.MINT -> intArrayOf(0xFFD8FFE9.toInt(), 0xFF3FDFA0.toInt())
        Tint.COBALT -> intArrayOf(0xFFB8D4FF.toInt(), 0xFF2F62FF.toInt()); Tint.VIOLET -> intArrayOf(0xFFE6CCFF.toInt(), 0xFF9A4DFF.toInt())
        Tint.SUNSET -> intArrayOf(0xFFFFD36A.toInt(), 0xFFFF6F61.toInt(), 0xFFB84DBE.toInt()); Tint.AURORA -> intArrayOf(0xFF7CFFCB.toInt(), 0xFF4DB8FF.toInt(), 0xFFB06CFF.toInt())
        Tint.GOLD -> intArrayOf(0xFFFFF3B8.toInt(), 0xFFFFC21F.toInt(), 0xFFE0861A.toInt())
        Tint.RAINBOW -> intArrayOf(0xFFFF6B7A.toInt(), 0xFFFFC24A.toInt(), 0xFF7CF07A.toInt(), 0xFF4DC3FF.toInt(), 0xFFB56CFF.toInt())
    }
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Comfortaa.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    NIGHTS({ moveTo(14.5f, 3.8f); cubicTo(8f, 3.2f, 3.8f, 7.5f, 3.8f, 12.5f); cubicTo(3.8f, 18f, 9f, 21f, 13.5f, 20.2f); cubicTo(17f, 19.6f, 19.5f, 17.3f, 20.4f, 14.4f); cubicTo(13.5f, 16.5f, 9.2f, 9.5f, 14.5f, 3.8f); close() }),
    ANIMALS({ addOval(8f, 11.5f, 16f, 19.5f, Path.Direction.CW); addOval(3f, 8.5f, 6.4f, 12.5f, Path.Direction.CW); addOval(7.6f, 3.8f, 11f, 8f, Path.Direction.CW); addOval(13f, 3.8f, 16.4f, 8f, Path.Direction.CW); addOval(17.6f, 8.5f, 21f, 12.5f, Path.Direction.CW) }),
    JARS({ moveTo(6f, 4f); lineTo(18f, 4f); moveTo(7.5f, 4f); lineTo(7.5f, 7f); cubicTo(3f, 11f, 4f, 20f, 8f, 20f); lineTo(16f, 20f); cubicTo(20f, 20f, 21f, 11f, 16.5f, 7f); lineTo(16.5f, 4f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) }),
    BREATH({ moveTo(3f, 9f); lineTo(13f, 9f); cubicTo(17f, 9f, 17f, 3.5f, 13.5f, 3.8f); moveTo(3f, 13f); lineTo(18f, 13f); cubicTo(22.5f, 13f, 22f, 19f, 18f, 18.6f); moveTo(5f, 17f); lineTo(11f, 17f); cubicTo(14f, 17f, 14f, 21f, 11.2f, 20.8f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A slab of coloured glass with rounded ends: light at the top, a bright rim, a gleam along the foot. */
class GlassDrawable(private val colour: Int, private val round: Float, private val pressed: Boolean = false, private val clear: Boolean = false) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var body: Shader? = null; private var gleam: Shader? = null

    override fun onBoundsChange(b: android.graphics.Rect) {
        val inset = if (pressed) b.height() * 0.045f else 0f
        box.set(b.left + inset + 1, b.top + inset + 1, b.right - inset - 1, b.bottom - inset - 1)
        val a = if (clear) 105 else 235
        body = LinearGradient(0f, box.top, 0f, box.bottom, intArrayOf(lift(colour, 0.22f).fade(a), colour.fade(a), lift(colour, -0.28f).fade(a)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        gleam = LinearGradient(0f, box.top, 0f, box.top + box.height() * 0.5f, 0xA0FFFFFF.toInt(), 0x10FFFFFF, Shader.TileMode.CLAMP)
    }

    override fun draw(c: Canvas) {
        val r = minOf(round, box.height() / 2)
        p.style = Paint.Style.FILL; p.shader = body; c.drawRoundRect(box, r, r, p)
        val e = box.height() * 0.07f
        p.shader = gleam; c.drawRoundRect(box.left + e, box.top + e, box.right - e, box.top + box.height() * 0.46f, r * 0.8f, r * 0.8f, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = maxOf(2f, box.height() * 0.028f); p.color = lift(colour, 0.6f).fade(if (clear) 120 else 200)
        val w = p.strokeWidth / 2; c.drawRoundRect(box.left + w, box.top + w, box.right - w, box.bottom - w, r, r, p)
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A big pane for words and buttons to lie on: dark glass with a lit edge. */
class PaneDrawable(private val colour: Int, private val round: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val box = RectF(); private var body: Shader? = null; private var edge: Shader? = null
    override fun onBoundsChange(b: android.graphics.Rect) {
        box.set(b); box.inset(round * 0.06f, round * 0.06f)
        body = LinearGradient(0f, box.top, 0f, box.bottom, lift(colour, 0.12f).fade(244), lift(colour, -0.35f).fade(244), Shader.TileMode.CLAMP)
        edge = LinearGradient(box.left, box.top, box.right, box.bottom, intArrayOf(0xF0FFFFFF.toInt(), lift(colour, 0.35f), lift(colour, 0.25f), 0xC0FFFFFF.toInt()), floatArrayOf(0f, 0.3f, 0.75f, 1f), Shader.TileMode.CLAMP)
    }
    override fun draw(c: Canvas) {
        p.style = Paint.Style.FILL; p.shader = body; c.drawRoundRect(box, round, round, p)
        p.style = Paint.Style.STROKE; p.shader = edge; p.strokeWidth = round * 0.09f; c.drawRoundRect(box, round, round, p)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}

/** Up to three stars in a row; [bits] says which are lit. */
class StarsDrawable(private val size: Int, private val gap: Int) : Drawable() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { for (i in 0..2) { p.color = if (bits shr i and 1 == 1) Palette.GOLD else Palette.STAR_OFF; c.drawPath(starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.52f), p) } }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

enum class ButtonStyle(val colour: Int, val clear: Boolean) { PRIMARY(0xFFFF6FA0.toInt(), false), SECONDARY(0xFF6A5AD0.toInt(), false), LOCKED(0xFF56507A.toInt(), true) }

fun glassBack(c: Context, colour: Int, clear: Boolean = false, round: Int = 40): Drawable = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_pressed), GlassDrawable(lift(colour, 0.15f), c.dp(round).toFloat(), pressed = true, clear = clear))
    addState(intArrayOf(), GlassDrawable(colour, c.dp(round).toFloat(), clear = clear))
}

fun glassButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(22), 0)
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26, colour: Int = style.colour) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(Palette.TEXT, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(glassBack(context, colour, style.clear), Palette.TEXT, if (alone) null else drawn)
    setShadowLayer(6f, 0f, 2f, 0x90201040.toInt())
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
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
