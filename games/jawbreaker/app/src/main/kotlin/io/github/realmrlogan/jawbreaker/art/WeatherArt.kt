package io.github.realmrlogan.jawbreaker.art

import android.graphics.Canvas
import android.graphics.RadialGradient
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.run.Theme
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.abs
import kotlin.math.sin

private const val FLAKES = 70
private const val DROPS = 60
private const val STREAKS = 16

/** Snow, rain, gusts and darkness, painted over the world in pixels. */
class WeatherArt(private val track: Track, private val w: Float, private val h: Float) {
    private val flake = solid(0xE6F6FCFF.toInt())
    private val drop = line(0x558FB4E0, h * 0.0028f)
    private val streak = line(0xFFF6FCFF.toInt(), h * 0.006f)
    private val night = shaded().apply {
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(0x000A0818, 0x000A0818, 0xB40A0818.toInt(), 0xDC0A0818.toInt()), floatArrayOf(0f, 0.34f, 0.72f, 1f), Shader.TileMode.CLAMP)
    }

    private fun wrap(v: Float, size: Float) = ((v % size) + size) % size

    /** The dark, with the player's lamp at [x], [y]. It never hides the warnings on the buttons and gauges. */
    fun dark(c: Canvas, x: Float, y: Float) {
        if (!track.dark) return
        val r = h * 0.95f
        c.save(); c.translate(x + r * 0.22f, y); c.scale(r * 1.25f, r)
        c.drawRect(-9f, -9f, 9f, 9f, night)
        c.restore()
    }

    /** [scroll] is how far the camera has moved, in pixels, and [gust] how hard the wind blows. */
    fun draw(c: Canvas, scroll: Float, gust: Float, time: Float) {
        when (track.theme) {
            Theme.ICE -> for (i in 0 until FLAKES) {
                val near = 0.5f + (i % 5) * 0.16f
                val x = wrap(i * 137.5f * h / 400 - scroll * 0.5f * near + sin(time * 1.3f + i) * h * 0.02f + drift * near, w)
                c.drawCircle(x, wrap(i * 91.7f * h / 400 + time * h * 0.16f * near, h), h * 0.0045f * near + 0.5f, flake)
            }
            Theme.POWER -> for (i in 0 until DROPS) {
                val x = wrap(i * 151.3f * h / 400 - scroll * 0.6f - time * h * 0.25f, w); val y = wrap(i * 83.9f * h / 400 + time * h * 1.5f, h)
                c.drawLine(x, y, x - h * 0.012f, y + h * 0.06f, drop)
            }
            else -> {}
        }
        if (abs(gust) < 0.05f) return
        streak.alpha = (170 * abs(gust)).toInt()
        for (i in 0 until STREAKS) {
            val y = h * (0.12f + 0.66f * wrap(i * 0.381f, 1f)); val x = wrap(i * 173f * h / 400 + drift * 3, w * 1.3f) - w * 0.15f
            c.drawLine(x, y, x + h * (0.12f + 0.05f * (i % 3)), y, streak)
        }
    }
    private var drift = 0f

    fun advance(dt: Float, gust: Float) { drift += gust * h * 1.2f * dt }
}
