package io.github.realmrlogan.sparklode.scene

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.util.SparseArray
import io.github.realmrlogan.sparklode.Fonts
import io.github.realmrlogan.sparklode.Palette
import io.github.realmrlogan.sparklode.fade
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 170
private const val MOST_LIGHTS = 40
private const val MOST_NUMBERS = 10
private const val MOST_BOLTS = 24
private const val JOINTS = 7

/** Short-lived light: splinters, flashes, beams, bolts and numbers, in cells of the wall. All of it is made once and used again; when it runs out, the oldest goes. */
class Sparks(private val wall: Bitmap) {
    private val random = Random(5)
    // Splinters
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val left = FloatArray(MOST); private val whole = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val fall = FloatArray(MOST); private val bit = Array(MOST) { Bit.SHARD }
    private var next = 0
    // Flashes: a picture that grows and fades where it is
    private val lx = FloatArray(MOST_LIGHTS); private val ly = FloatArray(MOST_LIGHTS); private val lw = FloatArray(MOST_LIGHTS); private val lh = FloatArray(MOST_LIGHTS); private val la = FloatArray(MOST_LIGHTS) { 1f }; private val lt = FloatArray(MOST_LIGHTS) { 1f }
    private val lgw = FloatArray(MOST_LIGHTS); private val lgh = FloatArray(MOST_LIGHTS); private val lc = IntArray(MOST_LIGHTS); private val lb = Array(MOST_LIGHTS) { Bit.HALO }; private val turned = BooleanArray(MOST_LIGHTS)
    private var nextLight = 0
    // Points won
    private val nx = FloatArray(MOST_NUMBERS); private val ny = FloatArray(MOST_NUMBERS); private val na = FloatArray(MOST_NUMBERS) { 1f }; private val nn = IntArray(MOST_NUMBERS); private val nc = IntArray(MOST_NUMBERS)
    private var nextNumber = 0
    // Bolts from a prism
    private val bolts = FloatArray(MOST_BOLTS * JOINTS * 4); private val ba = FloatArray(MOST_BOLTS) { 1f }; private var nextBolt = 0; private val scaled = FloatArray(JOINTS * 4)

    private val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { blendMode = BlendMode.PLUS }
    private val solid = Paint(Paint.FILTER_BITMAP_FLAG)
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; blendMode = BlendMode.PLUS }
    private val at = RectF(); private val digits = CharArray(8)

    fun clear() { left.fill(0f); la.fill(1f); na.fill(1f); ba.fill(1f) }

    fun burst(cx: Float, cy: Float, c: Int, n: Int, speed: Float, b: Bit = Bit.SHARD, big: Float = 0.2f, gravity: Float = 14f, long: Float = 0.6f) {
        repeat(n) {
            val i = next; next = (next + 1) % MOST
            val a = random.nextFloat() * 6.283f; val v = speed * (0.35f + 0.65f * random.nextFloat())
            x[i] = cx + cos(a) * 0.2f; y[i] = cy + sin(a) * 0.2f; vx[i] = cos(a) * v; vy[i] = sin(a) * v - speed * 0.25f; bit[i] = b
            whole[i] = long * (0.6f + 0.6f * random.nextFloat()); left[i] = whole[i]; size[i] = big * (0.55f + 0.7f * random.nextFloat()); colour[i] = c; fall[i] = gravity
        }
    }

    /** From [w] by [h] cells, growing by [gw] and [gh] until it's gone after [long] seconds. [turn] stands it on end. */
    fun flash(cx: Float, cy: Float, b: Bit, c: Int, w: Float, h: Float, gw: Float, gh: Float, long: Float, turn: Boolean = false) {
        val i = nextLight; nextLight = (nextLight + 1) % MOST_LIGHTS
        lx[i] = cx; ly[i] = cy; lw[i] = w; lh[i] = h; lgw[i] = gw; lgh[i] = gh; la[i] = 0f; lt[i] = long; lc[i] = c; lb[i] = b; turned[i] = turn
    }

    fun points(cx: Float, cy: Float, n: Int, c: Int) { val i = nextNumber; nextNumber = (nextNumber + 1) % MOST_NUMBERS; nx[i] = cx; ny[i] = cy; na[i] = 0f; nn[i] = n; nc[i] = c }

    fun bolt(x0: Float, y0: Float, x1: Float, y1: Float) {
        val b = nextBolt; nextBolt = (nextBolt + 1) % MOST_BOLTS; ba[b] = 0f; var px = x0; var py = y0; val far = abs(x1 - x0) + abs(y1 - y0)
        for (j in 0 until JOINTS) {
            val k = (j + 1f) / JOINTS; val off = if (j == JOINTS - 1) 0f else (random.nextFloat() - 0.5f) * 0.16f * far; val qx = x0 + (x1 - x0) * k + off * sign(y1 - y0); val qy = y0 + (y1 - y0) * k + off * sign(x0 - x1); val o = (b * JOINTS + j) * 4
            bolts[o] = px; bolts[o + 1] = py; bolts[o + 2] = qx; bolts[o + 3] = qy; px = qx; py = qy
        }
    }
    private fun sign(v: Float) = if (v < 0) -1f else 1f

    fun step(dt: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] += fall[i] * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
        for (i in 0 until MOST_LIGHTS) if (la[i] < 1f) la[i] = min(1f, la[i] + dt / lt[i])
        for (i in 0 until MOST_NUMBERS) if (na[i] < 1f) na[i] = min(1f, na[i] + dt / 0.95f)
        for (i in 0 until MOST_BOLTS) if (ba[i] < 1f) ba[i] = min(1f, ba[i] + dt / 0.24f)
    }

    /** With the canvas moved to the wall's corner; [s] is a cell. */
    fun draw(c: Canvas, s: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) {
            val k = left[i] / whole[i]; val r = size[i] * s * (0.35f + 0.65f * k); val px = x[i] * s; val py = y[i] * s; val dust = bit[i] == Bit.DUST; val q = if (dust) solid else p
            tint(q, colour[i], (255 * min(1f, k * 1.8f)).toInt()); at.set(px - r, py - r, px + r, py + r); c.drawBitmap(wall, bit[i].from, at, q)
        }
        for (i in 0 until MOST_LIGHTS) if (la[i] < 1f) {
            val k = la[i]; val out = 1 - (1 - k) * (1 - k); val w = (lw[i] + lgw[i] * out) * s / 2; val h = (lh[i] + lgh[i] * out) * s / 2; val px = lx[i] * s; val py = ly[i] * s
            tint(p, lc[i], (235 * (1 - k)).toInt())
            if (turned[i]) { c.save(); c.rotate(90f, px, py) }
            at.set(px - w, py - h, px + w, py + h); c.drawBitmap(wall, lb[i].from, at, p)
            if (turned[i]) c.restore()
        }
        for (b in 0 until MOST_BOLTS) if (ba[b] < 1f) {
            for (j in scaled.indices) scaled[j] = bolts[b * JOINTS * 4 + j] * s
            val a = 1 - ba[b]; line.strokeWidth = s * 0.16f * a; line.color = BOLT.fade((150 * a).toInt()); c.drawLines(scaled, line); line.strokeWidth = s * 0.05f; line.color = Palette.TEXT.fade((255 * a).toInt()); c.drawLines(scaled, line)
        }
    }

    fun drawNumbers(c: Canvas, s: Float) {
        for (i in 0 until MOST_NUMBERS) if (na[i] < 1f) {
            val k = na[i]; var from = digits.size; var n = nn[i]; do { digits[--from] = '0' + n % 10; n /= 10 } while (n > 0 && from > 0)
            word.textSize = s * (0.44f + 0.05f * min(6, digits.size - from)) * (if (k < 0.12f) 0.6f + 0.5f * k / 0.12f else 1.1f - 0.1f * min(1f, (k - 0.12f) * 6)); val a = (255 * min(1f, (1 - k) * 3)).toInt(); val px = nx[i] * s; val py = ny[i] * s - k * s * 0.8f + s * 0.16f
            word.color = Palette.DARK.fade(a * 3 / 4); c.drawText(digits, from, digits.size - from, px + s * 0.03f, py + s * 0.045f, word)
            word.color = nc[i].fade(a); c.drawText(digits, from, digits.size - from, px, py, word)
        }
    }

    private val filters = SparseArray<ColorFilter>()
    /** One filter for each colour, made the first time it's seen. */
    private fun tint(q: Paint, c: Int, alpha: Int) { q.colorFilter = filters[c] ?: PorterDuffColorFilter(c, PorterDuff.Mode.MULTIPLY).also { filters.put(c, it) }; q.alpha = alpha }

    private companion object { const val BOLT = 0xFFB890FF.toInt() }
}
