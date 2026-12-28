package io.github.realmrlogan.skiddlefrost.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.skiddlefrost.Fonts
import io.github.realmrlogan.skiddlefrost.Palette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 110
private const val MOST_WORDS = 4

/** Flakes, sparks and drops, and words that float up, in units of the window. All made once and used again; when they run out, the oldest goes. */
class Bits(private val pictures: Array<Bitmap>) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST); private val fall = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val kind = IntArray(MOST); private val turn = FloatArray(MOST)
    private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 1f }; private val words = Array(MOST_WORDS) { "" }; private val wc = IntArray(MOST_WORDS)
    private var nextWord = 0
    private val paints = Array(TINTS.size) { Paint(Paint.FILTER_BITMAP_FLAG).apply { if (TINTS[it] != 0) colorFilter = PorterDuffColorFilter(TINTS[it], PorterDuff.Mode.SRC_IN) } }
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val rim = Paint(word).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.WHITE }
    private val at = RectF()

    fun clear() { left.fill(0f); wa.fill(1f) }

    private fun add(cx: Float, cy: Float, sx: Float, sy: Float, down: Float, k: Int, big: Float, life: Float) { val i = next; next = (next + 1) % MOST; x[i] = cx; y[i] = cy; vx[i] = sx; vy[i] = sy; fall[i] = down; kind[i] = k; size[i] = big; left[i] = life; turn[i] = random.nextFloat() * 360 }

    fun burst(cx: Float, cy: Float, n: Int, speed: Float, k: Int, big: Float = 0.6f, along: Float = 0f) {
        repeat(n) { val a = random.nextFloat() * 6.283f; val v = speed * (0.3f + 0.7f * random.nextFloat()); add(cx, cy, cos(a) * v + along, sin(a) * v - 2f, 9f, k, big * (0.5f + 0.8f * random.nextFloat()), 0.4f + 0.5f * random.nextFloat()) }
    }
    /** Snow off the runners. */
    fun spray(cx: Float, cy: Float, sx: Float, k: Int) = add(cx, cy, sx * (0.1f + 0.3f * random.nextFloat()), -1f - 3.5f * random.nextFloat(), 11f, k, 0.22f + 0.24f * random.nextFloat(), 0.25f + 0.25f * random.nextFloat())
    /** Water that runs down from a line that was just drawn. */
    fun drip(cx: Float, cy: Float) = add(cx, cy, 0f, 0.6f + random.nextFloat(), 1.2f, DROP, 0.24f + 0.16f * random.nextFloat(), 0.9f + 0.7f * random.nextFloat())
    fun say(cx: Float, cy: Float, s: String, c: Int) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; words[i] = s; wc[i] = c }
    fun chance(k: Float) = random.nextFloat() < k

    fun step(dt: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] += fall[i] * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) wa[i] += dt * 0.9f
    }

    /** One picture after the other, so that the chip draws all of a kind together. */
    fun draw(c: Canvas, s: Scene) {
        val u = s.unit
        for (k in TINTS.indices) { val p = paints[k]; val b = pictures[k]
            for (i in 0 until MOST) if (kind[i] == k && left[i] > 0f) {
                val r = size[i] * u * min(1f, left[i] * 5); val px = s.sx(x[i]); val py = s.sy(y[i]); val tall = r * b.height / b.width; at.set(px - r, py - tall, px + r, py + tall)
                if (k == DROP) c.drawBitmap(b, null, at, p) else { c.save(); c.rotate(turn[i], px, py); c.drawBitmap(b, null, at, p); c.restore() }
            }
        }
    }

    fun drawWords(c: Canvas, s: Scene) {
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) {
            val k = wa[i]; val z = s.dp * 30 * (if (k < 0.12f) 0.4f + 0.6f * k / 0.12f else 1f); val a = (255 * min(1f, (1 - k) * 3)).toInt()
            word.textSize = z; rim.textSize = z; rim.strokeWidth = z * 0.26f; word.color = wc[i]; word.alpha = a; rim.alpha = a
            val half = word.measureText(words[i]) / 2 + z * 0.2f; val l = s.glassLeft + half; val r = s.glassRight - half; val px = s.sx(wx[i]).coerceIn(l, maxOf(l, r)); val py = (s.sy(wy[i]) - k * 46 * s.dp).coerceIn(s.glassTop + z * 1.3f, s.glassBottom - z)
            c.drawText(words[i], px, py, rim); c.drawText(words[i], px, py, word)
        }
    }

    companion object {
        const val SNOW = 0; const val GOLD = 1; const val PINK = 2; const val DROP = 3; const val BLUE = 4
        private val TINTS = intArrayOf(0, 0xFFFFC238.toInt(), 0xFFFF6DB2.toInt(), 0, 0xFF3F86DA.toInt())
    }
}
