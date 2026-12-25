package io.github.realmrlogan.dangledusk.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.dangledusk.Fonts
import io.github.realmrlogan.dangledusk.Palette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 90
private const val MOST_WORDS = 4

/** Scraps of dyed skin that fly about, and words that float up. All made once and used again; when they run out, the oldest goes. */
class Bits(private val scrap: Bitmap) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val turn = FloatArray(MOST); private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 1f }; private val words = Array(MOST_WORDS) { "" }; private var nextWord = 0
    /** One for each dye, then the light, dust, and wind. */
    private val paints = Array(Palette.DYES.size + 2) { Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(if (it < Palette.DYES.size) Palette.DYES[it] else if (it == LIGHT) 0xFFFFE27A.toInt() else 0xFFFFFFFF.toInt(), PorterDuff.Mode.SRC_IN) } }
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER; color = Palette.CREAM }
    private val rim = Paint(word).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; color = Palette.INK }
    private val at = RectF()

    fun clear() { left.fill(0f); wa.fill(1f) }

    /** [c] is a place in the dyes, [LIGHT], [WIND], or -1 for all the dyes. ([ax], [ay]) is added to how fast each goes. */
    fun burst(cx: Float, cy: Float, n: Int, speed: Float, c: Int, big: Float = 0.3f, ax: Float = 0f, ay: Float = 2f) = repeat(n) {
        val i = next; next = (next + 1) % MOST; val a = random.nextFloat() * 6.283f; val v = speed * (0.3f + 0.7f * random.nextFloat())
        x[i] = cx; y[i] = cy; vx[i] = cos(a) * v + ax; vy[i] = sin(a) * v + ay; left[i] = 0.45f + 0.6f * random.nextFloat(); size[i] = big * (0.5f + 0.9f * random.nextFloat()); colour[i] = if (c < 0) random.nextInt(Palette.DYES.size) else c; turn[i] = random.nextFloat() * 360
    }
    fun say(cx: Float, cy: Float, s: String) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = 0f; words[i] = s }

    fun step(dt: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; if (colour[i] != WIND) vy[i] -= 9f * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; turn[i] += 200 * dt }
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) wa[i] += dt * 0.8f
    }

    fun draw(c: Canvas, s: Painter) {
        for (i in 0 until MOST) if (left[i] > 0f) {
            val r = size[i] * s.unit * 0.7f * min(1f, left[i] * 5); val px = s.sx(x[i]); val py = s.sy(y[i]); val p = paints[colour[i]]; p.alpha = ((if (colour[i] == WIND) 110 else 235) * min(1f, left[i] * 4)).toInt()
            c.save(); c.rotate(turn[i], px, py); at.set(px - r, py - r, px + r, py + r); c.drawBitmap(scrap, null, at, p); c.restore()
        }
    }
    fun drawWords(c: Canvas, s: Painter) {
        for (i in 0 until MOST_WORDS) if (wa[i] < 1f) {
            val k = wa[i]; val z = s.dp * 30 * (if (k < 0.12f) 0.4f + 0.6f * k / 0.12f else 1f); val a = (255 * min(1f, (1 - k) * 3)).toInt()
            word.textSize = z; rim.textSize = z; rim.strokeWidth = z * 0.26f; word.alpha = a; rim.alpha = a
            val half = word.measureText(words[i]) / 2 + z * 0.2f; val px = s.sx(wx[i]).coerceIn(half, maxOf(half, s.w - half)); val py = (s.sy(wy[i]) - k * 40 * s.dp).coerceIn(z * 1.2f, maxOf(z * 1.2f, s.h - z))
            c.drawText(words[i], px, py, rim); c.drawText(words[i], px, py, word)
        }
    }
    companion object { val LIGHT = Palette.DYES.size; val WIND = LIGHT + 1 }
}
