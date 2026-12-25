package io.github.realmrlogan.moonmelt.scene

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.util.SparseArray
import io.github.realmrlogan.moonmelt.Fonts
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.fade
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 150
private const val MOST_RINGS = 12
private const val MOST_WORDS = 10

/** Short-lived light: sparks, rings and streak numbers, in jar units. Everything is made once and used again; when it runs out, the oldest goes. */
class Sparks(private val halo: Bitmap) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val left = FloatArray(MOST); private val whole = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val fall = FloatArray(MOST)
    private var next = 0
    private val rx = FloatArray(MOST_RINGS); private val ry = FloatArray(MOST_RINGS); private val rr = FloatArray(MOST_RINGS); private val ra = FloatArray(MOST_RINGS) { 1f }; private val rc = IntArray(MOST_RINGS)
    private var nextRing = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 1f }; private val wn = IntArray(MOST_WORDS)
    private var nextWord = 0

    private val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; blendMode = BlendMode.PLUS }
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.TEXT }
    private val wordEdge = Paint(word).apply { style = Paint.Style.STROKE; color = Palette.NIGHT; strokeJoin = Paint.Join.ROUND }
    private val at = RectF()

    fun clear() { left.fill(0f); ra.fill(1f); wa.fill(1f) }

    fun burst(cx: Float, cy: Float, r: Float, c: Int, n: Int, speed: Float, gravity: Float = -9f, big: Float = 0.32f) {
        repeat(n) {
            val i = next; next = (next + 1) % MOST
            val a = random.nextFloat() * 6.283f; val v = speed * (0.35f + 0.65f * random.nextFloat())
            x[i] = cx + cos(a) * r * 0.7f; y[i] = cy + sin(a) * r * 0.7f; vx[i] = cos(a) * v; vy[i] = sin(a) * v
            whole[i] = 0.4f + 0.5f * random.nextFloat(); left[i] = whole[i]; size[i] = big * (0.5f + 0.7f * random.nextFloat()); colour[i] = c; fall[i] = gravity
        }
    }

    fun ring(cx: Float, cy: Float, r: Float, c: Int) { val i = nextRing; nextRing = (nextRing + 1) % MOST_RINGS; rx[i] = cx; ry[i] = cy; rr[i] = r; ra[i] = 0f; rc[i] = c }
    fun streak(cx: Float, cy: Float, n: Int) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; wn[i] = n.coerceAtMost(TIMES.size - 1) }

    fun step(dt: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] += fall[i] * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
        for (i in 0 until MOST_RINGS) ra[i] = minOf(1f, ra[i] + dt / 0.5f)
        for (i in 0 until MOST_WORDS) wa[i] = minOf(1f, wa[i] + dt / 1.1f)
    }

    /** [up] is -1 where up is up, and 1 in a jar that's turned over. */
    fun draw(c: Canvas, unit: Float, up: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) {
            val k = left[i] / whole[i]; val r = size[i] * unit * (0.5f + 0.5f * k); val px = x[i] * unit; val py = y[i] * unit * up
            tint(colour[i], (255 * k).toInt())
            at.set(px - r, py - r, px + r, py + r); c.drawBitmap(halo, null, at, p)
        }
        for (i in 0 until MOST_RINGS) if (ra[i] < 1f) {
            val k = ra[i]; ring.color = rc[i].fade((200 * (1 - k)).toInt()); ring.strokeWidth = unit * 0.22f * (1 - k)
            c.drawCircle(rx[i] * unit, ry[i] * unit * up, rr[i] * unit * (1f + 1.1f * (1 - (1 - k) * (1 - k))), ring)
        }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) {
            val k = wa[i]; val s = unit * (0.95f + 0.12f * minOf(wn[i], 8)) * (if (k < 0.12f) k / 0.12f else 1f); val a = (255 * minOf(1f, (1 - k) * 3)).toInt()
            word.textSize = s; wordEdge.textSize = s; wordEdge.strokeWidth = s * 0.22f; word.alpha = a; wordEdge.alpha = a
            val px = wx[i] * unit; val py = wy[i] * unit * up - k * unit * 1.2f
            c.drawText(TIMES[wn[i]], px, py, wordEdge); c.drawText(TIMES[wn[i]], px, py, word)
        }
    }

    private val filters = SparseArray<ColorFilter>()
    /** One filter for each colour, made the first time it's seen. */
    private fun tint(c: Int, alpha: Int) { p.colorFilter = filters[c] ?: PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN).also { filters.put(c, it) }; p.alpha = alpha }

    private companion object { val TIMES = Array(31) { "×$it" } }
}
