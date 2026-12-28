package io.github.realmrlogan.skidderwink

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
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.onALip

/** Lacquered wood, like the box an old toy came in. */
object Palette {
    const val INK = 0xFF24304E.toInt()
    const val CREAM = 0xFFFFF4DC.toInt()
    const val RED = 0xFFE4483B.toInt()
    const val SUNNY = 0xFFF9C440.toInt()
    const val TEAL = 0xFF7CCBBE.toInt()
    const val FADED = 0xFFDDD5C6.toInt()
    const val FADED_INK = 0xFF625F6A.toInt()
}

/** Shrikhand, for everything. */
object Fonts {
    lateinit var display: Typeface

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        display = Typeface.createFromAsset(assets, "fonts/Shrikhand.ttf")
    }
}

enum class ButtonStyle(val fill: Int, val text: Int) {
    PRIMARY(Palette.SUNNY, Palette.INK),
    SECONDARY(Palette.TEAL, Palette.INK),
    PLAIN(Palette.CREAM, Palette.INK),
    LOCKED(Palette.FADED, Palette.FADED_INK),
}

/** [color] at [much] of its brightness. */
fun darker(color: Int, much: Float = 0.68f): Int {
    fun part(shift: Int) = ((color shr shift and 255) * much).toInt() shl shift
    return (0xFF shl 24) or part(16) or part(8) or part(0)
}

/** A painted board with round corners, a line round it and a gleam along its top. With [flag], a chequered strip runs along its top edge. */
class Board(private val color: Int, private val round: Float, private val d: Float, private val gleam: Boolean = true, private val flag: Boolean = false) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private val clip = Path()

    override fun draw(c: Canvas) {
        box.set(bounds)
        fill.color = color
        c.drawRoundRect(box, round, round, fill)
        if (flag) {
            c.save()
            clip.rewind(); clip.addRoundRect(box, round, round, Path.Direction.CW); c.clipPath(clip)
            val s = 9 * d
            fill.color = Palette.INK
            for (row in 0..1) { var x = box.left + s * row; while (x < box.right) { c.drawRect(x, box.top + s * row, x + s, box.top + s * (row + 1), fill); x += 2 * s } }
            c.restore()
        } else if (gleam) {
            fill.color = 0x55FFFFFF
            box.set(bounds.left + round * 0.6f, bounds.top + 4 * d, bounds.right - round * 0.6f, bounds.top + 8 * d)
            c.drawRoundRect(box, 2 * d, 2 * d, fill)
        }
    }

    override fun setAlpha(alpha: Int) { fill.alpha = alpha }
    override fun setColorFilter(f: ColorFilter?) { fill.colorFilter = f }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

fun Context.board(color: Int, roundDp: Int = 26, gleam: Boolean = true, flag: Boolean = false) = Board(color, dp(roundDp).toFloat(), resources.displayMetrics.density, gleam, flag)

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun toyButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 21f, onClick: () -> Unit) =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { look(style, icon) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) = dress(
    onALip(context.dp(5), { context.board(darker(style.fill), gleam = false) }, { context.board(style.fill) }),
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
    LEFT({ moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f) }),
    RIGHT({ moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }),
    TICK({ moveTo(4.5f, 12.5f); lineTo(10f, 18f); lineTo(19.5f, 6.5f) }),
    TRACKS({ // a loop of road, with a bend in it
        moveTo(8f, 4.5f); lineTo(16f, 4.5f); quadTo(20.5f, 4.5f, 20.5f, 9f); lineTo(20.5f, 15f); quadTo(20.5f, 19.5f, 16.5f, 19.5f)
        quadTo(12.5f, 19.5f, 12.5f, 15.5f); quadTo(12.5f, 12f, 8.5f, 12f); quadTo(3.5f, 12f, 3.5f, 8f); quadTo(3.5f, 4.5f, 8f, 4.5f); close()
    }),
    CAR({
        moveTo(3f, 15.5f); lineTo(3f, 12.5f); quadTo(3.5f, 10.5f, 7f, 10.5f); quadTo(9f, 6f, 13f, 6f); quadTo(16.5f, 6f, 17.5f, 10.5f); quadTo(21f, 11f, 21f, 13.5f); lineTo(21f, 15.5f); close()
        addCircle(7.5f, 17f, 2f, Path.Direction.CW); addCircle(16.5f, 17f, 2f, Path.Direction.CW)
    }),
    TWO({ // two people
        addCircle(7.5f, 8f, 3f, Path.Direction.CW); addCircle(16.5f, 8f, 3f, Path.Direction.CW)
        moveTo(2.5f, 19f); quadTo(2.5f, 13.5f, 7.5f, 13.5f); quadTo(11f, 13.5f, 12f, 16.5f); quadTo(13f, 13.5f, 16.5f, 13.5f); quadTo(21.5f, 13.5f, 21.5f, 19f)
    }),
    STAR({
        for (i in 0 until 10) {
            val a = Math.PI * i / 5 - Math.PI / 2; val k = if (i % 2 == 0) 9.2 else 4.6
            val x = (12 + k * Math.cos(a)).toFloat(); val y = (12.8 + k * Math.sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }, filled = true),
    MUSIC({
        addCircle(6.5f, 17.5f, 2.3f, Path.Direction.CW); addCircle(16.5f, 15.5f, 2.3f, Path.Direction.CW)
        moveTo(8.8f, 17.5f); lineTo(8.8f, 6.5f); lineTo(18.8f, 4.5f); lineTo(18.8f, 15.5f)
    }),
    SOUND(Shapes.SOUND),
    SILENT(Shapes.SILENT),
    ;

    fun drawable(color: Int, size: Int) = IconDrawable(shape, color, size, filled)
}
