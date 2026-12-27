package io.github.realmrlogan.fizzwhisker.scene

import android.graphics.Canvas
import android.graphics.LightingColorFilter
import android.graphics.Paint
import io.github.realmrlogan.fizzwhisker.Palette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 96
private const val MOST_WORDS = 4
private const val WORD_S = 0.75f

/** Foam, stars and scraps that fly about, and the big words, in the units of the run. All made once and used again; when they run out, the oldest goes. */
class Bits(private val art: Art) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST); private val weight = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val kind = IntArray(MOST); private val tint = IntArray(MOST); private val turn = FloatArray(MOST)
    private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { WORD_S }; private val wk = IntArray(MOST_WORDS)
    private var nextWord = 0
    private val paints = Array(TINTS.size) { Paint(Paint.FILTER_BITMAP_FLAG).apply { if (it > 0) colorFilter = LightingColorFilter(TINTS[it], 0) } }

    fun clear() { left.fill(0f); wa.fill(WORD_S) }

    fun one(k: Bit, cx: Float, cy: Float, sx: Float, sy: Float, big: Float, s: Float, tint: Int = 0, weight: Float = 0f) {
        val i = next; next = (next + 1) % MOST
        x[i] = cx; y[i] = cy; vx[i] = sx; vy[i] = sy; left[i] = s; size[i] = big; kind[i] = k.ordinal; this.tint[i] = tint; turn[i] = random.nextFloat() * 360; this.weight[i] = weight
    }

    /** [along] is how fast the whole burst goes with the captain. */
    fun burst(k: Bit, cx: Float, cy: Float, n: Int, speed: Float, tint: Int = 0, big: Float = 0.5f, along: Float = 0f, weight: Float = 14f) {
        repeat(n) { val a = random.nextFloat() * 6.283f; val v = speed * (0.35f + 0.65f * random.nextFloat()); one(k, cx, cy, cos(a) * v + along, sin(a) * v + 2f, big * (0.6f + 0.8f * random.nextFloat()), 0.4f + 0.4f * random.nextFloat(), tint, weight) }
    }
    fun say(w: Word, cx: Float, cy: Float) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; wk[i] = w.ordinal }

    /** Words go along with the captain at [along] units a second, so that there's time to read them. */
    fun step(dt: Float, along: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] -= weight[i] * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (y[i] < 0.08f && vy[i] < 0f) { y[i] = 0.08f; vy[i] *= -0.25f; vx[i] *= 0.8f } }
        for (i in 0 until MOST_WORDS) if (wa[i] < WORD_S) { wa[i] += dt; wx[i] += along * dt; wy[i] += dt * 0.5f }
    }

    /** One sort after another, as the same picture again costs next to nothing. */
    fun draw(c: Canvas, s: Scene) {
        for (k in art.bits.indices) { val b = art.bits[k]
            for (i in 0 until MOST) if (left[i] > 0f && kind[i] == k) { val z = size[i] * min(1f, left[i] * 5); s.put(c, b, s.sx(x[i]), s.sy(y[i]), z * s.unit, z * s.unit * b.height / b.width, turn[i], paints[tint[i]]) } }
    }

    fun drawWords(c: Canvas, s: Scene) {
        for (i in 0 until MOST_WORDS) if (wa[i] < WORD_S) {
            val a = wa[i]; val k = if (a < 0.10f) 0.3f + a * 8.5f else if (a < 0.18f) 1.15f - (a - 0.10f) * 1.9f else if (a > WORD_S - 0.12f) (WORD_S - a) / 0.12f else 1f
            val b = art.words[wk[i]]; val w = b.width / PIXELS * s.unit * 0.78f * k; val h = w * b.height / b.width
            s.put(c, b, s.sx(wx[i]).coerceIn(w / 2, maxOf(w / 2, s.w - w / 2)), s.sy(wy[i].coerceIn(0.9f, 7.4f)), w, h, 0f)
        }
    }

    companion object {
        /** Plain, then one for each jet, then the rainbow, then steel, pink and paper. */
        private val TINTS = intArrayOf(-1) + Palette.DRINKS + Palette.RAINBOW + intArrayOf(0xFFAEB9CF.toInt(), Palette.PINK, Palette.YELLOW)
        const val JETS = 1; val RAINBOW = JETS + Palette.DRINKS.size; val STEEL = RAINBOW + Palette.RAINBOW.size; val PINK = STEEL + 1; val YELLOW = PINK + 1
    }
}
