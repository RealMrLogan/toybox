package io.github.realmrlogan.sandyclaws

import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button

/** Heavy wax crayon colours, from the style board. */
object Palette {
    const val INK = 0xFF2A1836.toInt()   // outlines and text
    const val SUN = 0xFFFFC928.toInt()
    const val PAPER = 0xFFFFFDF6.toInt()
    const val SKY = 0xFF9CDCF7.toInt()   // behind the picture, on screens it doesn't fill
    const val ELASTIC = 0xFFFF6F61.toInt()
    const val ELASTIC_1 = 0xFFFFC928.toInt() // one per slingshot look
    const val ELASTIC_2 = 0xFF4FAE5B.toInt()
    const val ELASTIC_3 = 0xFFFF6F61.toInt()
    const val ELASTIC_4 = 0xFF8F6FD1.toInt()
    const val LOCKED = 0x99FFFDF6.toInt()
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

/** Drawn, not written, so non-readers can tell buttons apart. */
enum class Icon { AGAIN, NEXT, SKIP, BACK, MAP, GIFT, SOUND_ON, SOUND_OFF }

private class IconDrawable(private val icon: Icon) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.INK; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    override fun draw(c: Canvas) {
        val u = bounds.width() / 24f // the icon grid is 24×24
        c.save()
        c.translate(bounds.left.toFloat(), bounds.top.toFloat())
        c.scale(u, u)
        p.strokeWidth = 3f
        path.reset()
        p.style = Paint.Style.STROKE
        when (icon) {
            Icon.AGAIN -> {
                c.drawArc(4.5f, 4.5f, 19.5f, 19.5f, -20f, -290f, false, p)
                path.moveTo(20.5f, 3.5f); path.lineTo(19.2f, 9.6f); path.lineTo(13.2f, 8.4f)
                c.drawPath(path, p)
            }
            Icon.NEXT -> {
                p.style = Paint.Style.FILL_AND_STROKE
                path.moveTo(8f, 5.5f); path.lineTo(18.5f, 12f); path.lineTo(8f, 18.5f); path.close()
                c.drawPath(path, p)
            }
            Icon.SKIP -> { // a triangle against a bar
                path.moveTo(18.5f, 5f); path.lineTo(18.5f, 19f)
                c.drawPath(path, p)
                path.reset()
                p.style = Paint.Style.FILL_AND_STROKE
                path.moveTo(5.5f, 6f); path.lineTo(13.5f, 12f); path.lineTo(5.5f, 18f); path.close()
                c.drawPath(path, p)
            }
            Icon.BACK -> {
                p.style = Paint.Style.FILL_AND_STROKE
                path.moveTo(16f, 5.5f); path.lineTo(5.5f, 12f); path.lineTo(16f, 18.5f); path.close()
                c.drawPath(path, p)
            }
            Icon.MAP -> { // stepping stones
                p.style = Paint.Style.FILL
                c.drawCircle(5f, 17.5f, 3.2f, p); c.drawCircle(12.5f, 12.5f, 3.2f, p); c.drawCircle(19f, 6f, 3.2f, p)
            }
            Icon.GIFT -> {
                c.drawRect(5f, 12f, 19f, 20.5f, p)
                c.drawRect(3.5f, 8f, 20.5f, 12f, p)
                path.moveTo(12f, 8f); path.lineTo(12f, 20.5f)
                path.moveTo(12f, 8f); path.lineTo(8f, 3.5f); path.moveTo(12f, 8f); path.lineTo(16f, 3.5f)
                c.drawPath(path, p)
            }
            Icon.SOUND_ON, Icon.SOUND_OFF -> {
                p.style = Paint.Style.FILL_AND_STROKE
                path.moveTo(3.5f, 10f); path.lineTo(6.5f, 10f); path.lineTo(11f, 6f); path.lineTo(11f, 18f)
                path.lineTo(6.5f, 14f); path.lineTo(3.5f, 14f); path.close()
                c.drawPath(path, p)
                p.style = Paint.Style.STROKE
                path.reset()
                if (icon == Icon.SOUND_ON) {
                    c.drawArc(9f, 7.5f, 17f, 16.5f, -55f, 110f, false, p)
                    c.drawArc(8f, 3.5f, 21.5f, 20.5f, -50f, 100f, false, p)
                } else {
                    path.moveTo(15.5f, 9f); path.lineTo(21.5f, 15f); path.moveTo(21.5f, 9f); path.lineTo(15.5f, 15f)
                    c.drawPath(path, p)
                }
            }
        }
        c.restore()
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** A round, thick-outlined button [sizeDp] across, showing either [icon] or its text. [says] is for screen readers. */
fun roundButton(c: Context, sizeDp: Int, says: String, icon: Icon? = null, onClick: () -> Unit) = Button(c).apply {
    contentDescription = says
    stateListAnimator = null // drop Material's elevation shadow
    minWidth = 0; minHeight = 0; minimumWidth = 0; minimumHeight = 0
    setPadding(0, 0, 0, 0)
    typeface = Fonts.display
    textSize = sizeDp * 0.42f
    setTextColor(Palette.INK)
    look(icon, sizeDp, Palette.SUN)
    setOnClickListener { onClick() }
}

fun Button.look(icon: Icon?, sizeDp: Int, fill: Int) {
    val disc = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
        setStroke(context.dp(4), Palette.INK)
    }
    background = if (icon == null) disc else LayerDrawable(arrayOf(disc, InsetDrawable(IconDrawable(icon), context.dp(sizeDp) / 4)))
}

/** Loads a picture at its own size; the files are drawn for the big screens and scaled when shown. */
fun Resources.picture(id: Int): Bitmap =
    BitmapFactory.decodeResource(this, id, BitmapFactory.Options().apply { inScaled = false })

fun View.showIf(on: Boolean) { visibility = if (on) View.VISIBLE else View.GONE }
