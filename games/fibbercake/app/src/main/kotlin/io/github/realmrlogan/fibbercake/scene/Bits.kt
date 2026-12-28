package io.github.realmrlogan.fibbercake.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 110
private const val TONES = 4

/** Crumbs, and hearts that rise. A fixed number of each: the oldest makes way. */
class Bits(private val dp: Float) {
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST); private val life = FloatArray(MOST); private val tone = IntArray(MOST); private val floor = FloatArray(MOST)
    private var next = 0
    private val spots = FloatArray(MOST * 2)
    private val tones = IntArray(TONES)
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val hx = FloatArray(10); private val hy = FloatArray(10); private val hl = FloatArray(10); private var heart = 0
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)

    fun clear() { life.fill(0f); hl.fill(0f) }
    fun colours(of: IntArray) { for (i in 0 until TONES) tones[i] = of[i % of.size] }

    fun crumb(px: Float, py: Float, n: Int, speed: Float) = repeat(n) {
        val i = next; next = (next + 1) % MOST; val a = Random.nextFloat() * 6.283f; val v = speed * dp * (.3f + Random.nextFloat())
        x[i] = px; y[i] = py; vx[i] = cos(a) * v; vy[i] = sin(a) * v - speed * dp * .7f; life[i] = .5f + Random.nextFloat() * .7f; tone[i] = Random.nextInt(TONES); floor[i] = py + (10 + Random.nextFloat() * 60) * dp
    }
    fun heart(px: Float, py: Float) { hx[heart] = px; hy[heart] = py; hl[heart] = 1.3f; heart = (heart + 1) % hx.size }

    fun step(dt: Float) {
        for (i in 0 until MOST) if (life[i] > 0) { life[i] -= dt; vy[i] += 900 * dp * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (y[i] > floor[i] && vy[i] > 0) { y[i] = floor[i]; vx[i] *= .5f; vy[i] = -vy[i] * .25f } }
        for (i in hx.indices) if (hl[i] > 0) { hl[i] -= dt; hy[i] -= 70 * dp * dt }
    }

    fun draw(c: Canvas, picture: Bitmap?) {
        for (t in 0 until TONES) { var n = 0; for (i in 0 until MOST) if (life[i] > 0 && tone[i] == t) { spots[n++] = x[i]; spots[n++] = y[i] }; if (n > 0) { pen.color = tones[t]; pen.strokeWidth = (4.5f + t * 1.2f) * dp; c.drawPoints(spots, 0, n, pen) } }
        if (picture != null) for (i in hx.indices) if (hl[i] > 0) { pic.alpha = (hl[i] * 300).toInt().coerceIn(0, 255); c.drawBitmap(picture, hx[i] - picture.width / 2 + sin(hl[i] * 7 + i) * 8 * dp, hy[i] - picture.height / 2, pic) }
    }
}
