package io.github.realmrlogan.toybox.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View

private const val SPIN_MILLIS = 1100L

/**
 * A pale veil with a progress ring, shown over a game while it downloads and installs. The ring fills with the
 * download, and spins while there is nothing to measure: waiting to start, or Android installing.
 */
class ProgressVeil(context: Context) : View(context) {
    /** Told whether the game is busy each time that changes, and on the first [show]. */
    var onBusy: (Boolean) -> Unit = {}

    private var shown = false
    private var fraction: Float? = null
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB3FFFFFF.toInt() }
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.WHITE }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Fonts.display
        color = Palette.INK
        textAlign = Paint.Align.CENTER
    }

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    /** [next] is 0..1 while the game is busy, or null when it isn't. */
    fun show(next: Float?) {
        val changed = !shown || (next == null) != (fraction == null)
        shown = true
        fraction = next
        visibility = if (next == null) GONE else VISIBLE
        if (changed) onBusy(next != null)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val fraction = fraction ?: return
        val corner = context.dp(22).toFloat()
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), corner, corner, veil)

        val size = minOf(width, height).toFloat()
        val roomForLabel = size >= context.dp(72)
        val radius = size * if (roomForLabel) 0.33f else 0.3f
        val thick = size * 0.1f
        val cx = width / 2f
        val cy = height / 2f
        fun arc(color: Int, stroke: Float, from: Float, sweep: Float) {
            ring.color = color
            ring.strokeWidth = stroke
            canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, from, sweep, false, ring)
        }
        val percent = (fraction * 100).toInt()
        if (roomForLabel && percent in 1..99) canvas.drawCircle(cx, cy, radius, disc) // keeps the number readable over any icon
        arc(Palette.INK, thick + context.dp(4), 0f, 360f)
        arc(Palette.WHITE, thick, 0f, 360f)

        if (percent in 1..99) {
            arc(Palette.PINK, thick, -90f, fraction * 360f)
            if (roomForLabel) {
                label.textSize = size * 0.2f
                canvas.drawText("$percent%", cx, cy - (label.ascent() + label.descent()) / 2, label)
            }
        } else {
            val moving = ValueAnimator.areAnimatorsEnabled()
            val turn = if (moving) (SystemClock.uptimeMillis() % SPIN_MILLIS) * 360f / SPIN_MILLIS else 0f
            arc(Palette.PINK, thick, turn - 90f, 100f)
            if (moving) postInvalidateOnAnimation()
        }
    }
}

/** The veil for [pkg], kept in [veils]. Call [ProgressVeil.show] once it's set up. */
fun Context.progressVeil(pkg: String, veils: MutableMap<String, ProgressVeil>) = ProgressVeil(this).also { veils[pkg] = it }
