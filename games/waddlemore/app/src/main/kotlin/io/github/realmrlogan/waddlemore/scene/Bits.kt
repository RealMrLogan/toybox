package io.github.realmrlogan.waddlemore.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import io.github.realmrlogan.waddlemore.Fonts
import io.github.realmrlogan.waddlemore.Palette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val MOST = 110
private const val MOST_WORDS = 6
private const val MOST_FLYERS = 40

/** Curls of wood, words that float up, and toys that fly off home. All made once and used again; when they run out, the oldest goes. */
class Bits(private val shaving: Bitmap) {
    private val random = Random(5)
    private val x = FloatArray(MOST); private val y = FloatArray(MOST); private val z = FloatArray(MOST); private val vx = FloatArray(MOST); private val vy = FloatArray(MOST); private val vz = FloatArray(MOST)
    private val left = FloatArray(MOST); private val size = FloatArray(MOST); private val colour = IntArray(MOST); private val turn = FloatArray(MOST)
    private var next = 0
    private val wx = FloatArray(MOST_WORDS); private val wy = FloatArray(MOST_WORDS); private val wa = FloatArray(MOST_WORDS) { 9f }; private val ws = FloatArray(MOST_WORDS); private val words = Array(MOST_WORDS) { "" }; private val wc = IntArray(MOST_WORDS)
    private var nextWord = 0
    private val fx = FloatArray(MOST_FLYERS); private val fy = FloatArray(MOST_FLYERS); private val fa = FloatArray(MOST_FLYERS) { 9f }; private val fk = IntArray(MOST_FLYERS); private var nextFlyer = 0
    private val paints = Array(Palette.POTS.size + 1) { Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(if (it < Palette.POTS.size) Palette.POTS[it] else 0xFFE8C088.toInt(), PorterDuff.Mode.MULTIPLY) } }
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG)
    private val string = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.INK; style = Paint.Style.STROKE }
    private val balloon = Paint(Paint.ANTI_ALIAS_FLAG)
    private val word = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val rim = Paint(word).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private val at = RectF()

    fun clear() { left.fill(0f); wa.fill(9f); fa.fill(9f) }

    /** [c] is a paint pot, -1 for all of them, or [WOOD]. */
    fun burst(cx: Float, cy: Float, n: Int, speed: Float, c: Int, big: Float = 0.3f, along: Float = 0f) {
        repeat(n) {
            val i = next; next = (next + 1) % MOST; val a = random.nextFloat() * 6.283f; val v = speed * (0.3f + 0.7f * random.nextFloat())
            x[i] = cx; y[i] = cy; z[i] = 0.4f; vx[i] = cos(a) * v + along; vy[i] = sin(a) * v * 0.6f; vz[i] = speed * (0.6f + random.nextFloat()); left[i] = 0.5f + 0.6f * random.nextFloat(); size[i] = big * (0.6f + 0.8f * random.nextFloat()); colour[i] = if (c < 0) random.nextInt(6) else c; turn[i] = random.nextFloat() * 360
        }
    }
    /** [late] seconds from now. */
    fun say(cx: Float, cy: Float, s: String, c: Int, big: Float = 1f, late: Float = 0f) { val i = nextWord; nextWord = (nextWord + 1) % MOST_WORDS; wx[i] = cx; wy[i] = cy; wa[i] = -late; words[i] = s; wc[i] = c; ws[i] = big }
    /** A toy that is lost goes home by balloon. */
    fun fly(cx: Float, cy: Float, kind: Int) { val i = nextFlyer; nextFlyer = (nextFlyer + 1) % MOST_FLYERS; fx[i] = cx; fy[i] = cy; fa[i] = -random.nextFloat() * 0.1f; fk[i] = kind }

    fun step(dt: Float, along: Float) {
        for (i in 0 until MOST) if (left[i] > 0f) { left[i] -= dt; vz[i] -= 14f * dt; x[i] += vx[i] * dt; y[i] += vy[i] * dt; z[i] += vz[i] * dt; if (z[i] < 0.05f) { z[i] = 0.05f; vz[i] *= -0.4f }; turn[i] += dt * 420 }
        for (i in 0 until MOST_WORDS) if (wa[i] < 2f) { wa[i] += dt; if (wa[i] > 0f) wx[i] += along * dt }
        for (i in 0 until MOST_FLYERS) if (fa[i] < 2f) fa[i] += dt
    }

    fun draw(c: Canvas, s: Scene) {
        val u = s.unit
        for (i in 0 until MOST) if (left[i] > 0f) {
            val r = size[i] * u * 0.5f * min(1f, left[i] * 5); val px = s.sx(x[i]); val py = s.sy(y[i]) - z[i] * u
            c.save(); c.rotate(turn[i], px, py); at.set(px - r, py - r, px + r, py + r); c.drawBitmap(shaving, null, at, paints[colour[i]]); c.restore()
        }
        string.strokeWidth = u * 0.03f
        for (i in 0 until MOST_FLYERS) if (fa[i] in 0f..1.6f) {
            val k = fa[i]; val px = s.sx(fx[i]) + sin(k * 5 + i) * u * 0.25f; val py = s.sy(fy[i]) - (k * 1.2f + k * k * 1.9f) * u; val a = (255 * min(1f, (1.6f - k) * 3)).toInt()
            val b = s.duck(fk[i]); val z = u / PIXELS * 0.72f; val bw = b.width * z; val bh = b.height * z
            balloon.color = Palette.POTS[i % 6]; balloon.alpha = a; string.alpha = a; pic.alpha = a
            c.drawLine(px, py - bh * 0.5f, px, py - bh * 0.9f, string); c.drawOval(px - u * 0.2f, py - bh * 0.9f - u * 0.5f, px + u * 0.2f, py - bh * 0.9f, balloon); balloon.color = 0x66FFFFFF; c.drawCircle(px - u * 0.06f, py - bh * 0.9f - u * 0.33f, u * 0.06f, balloon)
            at.set(px - bw / 2, py - bh * 0.8f, px + bw / 2, py + bh * 0.2f); c.drawBitmap(b, null, at, pic)
        }
    }

    fun drawWords(c: Canvas, s: Scene) {
        for (i in 0 until MOST_WORDS) if (wa[i] in 0f..1.7f) {
            val k = wa[i]; val z = s.dp * 32 * s.text * ws[i] * (if (k < 0.12f) 0.4f + 0.6f * k / 0.12f else 1f); val a = (255 * min(1f, (1.7f - k) * 3)).toInt()
            word.textSize = z; rim.textSize = z; rim.strokeWidth = z * 0.26f; word.color = wc[i]; word.alpha = a; rim.color = Palette.CREAM; rim.alpha = a
            val half = word.measureText(words[i]) / 2 + z * 0.2f; val px = s.sx(wx[i]).coerceIn(half, maxOf(half, s.w - half)); val py = (s.sy(wy[i]) - k * 18 * s.dp).coerceIn(z * 1.2f, maxOf(z * 1.2f, s.h - z))
            c.drawText(words[i], px, py, rim); c.drawText(words[i], px, py, word)
        }
    }

    companion object { const val WOOD = 6 }
}
