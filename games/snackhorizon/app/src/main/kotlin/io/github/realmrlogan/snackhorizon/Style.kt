package io.github.realmrlogan.snackhorizon

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.Color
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

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

/** Hides status bar, nav bar and the tablet taskbar; an edge swipe shows them briefly. */
fun Activity.goFullscreen() = window.insetsController?.run {
    hide(WindowInsets.Type.systemBars())
    systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
}

fun View.showIf(on: Boolean) { visibility = if (on) View.VISIBLE else View.GONE }

/** Pill button looks. [shadow] is the solid lip under the button. */
enum class ButtonStyle(val fill: Int, val text: Int, val shadow: Int) {
    PRIMARY(Palette.GLOW, Palette.SPACE, Palette.GLOW_DEEP),
    SECONDARY(Palette.QUIET, Palette.WHITE, 0xFF120C2A.toInt()),
    LOCKED(0xFF1B1539.toInt(), 0xFF9A92C4.toInt(), 0xFF120C2A.toInt()),
}

/** A pill on a solid lip; the face drops onto the lip while pressed. */
private fun Context.pillBackground(style: ButtonStyle): Drawable {
    val lip = dp(5)
    fun face(color: Int) = GradientDrawable().apply { cornerRadius = 999f * resources.displayMetrics.density; setColor(color) }
    fun layered(pressed: Boolean) = LayerDrawable(arrayOf(face(style.shadow), face(style.fill))).apply {
        setLayerInset(0, 0, lip, 0, 0)
        if (pressed) setLayerInset(1, 0, lip, 0, 0) else setLayerInset(1, 0, 0, 0, lip)
    }
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), layered(pressed = true))
        addState(intArrayOf(), layered(pressed = false))
    }
}

/** A button with [label], an [icon], or both. [says] is for screen readers when there's no label. */
fun pill(c: Context, label: String, style: ButtonStyle, icon: Icon? = null, says: String = label, textSp: Float = 22f, onClick: () -> Unit) = Button(c).apply {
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
    background = context.pillBackground(style)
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
enum class Icon { PLAY, AGAIN, PAUSE, HOME, LOCK, DRIFT, CROWN, RING, SOUND, SILENT }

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
        p.style = if (icon == Icon.PLAY) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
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
            Icon.CROWN -> { path.moveTo(4f, 18.5f); path.lineTo(3.5f, 7f); path.lineTo(8.5f, 11.5f); path.lineTo(12f, 5f); path.lineTo(15.5f, 11.5f); path.lineTo(20.5f, 7f); path.lineTo(20f, 18.5f); path.close() }
            Icon.RING -> { path.addCircle(12f, 12f, 8.5f, Path.Direction.CW); path.addCircle(12f, 12f, 4f, Path.Direction.CW) }
            Icon.SOUND, Icon.SILENT -> {
                path.moveTo(3.5f, 9.5f); path.lineTo(7f, 9.5f); path.lineTo(11.5f, 5.5f); path.lineTo(11.5f, 18.5f); path.lineTo(7f, 14.5f); path.lineTo(3.5f, 14.5f); path.close()
                if (icon == Icon.SOUND) { path.addArc(10f, 7.5f, 18f, 16.5f, -50f, 100f); path.addArc(9f, 4f, 22f, 20f, -45f, 90f) }
                else { path.moveTo(15.5f, 9.5f); path.lineTo(20.5f, 14.5f); path.moveTo(20.5f, 9.5f); path.lineTo(15.5f, 14.5f) }
            }
            Icon.DRIFT -> { path.addCircle(12f, 12f, 4.5f, Path.Direction.CW); path.addArc(2.5f, 7.5f, 21.5f, 16.5f, 20f, 300f) }
        }
        c.drawPath(path, p)
        c.restore()
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
