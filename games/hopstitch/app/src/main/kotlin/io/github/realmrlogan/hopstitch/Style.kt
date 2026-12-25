package io.github.realmrlogan.hopstitch

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.onALip

/** Pieces of felt, sewn on. */
object Palette {
    const val INK = 0xFF3A2A45.toInt()
    const val CREAM = 0xFFFFF6E4.toInt()
    const val SUNNY = 0xFFF6C445.toInt()
    const val CHERRY = 0xFFDE5148.toInt()
    const val MINT = 0xFFA9E3C9.toInt()
    const val FADED = 0xFFDDD3CB.toInt()
    const val FADED_INK = 0xFF675B6B.toInt()
}

/** Sniglet, for everything. */
object Fonts {
    lateinit var display: Typeface

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        display = Typeface.createFromAsset(assets, "fonts/Sniglet.ttf")
    }
}

enum class ButtonStyle(val fill: Int, val text: Int) {
    PRIMARY(Palette.SUNNY, Palette.INK),
    SECONDARY(Palette.MINT, Palette.INK),
    PLAIN(Palette.CREAM, Palette.INK),
    LOCKED(Palette.FADED, Palette.FADED_INK),
}

/** [color] at [much] of its brightness. */
fun darker(color: Int, much: Float = 0.68f): Int {
    fun part(shift: Int) = ((color shr shift and 255) * much).toInt() shl shift
    return (0xFF shl 24) or part(16) or part(8) or part(0)
}

/** A piece of felt with round corners. A running stitch in [thread] goes round inside its edge, unless that's 0. */
class Felt(private val color: Int, private val round: Float, private val d: Float, private val thread: Int = darker(color, 0.8f)) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = this@Felt.color }
    private val sewn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2.2f * d; strokeCap = Paint.Cap.ROUND; color = thread
        pathEffect = DashPathEffect(floatArrayOf(6 * d, 5.5f * d), 0f)
    }
    private val box = RectF()

    override fun draw(c: Canvas) {
        box.set(bounds)
        c.drawRoundRect(box, round, round, fill)
        if (thread == 0) return
        val edge = 5 * d
        box.inset(edge, edge)
        c.drawRoundRect(box, round - edge, round - edge, sewn)
    }

    override fun setAlpha(alpha: Int) { fill.alpha = alpha; sewn.alpha = alpha }
    override fun setColorFilter(f: ColorFilter?) { fill.colorFilter = f; sewn.colorFilter = f }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

fun Context.felt(color: Int, roundDp: Int = 22, thread: Int = darker(color, 0.8f)) = Felt(color, dp(roundDp).toFloat(), resources.displayMetrics.density, thread)

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun feltButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 21f, onClick: () -> Unit) =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { look(style, icon) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) = dress(
    onALip(context.dp(5), { context.felt(darker(style.fill), thread = 0) }, { context.felt(style.fill) }),
    style.text, icon?.drawable(style.text, context.dp(iconDp)),
)

/** Drawn, not written, so non-readers can tell buttons apart. */
enum class Icon(private val shape: Shape, private val filled: Boolean = false) {
    PLAY(Shapes.PLAY, filled = true),
    AGAIN(Shapes.AGAIN),
    PAUSE(Shapes.PAUSE),
    HOME(Shapes.HOME),
    EXIT(Shapes.EXIT),
    LOCK(Shapes.LOCK),
    NEXT({ moveTo(4.5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    QUILT({ // four patches
        addRoundRect(3.5f, 3.5f, 20.5f, 20.5f, 2f, 2f, Path.Direction.CW)
        moveTo(12f, 3.5f); lineTo(12f, 20.5f); moveTo(3.5f, 12f); lineTo(20.5f, 12f)
    }),
    JUMPER({
        moveTo(8.5f, 4f); quadTo(12f, 7.5f, 15.5f, 4f); lineTo(21f, 8f); lineTo(18.6f, 12.4f); lineTo(16.8f, 11.4f); lineTo(16.8f, 20f)
        lineTo(7.2f, 20f); lineTo(7.2f, 11.4f); lineTo(5.4f, 12.4f); lineTo(3f, 8f); close()
    }),
    BUTTON({ // the sewing kind
        addCircle(12f, 12f, 9f, Path.Direction.CW)
        for (x in floatArrayOf(9.3f, 14.7f)) for (y in floatArrayOf(9.3f, 14.7f)) addCircle(x, y, 0.4f, Path.Direction.CW)
    }),
    KNIT({ // round, with two ears
        addCircle(12f, 14f, 6.8f, Path.Direction.CW)
        moveTo(8.6f, 8f); lineTo(7.6f, 2.8f); lineTo(11f, 7f); moveTo(15.4f, 8f); lineTo(16.4f, 2.8f); lineTo(13f, 7f)
        addCircle(9.6f, 13.5f, 0.3f, Path.Direction.CW); addCircle(14.4f, 13.5f, 0.3f, Path.Direction.CW)
    }),
    MUSIC({
        addCircle(6.5f, 17.5f, 2.3f, Path.Direction.CW); addCircle(16.5f, 15.5f, 2.3f, Path.Direction.CW)
        moveTo(8.8f, 17.5f); lineTo(8.8f, 6.5f); lineTo(18.8f, 4.5f); lineTo(18.8f, 15.5f)
    }),
    SOUND(Shapes.SOUND),
    SILENT(Shapes.SILENT),
    ;

    fun drawable(color: Int, size: Int) = IconDrawable(shape, color, size, filled)
}
