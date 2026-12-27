package io.github.realmrlogan.warblewall.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.min
import kotlin.random.Random

private const val MOST = 60

/** What a bit is. The same order as in SongArt. */
enum class Bit { DROP, CHIP, LEAF, NOTE }

/** Everything small and short-lived, in a fixed number of places. When they are full, the oldest goes. */
class Bits {
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val turn = FloatArray(MOST); private val spin = FloatArray(MOST); private val left = FloatArray(MOST); private val life = FloatArray(MOST); private val kind = IntArray(MOST)
    private var next = 0; private val r = Random(5); private val p = Paint(Paint.FILTER_BITMAP_FLAG)

    fun clear() = left.fill(0f)

    fun add(b: Bit, x: Float, y: Float, vx: Float, vy: Float, life: Float) {
        val i = next; next = (next + 1) % MOST
        this.x[i] = x; this.y[i] = y; this.vx[i] = vx; this.vy[i] = vy; turn[i] = r.nextFloat() * 360; spin[i] = if (b == Bit.NOTE) 0f else (r.nextFloat() - .5f) * 500; if (b == Bit.NOTE) turn[i] = 0f
        this.life[i] = life; left[i] = life; kind[i] = b.ordinal
    }

    /** [n] of them flying apart from a tile [w] wide. */
    fun burst(b: Bit, n: Int, x: Float, y: Float, w: Float) { for (i in 0 until n) add(b, x + (r.nextFloat() - .5f) * w * .7f, y, (r.nextFloat() - .5f) * w * 4.2f, -w * (.8f + r.nextFloat() * 2.4f), .45f + r.nextFloat() * .3f) }

    fun step(dt: Float, unit: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (kind[i] != Bit.NOTE.ordinal) vy[i] += unit * 9f * dt; turn[i] += spin[i] * dt }
    }

    fun draw(c: Canvas, art: Array<Bitmap>) {
        for (k in art.indices) for (i in 0 until MOST) if (left[i] > 0f && kind[i] == k) {
            val b = art[k]; p.alpha = (min(1f, left[i] / life[i] * 2.5f) * 255).toInt()
            c.save(); c.translate(x[i], y[i]); c.rotate(turn[i]); c.drawBitmap(b, -b.width / 2f, -b.height / 2f, p); c.restore()
        }
    }
}
