package io.github.realmrlogan.warblewall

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
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.starPath
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.Hall

object Palette {
    const val INK = 0xFF1B2550.toInt()
    const val CREAM = 0xFFFFF6E2.toInt()
    const val PAPER = 0xFFFBF1DA.toInt()
    const val SOFT = 0xFF5A5676.toInt()
    const val GOLD = 0xFFF2B52E.toInt()
    const val CLAY = 0xFFB87A55.toInt()
    const val COBALT = 0xFF1D3F9E.toInt()
    const val POPPY = 0xFFD2432F.toInt()
    const val STAR_OFF = 0x331B2550

    fun of(h: Hall) = when (h) {
        Hall.FOUNTAIN -> 0xFF1F7FB8.toInt(); Hall.MARKET -> 0xFFC8562A.toInt(); Hall.HARBOUR -> 0xFF17789A.toInt()
        Hall.GARDEN -> 0xFF4A3F9A.toInt(); Hall.TOWER -> 0xFFA83A5A.toInt(); Hall.PALACE -> 0xFF13706A.toInt()
    }

    /** A glaze's colour once it's tapped. The same as in tools/art/tiles.py. */
    fun of(g: Glaze) = BRIGHT[g.ordinal]
    private val BRIGHT = intArrayOf(0xFF39A9EE.toInt(), 0xFFFFD42E.toInt(), 0xFFFF5A4A.toInt(), 0xFF7FD04A.toInt(), 0xFF3FD6CF.toInt(), 0xFFC77BF2.toInt(), 0xFFF2925A.toInt(), 0xFFFF5FA8.toInt(), 0xFFFFB04D.toInt(), 0xFFFF7A6A.toInt())
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Sansita.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    BIRD({ moveTo(4f, 13f); cubicTo(5f, 7f, 11f, 9f, 13f, 7.5f); cubicTo(14f, 4.5f, 18.5f, 4.5f, 19f, 8f); lineTo(21.5f, 9f); lineTo(19f, 10.2f); cubicTo(19f, 16f, 14f, 18f, 10f, 17f); cubicTo(7f, 16.5f, 4.5f, 15.5f, 4f, 13f); close(); moveTo(4f, 13f); lineTo(2f, 17f); moveTo(11f, 17.2f); lineTo(11f, 20.5f) }),
    TILES({ addRoundRect(3.5f, 3.5f, 11f, 11f, 1.5f, 1.5f, Path.Direction.CW); addRoundRect(13f, 3.5f, 20.5f, 11f, 1.5f, 1.5f, Path.Direction.CW); addRoundRect(3.5f, 13f, 11f, 20.5f, 1.5f, 1.5f, Path.Direction.CW); addRoundRect(13f, 13f, 20.5f, 20.5f, 1.5f, 1.5f, Path.Direction.CW) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) }),
    FAST({ moveTo(5f, 6f); lineTo(11f, 12f); lineTo(5f, 18f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) });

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

/** A glazed tile: a clay edge, a raised line inside it, darker glaze towards the rim and the sky in its top half. */
class TileDrawable(private val colour: Int, private val round: Float, private val pressed: Boolean = false, private val line: Int = Palette.CREAM, private val lip: Float = 0f) : Painted() {
    private val box = RectF(); private var body: Shader? = null; private var sky: Shader? = null; private var edge = 0f
    override fun onBoundsChange(b: Rect) {
        box.set(b); if (pressed) box.top += lip else box.bottom -= lip
        edge = (minOf(box.width(), box.height()) * 0.05f).coerceIn(2f, round * 0.22f + 2f)
        body = LinearGradient(0f, box.top, 0f, box.bottom, intArrayOf(lift(colour, .14f), colour, lift(colour, -.16f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
        sky = LinearGradient(0f, box.top, 0f, box.top + box.height() * .5f, 0x58FFFFFF, 0x0CFFFFFF, Shader.TileMode.CLAMP)
    }
    override fun draw(c: Canvas) {
        val r = minOf(round, box.height() / 2)
        p.style = Paint.Style.FILL; p.shader = null
        if (lip > 0) { p.color = lift(colour, -.45f); c.drawRoundRect(box.left, box.top + (if (pressed) 0f else lip), box.right, box.bottom + (if (pressed) 0f else lip), r, r, p) }
        p.color = line; c.drawRoundRect(box, r, r, p)
        p.color = Palette.INK; p.shader = body; c.drawRoundRect(box.left + edge, box.top + edge, box.right - edge, box.bottom - edge, r - edge, r - edge, p)
        val e = edge * 2.1f
        p.shader = sky; c.drawRoundRect(box.left + e, box.top + e, box.right - e, box.top + box.height() * .47f, r - e, r - e, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = maxOf(1.5f, edge * .5f); p.color = line.fade(150); c.drawRoundRect(box.left + e, box.top + e, box.right - e, box.bottom - e, r - e, r - e, p)
    }
}

/** A sheet of cream glaze with a blue and a gold line round it, for the cards over a song. */
class PaneDrawable(private val round: Float) : Painted() {
    private val r = RectF()
    private fun ring(c: Canvas, colour: Int, by: Float) { r.set(bounds); r.inset(by, by); p.color = colour; c.drawRoundRect(r, round - by, round - by, p) }
    override fun draw(c: Canvas) { val u = round * .13f; ring(c, 0xFF7A4226.toInt(), 0f); ring(c, Palette.CREAM, u * .6f); ring(c, Palette.COBALT, u * 1.4f); ring(c, Palette.GOLD, u * 2.8f); ring(c, Palette.PAPER, u * 3.4f) }
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int, private val off: Int = Palette.STAR_OFF) : Painted() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * .53f, size * .5f); val on = bits shr i and 1 == 1
            p.style = Paint.Style.FILL; p.color = if (on) Palette.GOLD else off; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.STROKE; p.strokeWidth = size * .07f; p.strokeJoin = Paint.Join.ROUND; p.color = 0xFF8A5A10.toInt(); c.drawPath(path, p) }
        }
    }
}

/** One gold star. */
class OneStar(private val size: Int) : Painted() {
    private val path = Path()
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) { p.color = Palette.GOLD; c.drawPath(starPath(path, bounds.exactCenterX(), bounds.exactCenterY() + bounds.height() * .03f, bounds.width() * .5f), p) }
}

enum class ButtonStyle(val colour: Int) { PRIMARY(Palette.POPPY), SECONDARY(Palette.COBALT), LOCKED(0xFF8C7A72.toInt()) }

fun tileBack(c: Context, colour: Int, round: Int = 18): Drawable = StateListDrawable().apply {
    val lip = c.dp(5).toFloat()
    addState(intArrayOf(android.R.attr.state_pressed), TileDrawable(lift(colour, .1f), c.dp(round).toFloat(), pressed = true, lip = lip))
    addState(intArrayOf(), TileDrawable(colour, c.dp(round).toFloat(), lip = lip))
}

fun tileButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(22), c.dp(5))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26, colour: Int = style.colour) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(Palette.CREAM, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(tileBack(context, colour), Palette.CREAM, if (alone) null else drawn)
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
}
