package io.github.realmrlogan.jitterbox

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
import io.github.realmrlogan.jitterbox.play.Place

private fun c(rgb: Int) = rgb or (0xFF shl 24)

/** The inks one part of a song is printed in. [line] is drawn on the [ground], and [hot] is in the thorns. */
class Inks(sky: Int, shape: Int, far: Int, mid: Int, near: Int, glow: Int, ground: Int, line: Int, hot: Int) {
    val sky = c(sky); val shape = c(shape); val far = c(far); val mid = c(mid); val near = c(near); val glow = c(glow); val ground = c(ground); val line = c(line); val hot = c(hot)
}

object Palette {
    const val INK = 0xFF1F1A33.toInt()
    const val CREAM = 0xFFFFF3D9.toInt()
    const val SOFT = 0xFF6A5E78.toInt()
    const val RED = 0xFFD93E27.toInt()
    const val GOLD = 0xFFFFB81F.toInt()
    const val TEAL = 0xFF0F6E6B.toInt()
    const val GREY = 0xFF7C7488.toInt()
    const val STAR_OFF = 0x40FFF3D9

    /** Every place is printed three ways, and the parts of a song take turns. */
    fun of(p: Place) = PLACES[p.ordinal]
    private val PLACES = listOf(
        listOf(Inks(0xFFCF70, 0xFFE3A1, 0xF59A4C, 0xD9573D, 0x8A3550, 0xFFE9B0, 0x2E1838, 0x4A2A54, 0xE8452C), Inks(0xF5806A, 0xFFA58A, 0xD95A5F, 0xA83C62, 0x6B2C62, 0xFFD98A, 0x26143C, 0x43265A, 0xE8452C), Inks(0x8FD3C8, 0xC2EBDD, 0x5FB0AE, 0x347F8F, 0x2A5475, 0xFFE9B0, 0x152A48, 0x26436A, 0xE8452C)),
        listOf(Inks(0x7FD4D0, 0xFFF0C2, 0x3FA9A8, 0x1F7F95, 0x1C5570, 0xFF9A6A, 0x0E2A42, 0x1D4460, 0xF0503A), Inks(0xFFB27A, 0xFFE9B0, 0xF07F62, 0xC9506A, 0x7D3568, 0xFFE08A, 0x2F1840, 0x4C2A5E, 0xF0503A), Inks(0x4B5FB0, 0xF7E7A8, 0x3A4A96, 0x2B3678, 0x232A5E, 0x7FF0D8, 0x0F1233, 0x222857, 0xFF6A5A)),
        listOf(Inks(0x34408A, 0x8390D8, 0x4A5AA8, 0x2A3474, 0x1D2456, 0xFFD166, 0x0C0D26, 0x1E2148, 0xFF6A5A), Inks(0x1F6470, 0x7CC7BE, 0x2F8288, 0x174C5A, 0x123A48, 0xFFD98A, 0x07202A, 0x153A44, 0xFF6A5A), Inks(0x6B3F82, 0xE0A0C8, 0x87559C, 0x50306A, 0x3C2456, 0xFFC27A, 0x1A0F2C, 0x33204C, 0xFF6A5A)),
        listOf(Inks(0xFF9D8A, 0xFFD0B0, 0xF0706A, 0xC43C62, 0x8A2B60, 0xFFD24A, 0x330F33, 0x541E4E, 0xE8452C), Inks(0xFFD05A, 0xFFEBA8, 0xF59A3C, 0xDB5F3A, 0x9C3450, 0xFFF3D9, 0x35143A, 0x54264E, 0xE8452C), Inks(0x5A3A94, 0xB08AE0, 0x7650B4, 0x9C3C94, 0x4A2478, 0xFFD24A, 0x1C0D38, 0x35205A, 0xFF6A5A)),
        listOf(Inks(0x3B2A6B, 0x6B54B4, 0x8A5CC4, 0xC2559B, 0x5A2F86, 0x7FF0D8, 0x180E34, 0x32225C, 0xFF6A7A), Inks(0x14506A, 0x2F86A0, 0x3FA4B4, 0xE0785A, 0x1E3F66, 0xFFE08A, 0x0A1E34, 0x1A3A56, 0xFF6A5A), Inks(0x8C3A78, 0xC065A0, 0xE08AB0, 0x5E3A9C, 0x4A2468, 0xFFE08A, 0x1E0F34, 0x3A2058, 0xFF6A5A)),
        listOf(Inks(0x8F2636, 0xC04848, 0x6A1A30, 0xE0873A, 0x4A1630, 0xFFD98A, 0x180A1E, 0x361A34, 0xFF6A4A), Inks(0x1F5C66, 0x4A98A0, 0x174650, 0xE8A84A, 0x14343E, 0xFFE9B0, 0x08181E, 0x1A363E, 0xFF6A5A), Inks(0x46307A, 0x7A5CB8, 0x35245F, 0xF07F8F, 0x281C4C, 0xFFE08A, 0x0F0A22, 0x282046, 0xFF6A5A)),
    )
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)

/** Towards white, or black when [k] is below 0. */
fun lift(colour: Int, k: Float): Int {
    fun part(shift: Int): Int { val v = colour shr shift and 255; return (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt() shl shift }
    return part(16) or part(8) or part(0) or (0xFF shl 24)
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/Boogaloo.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    RECORD({ addOval(3f, 3f, 21f, 21f, Path.Direction.CW); addOval(9.5f, 9.5f, 14.5f, 14.5f, Path.Direction.CW) }),
    BOX({ addRoundRect(4f, 4f, 20f, 20f, 2f, 2f, Path.Direction.CW); moveTo(9f, 9.5f); lineTo(9f, 10.5f); moveTo(15f, 9.5f); lineTo(15f, 10.5f); addArc(8f, 9f, 16f, 17f, 20f, 140f) }),
    PENCIL({ moveTo(4f, 20f); lineTo(5.5f, 14.5f); lineTo(16f, 4f); lineTo(20f, 8f); lineTo(9.5f, 18.5f); close(); moveTo(13.5f, 6.5f); lineTo(17.5f, 10.5f) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) }),
    ERASE({ moveTo(8f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(8f, 19f); lineTo(2.5f, 12f); close(); moveTo(11.5f, 9f); lineTo(17f, 15f); moveTo(17f, 9f); lineTo(11.5f, 15f) }),
    PLUS({ moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) }),
    AHEAD({ moveTo(5f, 6f); lineTo(13f, 12f); lineTo(5f, 18f); close(); moveTo(18f, 6f); lineTo(18f, 18f) });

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

/** A piece of coloured card, cut out by hand and lying on its own shadow. Pressed, it goes down onto it. */
class CardDrawable(private val colour: Int, private val lip: Float, private val pressed: Boolean = false, private val shadow: Int = Palette.INK) : Painted() {
    private val shape = Path()
    override fun onBoundsChange(b: Rect) {
        val w = b.width() - lip; val h = b.height() - lip; val k = minOf(w, h) * .035f; val l = b.left.toFloat(); val t = b.top.toFloat()
        shape.rewind(); shape.moveTo(l + k * .2f, t + k); shape.lineTo(l + w - k * .3f, t); shape.lineTo(l + w, t + h - k * .8f); shape.lineTo(l + k, t + h); shape.close()
    }
    override fun draw(c: Canvas) {
        c.save(); c.translate(lip, lip); p.color = shadow; c.drawPath(shape, p); c.restore()
        c.save(); if (pressed) c.translate(lip * .75f, lip * .75f); p.color = colour; c.drawPath(shape, p); c.restore()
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
            starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * .53f, size * .5f); val on = bits shr i and 1 == 1
            p.style = Paint.Style.FILL; p.color = if (on) Palette.GOLD else off; c.drawPath(path, p)
            if (on) { p.style = Paint.Style.STROKE; p.strokeWidth = size * .08f; p.strokeJoin = Paint.Join.ROUND; p.color = Palette.INK; c.drawPath(path, p) }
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

enum class ButtonStyle(val colour: Int) { PRIMARY(Palette.RED), SECONDARY(Palette.TEAL), LOCKED(Palette.GREY) }

fun cardBack(c: Context, colour: Int): Drawable = StateListDrawable().apply {
    val lip = c.dp(5).toFloat()
    addState(intArrayOf(android.R.attr.state_pressed), CardDrawable(lift(colour, .1f), lip, pressed = true))
    addState(intArrayOf(), CardDrawable(colour, lip))
}

fun cardButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(24), c.dp(5))
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26, colour: Int = style.colour) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(Palette.CREAM, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(cardBack(context, colour), Palette.CREAM, if (alone) null else drawn)
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
}
