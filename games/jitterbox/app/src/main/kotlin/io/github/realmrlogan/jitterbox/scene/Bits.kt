package io.github.realmrlogan.jitterbox.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 64

/** What a bit is. The same order as in SkipArt. */
enum class Bit { SQUARE, TRIANGLE, NOTE, RAY }

/** Everything small and short-lived, in a fixed number of places. When they are full, the oldest goes. In blocks, so that it moves along with the course. */
class Bits {
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST); private val size = FloatArray(MOST)
    private val turn = FloatArray(MOST); private val spin = FloatArray(MOST); private val left = FloatArray(MOST); private val life = FloatArray(MOST); private val kind = IntArray(MOST); private val colour = IntArray(MOST)
    private var next = 0; private val r = Random(5); private val p = Paint(Paint.FILTER_BITMAP_FLAG)

    fun clear() = left.fill(0f)

    fun add(b: Bit, colour: Int, x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float = 1f) {
        val i = next; next = (next + 1) % MOST
        this.x[i] = x; this.y[i] = y; this.vx[i] = vx; this.vy[i] = vy; this.size[i] = size; this.colour[i] = colour
        turn[i] = if (b == Bit.NOTE) 0f else r.nextFloat() * 360; spin[i] = if (b == Bit.NOTE || b == Bit.RAY) 0f else (r.nextFloat() - .5f) * 700
        this.life[i] = life; left[i] = life; kind[i] = b.ordinal
    }

    /** [n] of them, flying apart. */
    fun burst(b: Bit, colour: Int, n: Int, x: Float, y: Float, speed: Float, life: Float) {
        for (i in 0 until n) { val a = (i + r.nextFloat()) / n * 6.283f; val v = speed * (.5f + r.nextFloat() * .7f); add(b, colour, x, y, cos(a) * v, sin(a) * v + speed * .35f, life * (.7f + r.nextFloat() * .5f), .7f + r.nextFloat() * .8f) }
    }

    fun step(dt: Float) { for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (kind[i] < Bit.NOTE.ordinal) vy[i] -= 26f * dt; turn[i] += spin[i] * dt } }

    fun draw(c: Canvas, art: Array<Bitmap>, view: View) {
        for (k in art.indices) for (i in 0 until MOST) if (left[i] > 0f && kind[i] == k) {
            val b = art[k]; val t = left[i] / life[i]; val s = size[i] * if (k == Bit.RAY.ordinal) 1.5f - t else 1f
            p.color = colour[i]; p.alpha = (min(1f, t * 2.2f) * 255).toInt()
            c.save(); c.translate(view.x(x[i]), view.y(y[i])); c.rotate(turn[i]); c.scale(s, s); c.drawBitmap(b, -b.width / 2f, -b.height / 2f, p); c.restore()
        }
    }
}
