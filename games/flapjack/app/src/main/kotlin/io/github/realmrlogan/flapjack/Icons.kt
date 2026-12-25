package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.Button
import io.github.realmrlogan.gamekit.dp

/** Small drawn icons for buttons, so non-readers can tell actions apart. */
enum class Icon { BACK, PLAY, COIN, LOCK, MENU }

/** A [size]px square icon in [color]; draws inside its bounds, allocates nothing in draw(). */
class IconDrawable(private val icon: Icon, private val color: Int, private val size: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    init { setBounds(0, 0, size, size) }

    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size

    override fun draw(c: Canvas) {
        val b = bounds
        val u = b.width() / 24f // icon grid is 24×24, like the design's SVGs
        val x = b.left.toFloat()
        val y = b.top.toFloat()
        p.color = color
        p.strokeWidth = 2.8f * u
        when (icon) {
            Icon.BACK -> {
                p.style = Paint.Style.STROKE
                path.reset()
                path.moveTo(x + 15 * u, y + 5 * u)
                path.lineTo(x + 8 * u, y + 12 * u)
                path.lineTo(x + 15 * u, y + 19 * u)
                c.drawPath(path, p)
            }
            Icon.PLAY -> {
                p.style = Paint.Style.FILL
                path.reset()
                path.moveTo(x + 7 * u, y + 4.5f * u)
                path.lineTo(x + 20 * u, y + 12 * u)
                path.lineTo(x + 7 * u, y + 19.5f * u)
                path.close()
                c.drawPath(path, p)
            }
            Icon.COIN -> {
                p.style = Paint.Style.FILL
                drawCoin(c, x + 12 * u, y + 12 * u, 10 * u, GOLD_COIN, p)
            }
            Icon.LOCK -> {
                p.style = Paint.Style.STROKE
                c.drawRoundRect(x + 5 * u, y + 11 * u, x + 19 * u, y + 21 * u, 2 * u, 2 * u, p)
                path.reset()
                path.moveTo(x + 8 * u, y + 11 * u)
                path.lineTo(x + 8 * u, y + 8 * u)
                path.arcTo(x + 8 * u, y + 4 * u, x + 16 * u, y + 12 * u, 180f, 180f, false)
                path.lineTo(x + 16 * u, y + 11 * u)
                c.drawPath(path, p)
            }
            Icon.MENU -> {
                p.style = Paint.Style.STROKE
                for (row in 0..2) c.drawLine(x + 4 * u, y + (7 + 5 * row) * u, x + 20 * u, y + (7 + 5 * row) * u, p)
            }
        }
        p.style = Paint.Style.FILL
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/**
 * Puts [icon] before the button's text (or alone, when the text is empty), tinted [color]
 * (default: the text colour). Call after [pill], which sets the text colour.
 */
fun Button.leadingIcon(icon: Icon?, sizeDp: Int = 24, color: Int = currentTextColor) {
    (getTag(R.id.icon_listener) as? View.OnLayoutChangeListener)?.let { removeOnLayoutChangeListener(it) }
    setTag(R.id.icon_text, null)
    if (icon == null) { // remove the icon, e.g. a button that goes from "Buy" to "Wearing"
        setCompoundDrawablesRelative(null, null, null, null)
        setTag(R.id.icon_listener, null)
        return
    }
    val size = context.dp(sizeDp)
    setCompoundDrawablesRelative(IconDrawable(icon, color, size), null, null, null)
    compoundDrawablePadding = if (text.isEmpty()) 0 else context.dp(8)
    // Android draws a start drawable at the padding edge, not beside centred text: pad both sides
    // so icon + gap + text sit centred as one group. Re-run when the width or text changes.
    val listener = View.OnLayoutChangeListener { v, l, _, r, _, ol, _, or, _ ->
        if (r - l == or - ol && v.getTag(R.id.icon_text) == text.toString()) return@OnLayoutChangeListener
        v.setTag(R.id.icon_text, text.toString())
        val group = size + compoundDrawablePadding + paint.measureText(text.toString()).toInt()
        val side = ((r - l - group) / 2).coerceAtLeast(context.dp(8))
        v.post { setPaddingRelative(side, paddingTop, side, paddingBottom) }
    }
    setTag(R.id.icon_listener, listener)
    addOnLayoutChangeListener(listener)
    requestLayout()
}
