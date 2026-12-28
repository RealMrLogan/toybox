package io.github.realmrlogan.sparklode

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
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
import io.github.realmrlogan.sparklode.play.Gem
import io.github.realmrlogan.sparklode.play.PRISM
import io.github.realmrlogan.sparklode.play.Place

object Palette {
    const val DARK = 0xFF140A22.toInt()
    const val TEXT = 0xFFFFF7E8.toInt()
    const val SOFT = 0xFFD9C8EE.toInt()
    const val GOLD = 0xFFFFC83A.toInt()
    const val ALARM = 0xFFFF5A5A.toInt()
    const val GOOD = 0xFF6BF0A0.toInt()
    const val STAR_OFF = 0x48FFFFFF
    /** Behind words over a picture. */
    const val PANEL = 0xC8160B28.toInt()
    const val PAGE = 0xFF1D1030.toInt()

    /** The light of each stone; white for everything else. Same colours as in tools/art/stones.py. */
    fun of(kind: Int) = if (kind in 0 until PRISM) LIGHTS[kind] else 0xFFFFFFFF.toInt()
    fun of(g: Gem) = LIGHTS[g.ordinal]
    private val LIGHTS = intArrayOf(0xFFFF3B55.toInt(), 0xFFFF8A1E.toInt(), 0xFFFFDC2E.toInt(), 0xFF35E878.toInt(), 0xFF3C94FF.toInt(), 0xFFB94DFF.toInt(), 0xFFE8F6FF.toInt())

    fun of(p: Place) = when (p) {
        Place.LANTERNS -> 0xFFFFA64D.toInt(); Place.BONES -> 0xFFFFC878.toInt(); Place.FROST -> 0xFFA8E8FF.toInt()
        Place.LODESTONE -> 0xFF5CF0E0.toInt(); Place.EMBERS -> 0xFFFF7A2E.toInt(); Place.HEART -> 0xFFE59BFF.toInt()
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
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/LilitaOne.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    MAP({ moveTo(3.5f, 6.5f); lineTo(9f, 4f); lineTo(15f, 6.5f); lineTo(20.5f, 4f); lineTo(20.5f, 17.5f); lineTo(15f, 20f); lineTo(9f, 17.5f); lineTo(3.5f, 20f); close(); moveTo(9f, 4f); lineTo(9f, 17.5f); moveTo(15f, 6.5f); lineTo(15f, 20f) }),
    TREASURE({ moveTo(4f, 11f); lineTo(20f, 11f); lineTo(20f, 19.5f); lineTo(4f, 19.5f); close(); moveTo(4f, 11f); cubicTo(4f, 3f, 20f, 3f, 20f, 11f); moveTo(12f, 10f); lineTo(12f, 14.5f) }),
    GEM({ moveTo(7f, 4.5f); lineTo(17f, 4.5f); lineTo(21f, 10f); lineTo(12f, 20.5f); lineTo(3f, 10f); close(); moveTo(3f, 10f); lineTo(21f, 10f); moveTo(8.5f, 10f); lineTo(12f, 20f); lineTo(15.5f, 10f); lineTo(12f, 5f); close() }),
    DEEP({ moveTo(12f, 3.5f); lineTo(12f, 14.5f); moveTo(6.5f, 10f); lineTo(12f, 15.5f); lineTo(17.5f, 10f); moveTo(4f, 20.5f); lineTo(20f, 20.5f) }),
    QUIET({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** A picture that Android never has to fade or tint. */
abstract class Plain : Drawable() {
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A slab cut like a stone: corners off, a flat face, and four facets round it that catch the light from the top left. */
class CutDrawable(private val colour: Int, private val rim: Float, private val pressed: Boolean = false, private val clear: Boolean = false) : Plain() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val facets = Array(8) { Path() }; private val face = Path(); private var shine: Shader? = null
    private val x = FloatArray(16); private val y = FloatArray(16)

    private fun corners(from: Int, l: Float, t: Float, r: Float, b: Float, cut: Float) {
        val xs = floatArrayOf(l + cut, r - cut, r, r, r - cut, l + cut, l, l); val ys = floatArrayOf(t, t, t + cut, b - cut, b, b, b - cut, t + cut)
        for (i in 0 until 8) { x[from + i] = xs[i]; y[from + i] = ys[i] }
    }

    override fun onBoundsChange(b: Rect) {
        val inset = if (pressed) minOf(b.width(), b.height()) * 0.045f else 0f; val e = minOf(rim, b.height() * 0.17f)
        val l = b.left + inset; val t = b.top + inset; val r = b.right - inset; val f = b.bottom - inset; val cut = minOf(rim * 2.2f, b.height() * 0.32f)
        corners(0, l, t, r, f, cut); corners(8, l + e, t + e, r - e, f - e, cut - e * 0.55f)
        for (i in 0 until 8) { val j = (i + 1) % 8; facets[i].run { rewind(); moveTo(x[i], y[i]); lineTo(x[j], y[j]); lineTo(x[8 + j], y[8 + j]); lineTo(x[8 + i], y[8 + i]); close() } }
        face.rewind(); face.moveTo(x[8], y[8]); for (i in 9 until 16) face.lineTo(x[i], y[i]); face.close()
        val a = if (clear) 120 else 255
        shine = LinearGradient(l, t, l + b.height() * 0.8f, f, intArrayOf(lift(colour, 0.30f).fade(a), lift(colour, 0.10f).fade(a), lift(colour, -0.12f).fade(a)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
    }

    override fun draw(c: Canvas) {
        p.shader = null
        for (i in 0 until 8) { p.color = lift(colour, SHADES[i]).fade(if (clear) 130 else 255); c.drawPath(facets[i], p) }
        p.shader = shine; c.drawPath(face, p)
    }
    private companion object { val SHADES = floatArrayOf(0.55f, 0.12f, -0.22f, -0.42f, -0.5f, -0.36f, 0.05f, 0.7f) } // top, top right, and so on round
}

/** Up to three stars in a row; [bits] says which are lit. */
class StarsDrawable(private val size: Int, private val gap: Int) : Plain() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { for (i in 0..2) { p.color = if (bits shr i and 1 == 1) Palette.GOLD else Palette.STAR_OFF; c.drawPath(starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.52f), p) } }
}

/** One gold star. */
class OneStar(private val size: Int) : Plain() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.GOLD }; private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) = c.drawPath(starPath(path, bounds.exactCenterX(), bounds.exactCenterY(), bounds.width() * 0.52f), p)
}

enum class ButtonStyle(val colour: Int, val clear: Boolean) { PRIMARY(0xFFF0962A.toInt(), false), SECONDARY(0xFF7A3FC0.toInt(), false), LOCKED(0xFF5A4A70.toInt(), true) }

fun cutBack(c: Context, colour: Int, clear: Boolean = false, rim: Int = 7): Drawable = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_pressed), CutDrawable(lift(colour, 0.12f), c.dp(rim).toFloat(), pressed = true, clear = clear))
    addState(intArrayOf(), CutDrawable(colour, c.dp(rim).toFloat(), clear = clear))
}

fun cutButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(22), 0)
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26, colour: Int = style.colour) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(Palette.TEXT, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(cutBack(context, colour, style.clear), Palette.TEXT, if (alone) null else drawn)
    setShadowLayer(5f, 0f, 3f, 0xA0200830.toInt())
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
}
