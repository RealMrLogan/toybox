package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.Path
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** A jagged line of electricity that changes its shape ten times a second: enough to crackle, too slow to strobe. */
class Volt {
    private val path = Path()
    private val glow = line(fade(BLUE, 0.4f), 0.34f); private val core = line(0xFFF2FBFF.toInt(), 0.11f)

    fun draw(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, time: Float, swing: Float = 0.5f) {
        val beat = floor(time * 10)
        val long = hypot(x1 - x0, y1 - y0).coerceAtLeast(0.01f)
        val steps = (long / 0.55f).toInt().coerceIn(3, 14)
        path.rewind(); path.moveTo(x0, y0)
        for (i in 1 until steps) {
            val t = i / steps.toFloat(); val off = sin(beat * 12.9f + i * 78.2f) * swing
            path.lineTo(x0 + (x1 - x0) * t - (y1 - y0) / long * off, y0 + (y1 - y0) * t + (x1 - x0) / long * off)
        }
        path.lineTo(x1, y1)
        c.drawPath(path, glow); c.drawPath(path, core)
    }

    companion object { const val BLUE = 0xFF8FD8FF.toInt() }
}
