package io.github.realmrlogan.scamper

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.onALip

/** Leaves, sand and coins, each edged in one dark ink. */
object Palette {
    const val INK = 0xFF12342B.toInt()
    const val CREAM = 0xFFFFF4D6.toInt()
    const val LEAF = 0xFFA6D13C.toInt()
    const val DEEP_LEAF = 0xFF2F8F4E.toInt()
    const val ORANGE = 0xFFFF9F1C.toInt()
    const val COIN = 0xFFFFC93C.toInt()
    const val HEART = 0xFFE2456B.toInt()
    const val FADED = 0xFFE6DCC0.toInt()
    const val FADED_INK = 0xFF5F6B55.toInt()
}

/** Lilita One, for everything. */
object Fonts {
    lateinit var display: Typeface

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        display = Typeface.createFromAsset(assets, "fonts/LilitaOne.ttf")
    }
}

enum class ButtonStyle(val fill: Int, val text: Int) {
    PRIMARY(Palette.ORANGE, Palette.INK),
    SECONDARY(Palette.LEAF, Palette.INK),
    PLAIN(Palette.CREAM, Palette.INK),
    LOCKED(Palette.FADED, Palette.FADED_INK),
}

/** A leaf: two round corners and two sharp ones. */
fun Context.leaf(color: Int, round: Int, border: Int = 3) = GradientDrawable().apply {
    val r = dp(round).toFloat(); val s = r * 0.3f
    cornerRadii = floatArrayOf(r, r, s, s, r, r, s, s)
    setColor(color)
    if (border > 0) setStroke(dp(border), Palette.INK)
}

/** A leaf on a solid lip. */
private fun Context.leafButton(style: ButtonStyle) = onALip(dp(5), { leaf(Palette.INK, 24) }, { leaf(style.fill, 24) })

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun leafButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit) =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { look(style, icon) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) =
    dress(context.leafButton(style), style.text, icon?.drawable(style.text, context.dp(iconDp)))

/** Drawn, not written, so non-readers can tell buttons apart. */
enum class Icon(private val shape: Shape, private val filled: Boolean = false) {
    PLAY(Shapes.PLAY, filled = true),
    AGAIN(Shapes.AGAIN),
    PAUSE(Shapes.PAUSE),
    HOME(Shapes.HOME),
    EXIT(Shapes.EXIT),
    LOCK(Shapes.LOCK),
    PAW({
        addOval(8.5f, 12.5f, 15.5f, 18.5f, Path.Direction.CW)
        addCircle(5f, 10.5f, 1.2f, Path.Direction.CW); addCircle(9.5f, 6.5f, 1.3f, Path.Direction.CW)
        addCircle(14.5f, 6.5f, 1.3f, Path.Direction.CW); addCircle(19f, 10.5f, 1.2f, Path.Direction.CW)
    }, filled = true),
    MAP({ moveTo(5.5f, 20f); lineTo(5.5f, 4f); lineTo(18.5f, 4f); lineTo(15f, 8.5f); lineTo(18.5f, 13f); lineTo(5.5f, 13f) }),
    NEXT({ moveTo(4.5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    SNAIL({
        addCircle(13f, 10.5f, 5.5f, Path.Direction.CW); addCircle(13f, 10.5f, 1.8f, Path.Direction.CW)
        moveTo(20.5f, 18.5f); lineTo(6.5f, 18.5f); quadTo(4f, 18f, 4f, 14f); lineTo(3f, 10.5f); moveTo(4f, 14f); lineTo(6f, 11f)
    }),
    COIN({ // a paw on a coin
        addCircle(12f, 12f, 9f, Path.Direction.CW)
        addCircle(12f, 14.2f, 1.3f, Path.Direction.CW)
        for ((x, y) in listOf(8.4f to 11.4f, 12f to 9f, 15.6f to 11.4f)) addCircle(x, y, 0.35f, Path.Direction.CW)
    }),
    HAT({
        moveTo(3f, 17f); quadTo(12f, 20.5f, 21f, 17f)
        moveTo(6.5f, 17.5f); lineTo(8f, 6.5f); quadTo(12f, 4.5f, 16f, 6.5f); lineTo(17.5f, 17.5f)
        moveTo(7.2f, 13f); quadTo(12f, 15f, 16.8f, 13f)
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
