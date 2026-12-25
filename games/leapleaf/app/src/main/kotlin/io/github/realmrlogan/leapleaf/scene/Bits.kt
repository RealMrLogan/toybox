package io.github.realmrlogan.leapleaf.scene

import android.graphics.Canvas
import android.graphics.Paint
import io.github.realmrlogan.leapleaf.Fonts
import io.github.realmrlogan.leapleaf.Palette
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 140
private const val MOST_WORDS = 6

/** Snippets of paper that flutter down, and words that float up, in page units. All made once and used again; when they run out, the oldest goes. */
class Bits {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val turn = FloatArray(MOST); private val spin = FloatArray(MOST)
    private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 1f }; private val words = Array(MOST_WORDS) { "" }; private val wc = IntArray(MOST_WORDS)
    private var nextWord = 0
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val rim = Paint(word).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.BEVEL }

    fun clear() { left.fill(0f); wa.fill(1f) }

    fun burst(cx: Float, cy: Float, n: Int, speed: Float, c: Int, other: Int = c, big: Float = 0.2f, up: Float = 2f) {
        repeat(n) {
            val i = next; next = (next + 1) % MOST
            val a = random.nextFloat() * 6.283f; val v = speed * (0.3f + 0.7f * random.nextFloat())
            x[i] = cx; y[i] = cy; vx[i] = cos(a) * v; vy[i] = sin(a) * v + up; left[i] = 0.5f + 0.7f * random.nextFloat(); size[i] = big * (0.6f + 0.8f * random.nextFloat())
            colour[i] = if (random.nextBoolean()) c else other; turn[i] = random.nextFloat() * 360; spin[i] = 4f + 9f * random.nextFloat()
        }
    }
    /** Every colour there is. */
    fun party(cx: Float, cy: Float, n: Int, speed: Float) { for (i in 0 until n) burst(cx, cy, 1, speed, PARTY[i % PARTY.size], big = 0.26f, up = 5f) }
    fun say(cx: Float, cy: Float, s: String, c: Int) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; words[i] = s; wc[i] = c }

    fun step(dt: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] += -9f * dt; vx[i] -= vx[i] * 1.8f * dt; if (vy[i] < -2.6f) vy[i] = -2.6f; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) wa[i] += dt / 0.9f
    }

    fun draw(c: Canvas, l: Layout, camera: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) {
            val s = size[i] * l.unit; val f = cos(left[i] * spin[i]); p.color = colour[i]; if (f < 0f) p.color = Palette.CREAM; p.alpha = (255 * minOf(1f, left[i] * 4)).toInt()
            c.save(); c.translate(l.x(x[i]), l.y(y[i], camera)); c.rotate(turn[i]); c.drawRect(-s / 2, -s / 2 * abs(f), s / 2, s / 2 * abs(f), p); c.restore()
        }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) {
            val k = wa[i]; val s = l.unit * 0.8f * (if (k < 0.12f) k / 0.12f else 1f); val a = (255 * minOf(1f, (1 - k) * 3)).toInt()
            word.textSize = s; rim.textSize = s; rim.strokeWidth = s * 0.24f; word.color = wc[i]; word.alpha = a; rim.color = Palette.CREAM; rim.alpha = a
            val half = word.measureText(words[i]) / 2 + s * 0.15f; val px = l.x(wx[i]).coerceIn(l.x(0f) + half, maxOf(l.x(0f) + half, l.x(10f) - half)); val py = l.y(wy[i], camera) - k * l.unit * 1.3f
            c.drawText(words[i], px, py, rim); c.drawText(words[i], px, py, word)
        }
    }

    private companion object { val PARTY = intArrayOf(0xFFF2545B.toInt(), 0xFFFFC83D.toInt(), 0xFF4FA9E0.toInt(), 0xFF62C45B.toInt(), 0xFFB06CE0.toInt(), 0xFFFF8FB8.toInt()) }
}
