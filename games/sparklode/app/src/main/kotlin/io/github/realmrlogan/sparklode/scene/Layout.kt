package io.github.realmrlogan.sparklode.scene

import android.graphics.RectF
import io.github.realmrlogan.sparklode.play.SIDE

/** Where things go on a screen of this size: the wall in the middle, what's asked for beside or above it, and Mudge opposite. */
class Layout(val w: Int, val h: Int, dp: Float, left: Float, right: Float) {
    val upright = h > w
    private val inner = w - left - right
    private val edge = (if (upright) inner * 0.022f else h * 0.035f)
    /** A cell's width. */
    val cell = (if (upright) minOf(inner - 2 * edge, h * 0.62f) else minOf(h - 2 * edge, inner - 2 * SIDES * dp)) / SIDE
    val x = left + (inner - cell * SIDE) / 2
    val y = if (upright) h * 0.5f - cell * SIDE / 2 + h * 0.015f else (h - cell * SIDE) / 2
    val right0 = x + cell * SIDE
    val foot = y + cell * SIDE
    val panel = RectF(); val mudge = RectF(); val bubble = RectF(); val gauge = RectF()
    /** The size of words. */
    val unit: Float

    init {
        if (upright) {
            val gap = edge
            unit = minOf(w / 12.5f, y / 7.2f)
            panel.set(left + gap, y - edge * 1.7f - unit * 4.6f, w - right - gap, y - edge * 1.7f)
            if (panel.top < 66 * dp) panel.right -= 58 * dp // the pause button is there
            val room = h - foot - edge * 2.2f; val tall = minOf(room, w * 0.42f)
            mudge.set(w - right - gap - tall * RATIO, h - tall - edge * 0.4f, w - right - gap, h - edge * 0.4f)
            bubble.set(left + gap, foot + edge * 2f, mudge.left - gap, h - gap)
        } else {
            val room = x - left; val gap = minOf(room * 0.08f, 18 * dp)
            unit = minOf(room / 7.4f, h / 14.5f)
            panel.set(left + gap, y, x - gap * 1.6f, y + unit * 9.6f)
            val wide = room - 2.4f * gap; val tall = minOf(wide / RATIO, h * 0.44f)
            val cx = (right0 + w - right) / 2 + gap * 0.3f
            mudge.set(cx - tall * RATIO / 2, h - tall - h * 0.075f, cx + tall * RATIO / 2, h - h * 0.075f)
            bubble.set(right0 + gap * 1.6f, y + 74 * dp, w - right - gap * 0.6f, mudge.top - gap * 0.3f)
        }
        val g = mudge.width() * 0.44f
        gauge.set(mudge.centerX() - g, mudge.bottom - mudge.height() * 0.035f, mudge.centerX() + g, mudge.bottom + mudge.height() * 0.035f)
        if (upright) { gauge.offset(0f, -mudge.height() * 0.03f) }
    }

    /** The cell at a point, or -1. */
    fun cellAt(px: Float, py: Float): Int { val cx = Math.floor(((px - x) / cell).toDouble()).toInt(); val cy = Math.floor(((py - y) / cell).toDouble()).toInt(); return if (cx in 0 until SIDE && cy in 0 until SIDE) cy * SIDE + cx else -1 }
    fun midX(i: Int) = x + (i % SIDE + 0.5f) * cell
    fun midY(i: Int) = y + (i / SIDE + 0.5f) * cell

    companion object {
        /** Mudge's width to his height. */
        const val RATIO = 460f / 520f
        /** What is kept free on either side of the wall, in dp. */
        private const val SIDES = 118f
    }
}
