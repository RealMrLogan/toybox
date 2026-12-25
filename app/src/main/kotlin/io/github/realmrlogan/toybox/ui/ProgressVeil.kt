package io.github.realmrlogan.toybox.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View

private const val SPIN_MILLIS = 1100L

/**
 * A dark veil with a progress ring, shown over a game's icon while it downloads and installs. The ring fills with the
 * download, and spins while there is nothing to measure: waiting to start, or Android installing.
 */
class ProgressVeil(context: Context) : View(context) {
    /** Told whether the game is busy each time that changes, and on the first [show]. */
    var onBusy: (Boolean) -> Unit = {}

    private var shown = false
    private var fraction: Float? = null
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x9917131F.toInt() }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Fonts.bold
        color = Palette.TEXT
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
        val size = minOf(width, height).toFloat()
        val corner = size * ICON_CORNER
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), corner, corner, veil)

        val roomForLabel = size >= context.dp(72)
        val radius = size * 0.3f
        val cx = width / 2f
        val cy = height / 2f
        ring.strokeWidth = size * 0.07f
        fun arc(color: Int, from: Float, sweep: Float) {
            ring.color = color
            canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, from, sweep, false, ring)
        }
        arc(0x40FFFFFF, 0f, 360f)

        val percent = (fraction * 100).toInt()
        if (percent in 1..99) {
            arc(Palette.ACCENT, -90f, fraction * 360f)
            if (roomForLabel) {
                label.textSize = size * 0.17f
                canvas.drawText("$percent%", cx, cy - (label.ascent() + label.descent()) / 2, label)
            }
        } else {
            val moving = ValueAnimator.areAnimatorsEnabled()
            val turn = if (moving) (SystemClock.uptimeMillis() % SPIN_MILLIS) * 360f / SPIN_MILLIS else 0f
            arc(Palette.ACCENT, turn - 90f, 90f)
            if (moving) postInvalidateOnAnimation()
        }
    }
}

/** The veils on a screen, by game, so progress can move without rebuilding the screen. A game can be shown twice. */
class Veils {
    private val all = mutableListOf<Pair<String, ProgressVeil>>()

    fun add(pkg: String, veil: ProgressVeil) { all += pkg to veil }
    fun clear() = all.clear()
    fun show(progress: Map<String, Float>) = all.forEach { (pkg, veil) -> veil.show(progress[pkg]) }
}
