package io.github.realmrlogan.pinchpot.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import io.github.realmrlogan.pinchpot.Fonts
import io.github.realmrlogan.pinchpot.Palette
import io.github.realmrlogan.pinchpot.fade
import io.github.realmrlogan.pinchpot.play.Clay
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.Run
import kotlin.math.min
import kotlin.math.sin

/** The shelf of tubs, the clay in hand, and how far the level has come. */
class Hud(private val art: Art, private val l: Layout) {
    private val pic = Paint(Paint.FILTER_BITMAP_FLAG); private val dry = Paint(Paint.FILTER_BITMAP_FLAG); private val ink = Paint(Paint.ANTI_ALIAS_FLAG); private val at = RectF()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Fonts.display; textAlign = Paint.Align.CENTER }
    private val edge = Paint(text).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND }
    private var time = 0f; private var bump = 0f; private var had = 0; private var refused = 0f
    private var bossName = ""; private var bannerText = ""; private var banner = 0f

    init { dry.colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(.34f, .25f, .08f, 0f, 0f, .16f, .38f, .08f, 0f, 0f, .14f, .22f, .22f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))) }

    fun step(dt: Float) { time += dt; bump = (bump - dt * 4f).coerceAtLeast(0f); refused = (refused - dt * 2f).coerceAtLeast(0f); banner -= dt }
    fun refuse() { refused = 1f }
    fun say(what: String) { bannerText = what; banner = 2.4f }
    fun quiet() { banner = 0f; had = 0 }

    /** Which thing on the shelf is here. */
    fun at(x: Float, y: Float): Held? = if (x > l.shelfX + l.shelfW * 1.08f) null else Held.entries.getOrNull(((y - l.shelfY) / l.slot).toInt().coerceIn(0, 5))

    private fun word(c: Canvas, s: String, x: Float, y: Float, size: Float, colour: Int = 0xFFFFFFFF.toInt(), rim: Int = Palette.INK) {
        edge.textSize = size; edge.strokeWidth = size * 0.24f; edge.color = rim; c.drawText(s, x, y, edge); text.textSize = size; text.color = colour; c.drawText(s, x, y, text)
    }
    private fun picture(c: Canvas, b: Bitmap, x: Float, y: Float, r: Float, p: Paint) { at.set(x - r, y - r, x + r, y + r); c.drawBitmap(b, null, at, p) }

    fun draw(c: Canvas, run: Run, held: Held?) {
        val x = l.shelfX + l.shelfW / 2; val s = l.slot
        for (h in SHELF) {
            val y = l.shelfY + (h.ordinal + 0.5f) * s; val k = h.clay; val on = held == h
            if (on) { ink.color = 0xFFFFE27A.toInt().fade(150 + (60 * sin(time * 7f)).toInt()); c.drawRoundRect(l.shelfX + s * 0.03f, y - s * 0.46f, l.shelfX + l.shelfW - s * 0.03f, y + s * 0.41f, s * 0.16f, s * 0.16f, ink) }
            val r = s * if (on) 0.47f else 0.43f; val py = y - s * 0.06f
            if (k != null) {
                val b = art.tubs[k.ordinal]
                if (!run.has(k)) { dry.alpha = 90; picture(c, b, x, py, r, dry); dry.alpha = 255; continue }
                val soft = run.softness[k.ordinal]; val rich = run.clay >= k.cost
                if (soft < 1f || !rich) picture(c, b, x, py, r, dry)
                if (soft < 1f) { c.save(); c.clipRect(x - r, py + r - 2 * r * soft, x + r, py + r); picture(c, b, x, py, r, if (rich) pic else dry); c.restore() } else if (rich) picture(c, b, x, py, r, pic)
                word(c, NUMBERS[k.cost], x + s * 0.27f, y + s * 0.34f, s * 0.3f, if (rich) 0xFFFFFFFF.toInt() else 0xFFFFA08A.toInt())
            } else if (h == Held.MALLET) {
                val full = run.mallet; picture(c, art.mallet, x, py, r, dry); c.save(); c.clipRect(x - r, py + r - 2 * r * full, x + r, py + r); picture(c, art.mallet, x, py, r, pic); c.restore()
                if (full >= 1f && !on) { val g = 1f + 0.08f * sin(time * 8f); picture(c, art.glow, x, py, r * g * 1.1f, pic); picture(c, art.mallet, x, py, r * g, pic) }
            } else picture(c, art.scraper, x, py, r * 0.95f, pic)
        }
        if (run.clay != had) { if (run.clay > had) bump = 1f; had = run.clay }
        val ty = l.top * 0.55f; val cx = l.shelfX + l.shelfW + l.top * 1.0f; val r = l.top * 0.36f
        ink.color = 0xC04A2416.toInt(); c.drawRoundRect(cx - l.top * 0.85f, ty - r, cx + l.top * 0.95f, ty + r, r, r, ink)
        picture(c, art.lump, cx - l.top * 0.42f, ty - r * 0.12f, r * (1.05f + 0.25f * bump), pic)
        word(c, NUMBERS[run.clay.coerceIn(0, 99)], cx + l.top * 0.36f + if (refused > 0f) sin(time * 60f) * r * 0.2f else 0f, ty + r * 0.45f, r * 1.4f, if (refused > 0f) 0xFFFF9A86.toInt() else 0xFFFFFFFF.toInt())
        progress(c, run, cx + l.top * 1.35f, ty)
        if (run.level.index == 0) lesson(c, run, held)
        if (banner > 0f) { val k = min(1f, (2.4f - banner) * 6f) * min(1f, banner * 4f); val z = min(l.unit * 0.62f, l.w * 0.055f) * (0.6f + 0.4f * k); text.alpha = 255; word(c, bannerText, l.px(4f), l.py(1.6f), z, 0xFFFFE27A.toInt()) }
    }

    /** The very first time: a finger shows how clay gets from its tub to the table. */
    private fun lesson(c: Canvas, run: Run, held: Held?) {
        val first = !run.made[Kind.DOLLOP.ordinal]
        if (held != null || !first && (run.made[Kind.FLICK.ordinal] || !run.ready(Clay.RED))) return
        val h = if (first) Held.YELLOW else Held.RED; val k = (time * 0.55f % 1f / 0.75f).coerceAtMost(1f); val e = k * k * (3 - 2 * k)
        val x0 = l.shelfX + l.shelfW / 2; val y0 = l.shelfY + (h.ordinal + 0.45f) * l.slot; val x = x0 + (l.px(if (first) 0f else 2f) - x0) * e; val y = y0 + (l.py(2f) - y0) * e; val r = l.unit
        ink.color = 0x60FFFFFF; c.drawCircle(x, y, r * 0.42f, ink); picture(c, art.piece(if (first) Kind.DOLLOP else Kind.FLICK, 0), x, y - r * 0.3f, r * 0.75f, pic)
        ink.color = 0xE0FFFFFF.toInt(); c.drawCircle(x, y + r * 0.1f, r * 0.13f, ink); ink.style = Paint.Style.STROKE; ink.strokeWidth = r * 0.04f; ink.color = Palette.INK; c.drawCircle(x, y + r * 0.1f, r * 0.13f, ink); ink.style = Paint.Style.FILL
    }

    private fun progress(c: Canvas, run: Run, left: Float, y: Float) {
        val right = l.w - l.top * 0.3f - 2 * l.buttons - l.safe; val h = l.top * 0.13f; if (right - left < l.top) return
        val b = run.boss; val level = run.level
        if (b == null && level.index < 0) { word(c, WAVES[(run.wave + 1).coerceIn(0, 200)], (left + right) / 2, y + l.top * 0.16f, l.top * 0.42f); return }
        ink.color = 0xC04A2416.toInt(); c.drawRoundRect(left - h, y - h * 1.7f, right + h, y + h * 1.7f, h * 1.7f, h * 1.7f, ink)
        if (b != null) {
            ink.color = 0xFF7A3A2A.toInt(); c.drawRoundRect(left, y - h, right, y + h, h, h, ink)
            ink.color = 0xFFE8362E.toInt(); c.drawRoundRect(left, y - h, left + (right - left) * (b.hp / b.full).coerceIn(0.02f, 1f), y + h, h, h, ink)
            if (b.crust > 0f) { ink.color = 0xFFFFD25A.toInt(); c.drawRoundRect(left, y - h * 0.4f, left + (right - left) * (b.crust / io.github.realmrlogan.pinchpot.play.Boss.CRUST).coerceIn(0.02f, 1f), y + h * 0.4f, h * 0.4f, h * 0.4f, ink) }
            word(c, b.kind.title, (left + right) / 2, y + h * 1.1f, l.top * 0.3f)
        } else {
            val k = ((run.wave + 1f) / level.waves).coerceIn(0f, 1f); ink.color = 0xFF8FCE4E.toInt(); c.drawRoundRect(left, y - h, left + max(h * 2, (right - left) * k), y + h, h, h, ink)
            for (w in 0 until level.waves) if (level.big(w)) { val x = left + (right - left) * (w + 1f) / level.waves - h; ink.color = if (run.wave >= w) 0xFFFFC61A.toInt() else 0xFFE8362E.toInt(); c.drawRect(x, y - h * 3f, x + h * 0.4f, y + h, ink); c.drawRoundRect(x, y - h * 3f, x + h * 2f, y - h * 1.3f, h * 0.3f, h * 0.3f, ink) }
        }
    }
    private fun max(a: Float, b: Float) = if (a > b) a else b

    private companion object { val SHELF = Held.entries.toTypedArray(); val NUMBERS = Array(100) { "$it" }; val WAVES = Array(201) { "Wave $it" } }
}
