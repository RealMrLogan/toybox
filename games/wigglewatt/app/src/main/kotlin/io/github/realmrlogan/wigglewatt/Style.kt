package io.github.realmrlogan.wigglewatt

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
import io.github.realmrlogan.wigglewatt.play.District
import io.github.realmrlogan.wigglewatt.scene.MOODS
import kotlin.math.min

object Palette {
    const val NIGHT = 0xFF0B0A1E.toInt()
    /** Behind the lists. */
    const val SHEET = 0xFF131130.toInt()
    const val GLASS = 0xF01A1740.toInt()
    const val WHITE = 0xFFF4FBFF.toInt()
    const val SOFT = 0xFFA9A6D0.toInt()
    const val PINK = 0xFFFF2E88.toInt()
    const val CYAN = 0xFF19E3FF.toInt()
    const val YELLOW = 0xFFFFE04A.toInt()
    const val LIME = 0xFFB6FF2E.toInt()
    const val RED = 0xFFFF3B4E.toInt()
    const val OFF = 0xFF4E4B78.toInt()

    fun of(d: District) = MOODS[d.ordinal].wall or (0xFF shl 24)
}

fun Int.fade(alpha: Int) = this and 0xFFFFFF or (alpha.coerceIn(0, 255) shl 24)
/** From this colour to [other]. */
fun Int.to(other: Int, k: Float): Int {
    fun part(s: Int) = ((this ushr s and 255) + ((other ushr s and 255) - (this ushr s and 255)) * k).toInt() shl s
    return part(0) or part(8) or part(16) or (0xFF shl 24)
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/TiltNeon.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, Path.Direction.CW); addOval(14f, 13f, 19f, 18f, Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    /** Houses with lit windows. */
    CITY({ moveTo(3f, 20.5f); lineTo(3f, 9f); lineTo(9f, 9f); lineTo(9f, 20.5f); moveTo(9f, 20.5f); lineTo(9f, 3.5f); lineTo(16f, 3.5f); lineTo(16f, 20.5f); moveTo(16f, 12f); lineTo(21f, 12f); lineTo(21f, 20.5f); lineTo(3f, 20.5f); moveTo(12.4f, 8f); lineTo(12.6f, 8f); moveTo(12.4f, 13f); lineTo(12.6f, 13f) }),
    WIGGLER({ moveTo(3f, 18f); cubicTo(3f, 9f, 9f, 9f, 9f, 14f); cubicTo(9f, 20f, 15f, 20f, 15f, 13f); lineTo(15f, 10f); addOval(11.8f, 3f, 20.2f, 11.4f, Path.Direction.CW); moveTo(17f, 6.6f); lineTo(17.2f, 6.6f) }),
    BOLT({ moveTo(13.5f, 2.5f); lineTo(5.5f, 13.5f); lineTo(11.5f, 13.5f); lineTo(10f, 21.5f); lineTo(18.5f, 10f); lineTo(12.5f, 10f); close() }),
    MOON({ moveTo(19.5f, 14.5f); cubicTo(12f, 17f, 7f, 11f, 10f, 4f); cubicTo(2f, 7f, 2.5f, 20f, 12f, 20.5f); cubicTo(15.5f, 20.5f, 18.5f, 18.5f, 19.5f, 14.5f); close() }),
    SWAP({ moveTo(3.5f, 8f); lineTo(20f, 8f); moveTo(16f, 4f); lineTo(20f, 8f); lineTo(16f, 12f); moveTo(20.5f, 16f); lineTo(4f, 16f); moveTo(8f, 12f); lineTo(4f, 16f); lineTo(8f, 20f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** Dark glass with a lit tube bent round its edge. Pressed, it glows inside. */
class TubeDrawable(private val colour: Int, private val thick: Float, private val fill: Int = Palette.GLASS, private val round: Float = 0.32f) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF()
    override fun draw(c: Canvas) {
        val pad = thick * 1.7f; r.set(bounds); r.inset(pad, pad); val k = min(r.width(), r.height()) * round
        p.style = Paint.Style.FILL; p.color = fill; c.drawRoundRect(r, k, k, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = thick * 3.2f; p.color = colour.fade(38); c.drawRoundRect(r, k, k, p)
        p.strokeWidth = thick * 2f; p.color = colour.fade(70); c.drawRoundRect(r, k, k, p)
        p.strokeWidth = thick; p.color = colour; c.drawRoundRect(r, k, k, p)
        p.strokeWidth = thick * 0.36f; p.color = colour.to(-1, 0.8f); c.drawRoundRect(r, k, k, p)
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Up to three stars in a row; [bits] says which are won. */
class StarsDrawable(private val size: Int, private val gap: Int) : Drawable() {
    var bits = 0; set(v) { field = v; invalidateSelf() }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND }; private val path = Path()
    override fun getIntrinsicWidth() = size * 3 + gap * 2
    override fun getIntrinsicHeight() = size
    override fun draw(c: Canvas) {
        for (i in 0..2) {
            val on = bits shr i and 1 == 1; starPath(path, bounds.left + size / 2f + i * (size + gap), bounds.top + size * 0.53f, size * 0.38f)
            if (on) { p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.24f; p.color = Palette.YELLOW.fade(60); c.drawPath(path, p); p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = size * 0.07f; p.color = Palette.YELLOW; c.drawPath(path, p) }
            else { p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.07f; p.color = Palette.OFF; c.drawPath(path, p) }
        }
    }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** One star that's won. */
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

enum class ButtonStyle(val colour: Int, val fill: Int, val text: Int) {
    PRIMARY(Palette.PINK, 0xF05A1040.toInt(), Palette.WHITE), SECONDARY(Palette.CYAN, Palette.GLASS, Palette.WHITE), GOLD(Palette.YELLOW, 0xF0443A14.toInt(), Palette.WHITE), LOCKED(Palette.OFF, Palette.GLASS, Palette.SOFT)
}

fun tubeBack(c: Context, colour: Int, fill: Int): Drawable {
    val thick = c.dp(3).toFloat()
    return StateListDrawable().apply { addState(intArrayOf(android.R.attr.state_pressed), TubeDrawable(colour, thick * 1.25f, fill.to(colour, 0.45f))); addState(intArrayOf(), TubeDrawable(colour, thick, fill)) }
}

fun tubeButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(18), 0, c.dp(20), 0)
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 26) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 2 else iconDp))
    dress(tubeBack(context, style.colour, style.fill), style.text, if (alone) null else drawn)
    foreground = if (alone && drawn != null) InsetDrawable(drawn, 0) else null
    foregroundGravity = Gravity.CENTER
}
