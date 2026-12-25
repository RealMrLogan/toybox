package io.github.realmrlogan.dabblewing.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.dabblewing.Fonts
import io.github.realmrlogan.dabblewing.Palette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 90
private const val MOST_WORDS = 5

/** Splashes of paint, and words that float up, in units of the hills. All made once and used again; when they run out, the oldest goes. */
class Bits(private val splats: Array<Bitmap>) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val turn = FloatArray(MOST)
    private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 1f }; private val words = Array(MOST_WORDS) { "" }; private val wc = IntArray(MOST_WORDS)
    private var nextWord = 0
    /** One for each paint in the box, then grey and white. */
    private val paints = Array(COLOURS.size) { Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(COLOURS[it], PorterDuff.Mode.SRC_IN) } }
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val rim = Paint(word).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val at = RectF()

    fun clear() { left.fill(0f); wa.fill(1f) }

    /** [c] is a place in the box of paints, or -1 for all of them. */
    fun burst(cx: Float, cy: Float, n: Int, speed: Float, c: Int, big: Float = 0.7f, up: Float = 3f, along: Float = 0f) {
        repeat(n) {
            val i = next; next = (next + 1) % MOST; val a = random.nextFloat() * 6.283f; val v = speed * (0.3f + 0.7f * random.nextFloat())
            x[i] = cx; y[i] = cy; vx[i] = cos(a) * v + along; vy[i] = sin(a) * v + up; left[i] = 0.45f + 0.5f * random.nextFloat(); size[i] = big * (0.5f + 0.9f * random.nextFloat()); colour[i] = if (c < 0) random.nextInt(6) else c; turn[i] = random.nextFloat() * 360
        }
    }
    fun say(cx: Float, cy: Float, s: String, c: Int) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; words[i] = s; wc[i] = c }

    /** Words go along with the picture at [along] units a second, so there's time to read them. */
    fun step(dt: Float, along: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vy[i] -= 20f * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) { wa[i] += dt; wx[i] += along * dt }
    }

    fun draw(c: Canvas, s: Scene) {
        val u = s.unit
        for (i in 0 until MOST) if (left[i] > 0f) {
            val r = size[i] * u * 0.5f * min(1f, left[i] * 5); val px = s.sx(x[i]); val py = s.sy(y[i]); val p = paints[colour[i]]; p.alpha = (225 * min(1f, left[i] * 4)).toInt()
            c.save(); c.rotate(turn[i], px, py); at.set(px - r, py - r, px + r, py + r); c.drawBitmap(splats[i and 3], null, at, p); c.restore()
        }
    }

    fun drawWords(c: Canvas, s: Scene) {
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) {
            val k = wa[i]; val z = s.dp * 30 * (if (k < 0.12f) 0.4f + 0.6f * k / 0.12f else 1f); val a = (255 * min(1f, (1 - k) * 3)).toInt()
            word.textSize = z; rim.textSize = z; rim.strokeWidth = z * 0.24f; word.color = wc[i]; word.alpha = a; rim.color = Palette.PAPER; rim.alpha = a
            val half = word.measureText(words[i]) / 2 + z * 0.2f; val px = s.sx(wx[i]).coerceIn(half, maxOf(half, s.w - half)); val py = (s.sy(wy[i]) - k * 46 * s.dp).coerceIn(z * 1.2f, maxOf(z * 1.2f, s.h - z))
            c.drawText(words[i], px, py, rim); c.drawText(words[i], px, py, word)
        }
    }

    companion object {
        const val GREY = 6; const val WHITE = 7
        private val COLOURS = Palette.BOX + intArrayOf(0xFF6C6A86.toInt(), 0xFFF4F8FB.toInt())
    }
}
