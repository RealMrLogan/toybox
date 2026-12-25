package io.github.realmrlogan.swishtail

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.LinearGradient
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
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
import io.github.realmrlogan.swishtail.scene.picture

/** From the art board. */
object Palette {
    const val INK = 0xFF15131A.toInt()
    const val PAPER = 0xFFFFFAF0.toInt()
    const val RED = 0xFFD6301F.toInt()
    const val GREEN = 0xFF6BAB45.toInt()
    const val LOCKED = 0xFFA39B8C.toInt()
    val PARTY = intArrayOf(0xFFE8402C.toInt(), 0xFFF7A823.toInt(), 0xFF8FC24A.toInt(), 0xFF3F9FE8.toInt(), 0xFFF27BA4.toInt(), 0xFF8A5AF0.toInt())
}

object Fonts {
    lateinit var display: Typeface private set
    fun load(assets: AssetManager) { if (!::display.isInitialized) display = Typeface.createFromAsset(assets, "fonts/CaveatBrush.ttf") }
}

enum class Icon(val shape: Shape) {
    PLAY(Shapes.PLAY), AGAIN(Shapes.AGAIN), PAUSE(Shapes.PAUSE), HOME(Shapes.HOME), EXIT(Shapes.EXIT), LOCK(Shapes.LOCK), SOUND(Shapes.SOUND), SILENT(Shapes.SILENT),
    MUSIC({ moveTo(9f, 17.5f); lineTo(9f, 5f); lineTo(19f, 3.5f); lineTo(19f, 15.5f); addOval(4f, 15f, 9f, 20f, android.graphics.Path.Direction.CW); addOval(14f, 13f, 19f, 18f, android.graphics.Path.Direction.CW) }),
    NEXT({ moveTo(5f, 12f); lineTo(19f, 12f); moveTo(13f, 6f); lineTo(19f, 12f); lineTo(13f, 18f) }),
    BACK({ moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) }),
    BRUSH({ moveTo(20f, 4f); lineTo(12f, 12.5f); moveTo(12.5f, 12f); cubicTo(8f, 11f, 7f, 15f, 6.5f, 17f); cubicTo(6f, 18.5f, 5f, 19f, 4f, 19.5f); cubicTo(9f, 21f, 14f, 19f, 13.5f, 13f) }),
    PICTURES({ addRect(3.5f, 5f, 20.5f, 19f, android.graphics.Path.Direction.CW); moveTo(4f, 17.5f); lineTo(9.5f, 11f); lineTo(13f, 15f); lineTo(15.5f, 12.5f); lineTo(20f, 17.5f); addCircle(15.5f, 9f, 1.2f, android.graphics.Path.Direction.CW) }),
    ENDLESS({ moveTo(12f, 12f); cubicTo(8f, 6f, 3f, 7f, 3f, 12f); cubicTo(3f, 17f, 8f, 18f, 12f, 12f); cubicTo(16f, 6f, 21f, 7f, 21f, 12f); cubicTo(21f, 17f, 16f, 18f, 12f, 12f) });

    fun drawable(colour: Int, size: Int) = IconDrawable(shape, colour, size)
}

/** Paint for a button: white in the file, tinted here, stretched to fit. */
class DabDrawable(private val bitmap: Bitmap, colour: Int, private val inset: Int = 0) : Drawable() {
    private val at = Rect()
    private val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(colour, PorterDuff.Mode.SRC_IN) }
    override fun draw(c: Canvas) { at.set(bounds); at.inset(inset, inset); c.drawBitmap(bitmap, null, at, p) }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A dab in a brush's own colours, from its old end to its wet one. */
class SwatchDrawable(private val bitmap: Bitmap, private val colours: IntArray) : Drawable() {
    private var made: Bitmap? = null
    override fun onBoundsChange(b: Rect) {
        if (b.isEmpty) return
        val out = Bitmap.createBitmap(b.width(), b.height(), Bitmap.Config.ARGB_8888)
        val c = Canvas(out); val r = Rect(0, 0, b.width(), b.height())
        c.drawBitmap(bitmap, null, r, Paint(Paint.FILTER_BITMAP_FLAG))
        val both = if (colours.size == 1) intArrayOf(colours[0], colours[0]) else colours
        c.drawRect(r, Paint().apply { shader = LinearGradient(0f, 0f, b.width().toFloat(), 0f, both, null, Shader.TileMode.CLAMP); xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) })
        made = out
    }
    override fun draw(c: Canvas) { made?.let { c.drawBitmap(it, null, bounds, null) } }
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(cf: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

object Dabs {
    lateinit var wide: Bitmap private set
    lateinit var square: Bitmap private set
    fun load(assets: AssetManager) { if (!::wide.isInitialized) { wide = assets.picture("ui/dab"); square = assets.picture("ui/square") } }

    /** Shrinks a little while pressed, like a brush pushed onto paper. */
    fun back(c: Context, bitmap: Bitmap, colour: Int): Drawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), DabDrawable(bitmap, colour, c.dp(4)))
        addState(intArrayOf(), DabDrawable(bitmap, colour))
    }
}

enum class ButtonStyle(val back: Int, val text: Int) { PRIMARY(Palette.RED, Palette.PAPER), SECONDARY(Palette.INK, Palette.PAPER), LOCKED(Palette.LOCKED, Palette.PAPER) }

fun inkButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 24f, onClick: () -> Unit): Button =
    gameButton(c, label, Fonts.display, says, textSp, onClick).apply {
        setPadding(c.dp(20), 0, c.dp(22), 0)
        minWidth = c.dp(54)
        look(style, icon)
    }

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) {
    val alone = text.isEmpty()
    val drawn = icon?.drawable(style.text, context.dp(if (alone) iconDp + 4 else iconDp))
    dress(Dabs.back(context, if (alone) Dabs.square else Dabs.wide, style.back), style.text, if (alone) null else drawn)
    foreground = if (alone) drawn else null
    foregroundGravity = Gravity.CENTER
}
