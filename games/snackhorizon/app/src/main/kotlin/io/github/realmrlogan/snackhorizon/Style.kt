package io.github.realmrlogan.snackhorizon

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Color
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import io.github.realmrlogan.gamekit.IconDrawable
import io.github.realmrlogan.gamekit.Shape
import io.github.realmrlogan.gamekit.Shapes
import io.github.realmrlogan.gamekit.dp
import io.github.realmrlogan.gamekit.dress
import io.github.realmrlogan.gamekit.gameButton
import io.github.realmrlogan.gamekit.onALip

/** Deep space, lit by the glow of the ring. */
object Palette {
    const val SPACE = 0xFF150F2E.toInt()
    const val PANEL = 0xF01E1740.toInt()
    const val LINE = 0xFF4B3F86.toInt()
    const val QUIET = 0xFF2E2560.toInt()
    const val GLOW = 0xFFFFB347.toInt()
    const val GLOW_DEEP = 0xFFC96F1E.toInt()
    const val WHITE = Color.WHITE
    const val MUTED = 0xFFCFC8F2.toInt()
    const val HUD = 0xC4150F2E.toInt() // behind text over the stage
    const val ALARM = 0xFFFF6B5E.toInt()
}

/** Fredoka, a variable font trimmed to Latin and the weights used. */
object Fonts {
    lateinit var display: Typeface

    fun load(assets: AssetManager) {
        if (::display.isInitialized) return
        display = Typeface.Builder(assets, "fonts/Fredoka.ttf").setFontVariationSettings("'wght' 700").build()
    }
}

/** Pill button looks. [shadow] is the solid lip under the button. */
enum class ButtonStyle(val fill: Int, val text: Int, val shadow: Int) {
    PRIMARY(Palette.GLOW, Palette.SPACE, Palette.GLOW_DEEP),
    SECONDARY(Palette.QUIET, Palette.WHITE, 0xFF120C2A.toInt()),
    LOCKED(0xFF1B1539.toInt(), 0xFF9A92C4.toInt(), 0xFF120C2A.toInt()),
}

/** A pill on a solid lip. */
private fun Context.pillBackground(style: ButtonStyle): Drawable {
    fun face(color: Int) = GradientDrawable().apply { cornerRadius = 999f * resources.displayMetrics.density; setColor(color) }
    return onALip(dp(5), { face(style.shadow) }, { face(style.fill) })
}

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun pill(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit) =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply { look(style, icon) }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) =
    dress(context.pillBackground(style), style.text, icon?.drawable(style.text, context.dp(iconDp)))

private val NOTE: Shape = {
    moveTo(9f, 17.5f); lineTo(9f, 5.5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f)
    addCircle(6.5f, 17.5f, 2.5f, Path.Direction.CW); addCircle(16.5f, 15.5f, 2.5f, Path.Direction.CW)
}

/** Drawn, not written, so non-readers can tell buttons apart. */
enum class Icon(private val shape: Shape, private val filled: Boolean = false) {
    PLAY(Shapes.PLAY, filled = true),
    AGAIN(Shapes.AGAIN),
    PAUSE(Shapes.PAUSE),
    HOME(Shapes.HOME),
    EXIT(Shapes.EXIT),
    LOCK(Shapes.LOCK),
    DRIFT({ addCircle(12f, 12f, 4.5f, Path.Direction.CW); addArc(2.5f, 7.5f, 21.5f, 16.5f, 20f, 300f) }),
    CROWN({
        moveTo(4f, 18.5f); lineTo(3.5f, 7f); lineTo(8.5f, 11.5f); lineTo(12f, 5f); lineTo(15.5f, 11.5f); lineTo(20.5f, 7f); lineTo(20f, 18.5f); close()
    }),
    RING({ addCircle(12f, 12f, 8.5f, Path.Direction.CW); addCircle(12f, 12f, 4f, Path.Direction.CW) }),
    BOOK({
        moveTo(12f, 6.5f); lineTo(12f, 19.5f)
        moveTo(12f, 6.5f); quadTo(8f, 3.8f, 3f, 5f); lineTo(3f, 18f); quadTo(8f, 16.8f, 12f, 19.5f)
        moveTo(12f, 6.5f); quadTo(16f, 3.8f, 21f, 5f); lineTo(21f, 18f); quadTo(16f, 16.8f, 12f, 19.5f)
    }),
    BEFORE({ moveTo(14.5f, 5.5f); lineTo(8f, 12f); lineTo(14.5f, 18.5f) }),
    AFTER({ moveTo(9.5f, 5.5f); lineTo(16f, 12f); lineTo(9.5f, 18.5f) }),
    MUSIC({ NOTE() }),
    QUIET({ NOTE(); moveTo(3.5f, 3.5f); lineTo(20.5f, 20.5f) }),
    SOUND(Shapes.SOUND),
    SILENT(Shapes.SILENT),
    ;

    fun drawable(color: Int, size: Int) = IconDrawable(shape, color, size, filled)
}
