package io.github.realmrlogan.scamper

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button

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

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

/** Hides status bar, nav bar and the tablet taskbar; an edge swipe shows them briefly. */
fun Activity.goFullscreen() = window.insetsController?.run {
    hide(WindowInsets.Type.systemBars())
    systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}

fun View.showIf(on: Boolean) { visibility = if (on) View.VISIBLE else View.GONE }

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

/** A leaf on a solid lip; the face drops onto the lip while pressed. */
private fun Context.leafButton(style: ButtonStyle): Drawable {
    val lip = dp(5)
    fun layered(pressed: Boolean) = LayerDrawable(arrayOf(leaf(Palette.INK, 24), leaf(style.fill, 24))).apply {
        setLayerInset(0, 0, lip, 0, 0)
        if (pressed) setLayerInset(1, 0, lip, 0, 0) else setLayerInset(1, 0, 0, 0, lip)
    }
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), layered(pressed = true))
        addState(intArrayOf(), layered(pressed = false))
    }
}

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun leafButton(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit) = Button(c).apply {
    stateListAnimator = null // drop Material's elevation shadow
    minWidth = 0; minimumWidth = 0
    isAllCaps = false
    typeface = Fonts.display
    textSize = textSp
    text = label
    contentDescription = says
    val side = when { label.isEmpty() -> 14; textSp < 16f -> 14; else -> 22 }
    maxLines = 1
    setPadding(c.dp(side), 0, c.dp(side), c.dp(5))
    look(style, icon)
    setOnClickListener { onClick() }
}

fun Button.look(style: ButtonStyle, icon: Icon?, iconDp: Int = 28) {
    background = context.leafButton(style)
    setTextColor(style.text)
    setCompoundDrawablesRelative(icon?.let { IconDrawable(it, style.text, context.dp(iconDp)) }, null, null, null)
    compoundDrawablePadding = if (text.isEmpty()) 0 else context.dp(10)
}

/** Puts a five-pointed star into [path], reusing it. */
fun starPath(path: Path, x: Float, y: Float, r: Float) = path.apply {
    rewind()
    for (i in 0 until 10) {
        val a = Math.PI * i / 5 - Math.PI / 2
        val k = if (i % 2 == 0) r else r * 0.5f
        val px = x + k * kotlin.math.cos(a).toFloat()
        val py = y + k * kotlin.math.sin(a).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** Drawn, not written, so non-readers can tell buttons apart. */
enum class Icon { PLAY, AGAIN, PAUSE, HOME, LOCK, PAW, MAP, NEXT, SNAIL, COIN, SOUND, SILENT }

class IconDrawable(private val icon: Icon, color: Int, private val size: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; strokeWidth = 3f
    }
    private val path = Path()

    init { setBounds(0, 0, size, size) }

    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size

    override fun draw(c: Canvas) {
        c.save()
        c.translate(bounds.left.toFloat(), bounds.top.toFloat())
        c.scale(bounds.width() / 24f, bounds.width() / 24f) // the icon grid is 24×24
        path.reset()
        p.style = if (icon == Icon.PLAY || icon == Icon.PAW) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
        when (icon) {
            Icon.PLAY -> { path.moveTo(8f, 5.5f); path.lineTo(18.5f, 12f); path.lineTo(8f, 18.5f); path.close() }
            Icon.AGAIN -> {
                path.addArc(4.5f, 4.5f, 19.5f, 19.5f, -20f, -290f)
                path.moveTo(20.5f, 3.5f); path.lineTo(19.2f, 9.6f); path.lineTo(13.2f, 8.4f)
            }
            Icon.PAUSE -> { path.moveTo(8.5f, 5.5f); path.lineTo(8.5f, 18.5f); path.moveTo(15.5f, 5.5f); path.lineTo(15.5f, 18.5f) }
            Icon.HOME -> { path.moveTo(3.5f, 11.5f); path.lineTo(12f, 4f); path.lineTo(20.5f, 11.5f); path.moveTo(6.5f, 10.5f); path.lineTo(6.5f, 19.5f); path.lineTo(17.5f, 19.5f); path.lineTo(17.5f, 10.5f) }
            Icon.LOCK -> {
                path.addRoundRect(5f, 11f, 19f, 20.5f, 2.5f, 2.5f, Path.Direction.CW)
                path.addArc(8f, 3.5f, 16f, 12f, 180f, 180f); path.moveTo(8f, 8f); path.lineTo(8f, 11f); path.moveTo(16f, 8f); path.lineTo(16f, 11f)
            }
            Icon.PAW -> {
                path.addOval(8.5f, 12.5f, 15.5f, 18.5f, Path.Direction.CW)
                path.addCircle(5f, 10.5f, 1.2f, Path.Direction.CW); path.addCircle(9.5f, 6.5f, 1.3f, Path.Direction.CW)
                path.addCircle(14.5f, 6.5f, 1.3f, Path.Direction.CW); path.addCircle(19f, 10.5f, 1.2f, Path.Direction.CW)
            }
            Icon.MAP -> { path.moveTo(5.5f, 20f); path.lineTo(5.5f, 4f); path.lineTo(18.5f, 4f); path.lineTo(15f, 8.5f); path.lineTo(18.5f, 13f); path.lineTo(5.5f, 13f) }
            Icon.NEXT -> { path.moveTo(4.5f, 12f); path.lineTo(19f, 12f); path.moveTo(13f, 6f); path.lineTo(19f, 12f); path.lineTo(13f, 18f) }
            Icon.SNAIL -> {
                path.addCircle(13f, 10.5f, 5.5f, Path.Direction.CW); path.addCircle(13f, 10.5f, 1.8f, Path.Direction.CW)
                path.moveTo(20.5f, 18.5f); path.lineTo(6.5f, 18.5f); path.quadTo(4f, 18f, 4f, 14f); path.lineTo(3f, 10.5f); path.moveTo(4f, 14f); path.lineTo(6f, 11f)
            }
            Icon.COIN -> { // a paw on a coin
                path.addCircle(12f, 12f, 9f, Path.Direction.CW)
                path.addCircle(12f, 14.2f, 1.3f, Path.Direction.CW)
                for ((x, y) in listOf(8.4f to 11.4f, 12f to 9f, 15.6f to 11.4f)) path.addCircle(x, y, 0.35f, Path.Direction.CW)
            }
            Icon.SOUND, Icon.SILENT -> {
                path.moveTo(3.5f, 9.5f); path.lineTo(7f, 9.5f); path.lineTo(11.5f, 5.5f); path.lineTo(11.5f, 18.5f); path.lineTo(7f, 14.5f); path.lineTo(3.5f, 14.5f); path.close()
                if (icon == Icon.SOUND) { path.addArc(10f, 7.5f, 18f, 16.5f, -50f, 100f); path.addArc(9f, 4f, 22f, 20f, -45f, 90f) }
                else { path.moveTo(15.5f, 9.5f); path.lineTo(20.5f, 14.5f); path.moveTo(20.5f, 9.5f); path.lineTo(15.5f, 14.5f) }
            }
        }
        c.drawPath(path, p)
        c.restore()
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
