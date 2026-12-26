package io.github.realmrlogan.parlantern.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.parlantern.Icon
import io.github.realmrlogan.parlantern.Palette
import io.github.realmrlogan.parlantern.coin
import io.github.realmrlogan.parlantern.play.Streets
import io.github.realmrlogan.parlantern.play.Walker
import io.github.realmrlogan.parlantern.play.Ware
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Some of one thing in a picture. */
class Thing(val art: Bitmap, val count: Int = 1, val size: String? = null)

/** What a customer's words, or the player's, are about: things, coins, the weather, or something in its place. */
class Picture(val things: List<Thing>, val coins: Int = 0, val spot: String? = null, val hearts: Boolean = false)

/** The furniture that things are put on, under and in. */
class Room(art: Art) { val box = art.ware(Ware("box", null)); val table = art.ware(Ware("table", null)); val chair = art.ware(Ware("chair", null)) }

class Painter {
    val p = Paint(Paint.ANTI_ALIAS_FLAG); val photo = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val pale = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 70 }
    private val r = RectF(); private val path = Path(); private val heart = Path().apply(Icon.HEART.shape)
    private val dots = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

    fun image(c: Canvas, b: Bitmap, x: Float, y: Float, size: Float, with: Paint = photo) { r.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2); c.drawBitmap(b, null, r, with) }

    fun box(c: Canvas, at: RectF, round: Float, colour: Int) { p.style = Paint.Style.FILL; p.color = colour; c.drawRoundRect(at, round, round, p) }
    fun frame(c: Canvas, at: RectF, round: Float, colour: Int, wide: Float) { p.style = Paint.Style.STROKE; p.strokeWidth = wide; p.color = colour; c.drawRoundRect(at, round, round, p); p.style = Paint.Style.FILL }

    /** A paper ticket on its shadow. */
    fun ticket(c: Canvas, at: RectF, colour: Int, lip: Float, round: Float, down: Float = 0f) {
        p.style = Paint.Style.FILL; r.set(at.left, at.top + lip, at.right, at.bottom + lip); p.color = 0x73101630; c.drawRoundRect(r, round, round, p)
        r.offset(0f, -lip * (1 - down)); p.color = colour; c.drawRoundRect(r, round, round, p)
    }

    private fun across(n: Int, w: Float, h: Float): Int { var best = 1; var size = 0f; for (k in 1..n) { val s = min(w / k, h / ((n + k - 1) / k)); if (s > size * 1.02f) { size = s; best = k } }; return best }

    /** [n] of them in rows that fill the box as well as they can. */
    fun many(c: Canvas, b: Bitmap?, n: Int, x: Float, y: Float, w: Float, h: Float, most: Float, scale: Float = 1f) {
        if (n <= 0) return
        val k = across(n, w, h); val rows = (n + k - 1) / k; val s = minOf(w / k, h / rows, most)
        for (i in 0 until n) {
            val row = i / k; val inRow = if (row == rows - 1) n - row * k else k; val cx = x + w / 2 + (i % k - (inRow - 1) / 2f) * s; val cy = y + h / 2 + (row - (rows - 1) / 2f) * s
            if (b != null) image(c, b, cx, cy, s * 0.96f * scale) else coin(c, cx, cy, s * 0.42f, p, path)
        }
    }

    fun picture(c: Canvas, what: Picture, room: Room, x: Float, y: Float, w: Float, h: Float) {
        val most = h * 0.92f
        if (what.spot != null) { place(c, room, what.spot, what.things[0].art, x, y, w, h); return }
        if (what.coins > 0) { val s = min(w * 0.42f, h * 0.8f); image(c, what.things[0].art, x + s / 2, y + h / 2, s); many(c, null, what.coins, x + s * 1.1f, y, w - s * 1.1f, h, h * 0.36f); return }
        if (what.hearts) { val s = min(w * 0.62f, most); image(c, what.things[0].art, x + w / 2 - s * 0.2f, y + h / 2, s); heart(c, x + w / 2 + s * 0.42f, y + h * 0.36f, s * 0.42f, Palette.RED); return }
        val n = what.things.size
        for (i in 0 until n) {
            val t = what.things[i]
            var ww = w / n; val xx = x + i * ww
            if (t.size != null) { val q = min(ww * 0.34f, h * 0.7f); image(c, t.art, xx + ww - q / 2, y + h / 2, if (t.size == "big") q * 0.5f else q, pale); ww -= q; many(c, t.art, t.count, xx, y, ww, h, most, if (t.size == "big") 1f else 0.56f) }
            else many(c, t.art, t.count, xx + ww * 0.03f, y, ww * 0.94f, h, most)
        }
    }

    fun heart(c: Canvas, x: Float, y: Float, size: Float, colour: Int) { c.save(); c.translate(x - size / 2, y - size / 2); c.scale(size / 24f, size / 24f); p.style = Paint.Style.FILL; p.color = colour; c.drawPath(heart, p); c.restore() }

    /** One thing in, on, under or next to a piece of furniture. */
    private fun place(c: Canvas, room: Room, spot: String, thing: Bitmap?, x: Float, y: Float, w: Float, h: Float) {
        val by = spot == "by_table"; val s = min(h, if (by) w / 1.4f else w); val left = x + (w - if (by) s * 1.4f else s) / 2; val top = y + (h - s) / 2
        furniture(c, room, if (spot == "in_box") 0 else if ("chair" in spot) 2 else 1, left, top, s)
        if (thing != null) { spotAt(spot, left, top, s, r); val q = r.width(); val cx = r.centerX(); val cy = r.centerY(); image(c, thing, cx, cy, q); if (spot == "in_box") boxFront(c, room, left, top, s) }
    }
    fun furniture(c: Canvas, room: Room, which: Int, x: Float, y: Float, s: Float) { r.set(x, y, x + s, y + s); c.drawBitmap(when (which) { 0 -> room.box; 1 -> room.table; else -> room.chair }, null, r, photo) }
    /** The near sides of the box again, over what is in it. */
    fun boxFront(c: Canvas, room: Room, x: Float, y: Float, s: Float) {
        path.rewind(); path.moveTo(x + s * 0.14f, y + s * 0.365f); path.lineTo(x + s * 0.5f, y + s * 0.5f); path.lineTo(x + s * 0.86f, y + s * 0.365f); path.lineTo(x + s, y + s); path.lineTo(x, y + s); path.close()
        c.save(); c.clipPath(path); furniture(c, room, 0, x, y, s); c.restore()
    }
    /** Where a thing goes, for furniture drawn at ([x], [y]) and [s] big. */
    fun spotAt(spot: String, x: Float, y: Float, s: Float, out: RectF) {
        fun set(cx: Float, bottom: Float, q: Float) = out.set(x + s * (cx - q / 2), y + s * (bottom - q), x + s * (cx + q / 2), y + s * bottom)
        when (spot) { "on_table" -> set(0.5f, 0.47f, 0.44f); "under_table" -> set(0.49f, 0.95f, 0.36f); "by_table" -> set(1.18f, 0.95f, 0.42f); "in_box" -> set(0.5f, 0.56f, 0.46f); "on_chair" -> set(0.5f, 0.6f, 0.4f); else -> set(0.5f, 0.95f, 0.31f) }
    }

    // ---- The map

    class MapArt(val places: Map<String, Bitmap>, val fountain: Bitmap?, val who: Bitmap)

    fun crossX(m: RectF, x: Float) = m.left + m.width() * (x + 0.5f) / Streets.COLS
    fun crossY(m: RectF, y: Float) = m.top + m.height() * (y + 0.58f) / Streets.ROWS

    private fun map(c: Canvas, m: RectF, s: Streets, art: MapArt) {
        val cw = m.width() / Streets.COLS; val ch = m.height() / Streets.ROWS; val road = min(cw, ch) * 0.3f; val round = min(cw, ch) * 0.13f
        box(c, m, round, 0xFFDCC795.toInt())
        // Lawns and houses between the streets.
        for (x in 0 until Streets.COLS - 1) for (y in 0 until Streets.ROWS - 1) {
            r.set(crossX(m, x.toFloat()) + road * 0.62f, crossY(m, y.toFloat()) + road * 0.62f, crossX(m, x + 1f) - road * 0.62f, crossY(m, y + 1f) - road * 0.62f)
            p.color = if ((x * 3 + y * 5) % 4 == 0) 0xFFA9BF6E.toInt() else if ((x + y) % 2 == 0) 0xFFCDB57C.toInt() else 0xFFD3BE88.toInt(); c.drawRoundRect(r, round, round, p)
        }
        if (s.river >= 0) {
            val x = (crossX(m, s.river - 1f) + crossX(m, s.river.toFloat())) / 2; val w = cw * 0.4f; p.color = 0xFF3F8FC4.toInt(); c.drawRect(x - w / 2, m.top, x + w / 2, m.bottom, p)
            dots.pathEffect = null; dots.color = 0x80FFFFFF.toInt(); dots.strokeWidth = road * 0.1f; for (k in 0..7) { val y = m.top + m.height() * (k + 0.5f) / 8; val xx = x + (if (k % 2 == 0) -1 else 1) * w * 0.16f; c.drawArc(xx - w * 0.16f, y - road * 0.14f, xx + w * 0.16f, y + road * 0.14f, 0f, 180f, false, dots) }
        }
        dots.pathEffect = null
        for (pass in 0..1) {
            dots.color = if (pass == 0) 0xFFB79C62.toInt() else Palette.WHITE; dots.strokeWidth = if (pass == 0) road * 1.16f else road
            for (y in 0 until Streets.ROWS) for (x in 0 until Streets.COLS - 1) if (x != s.river - 1) c.drawLine(crossX(m, x.toFloat()), crossY(m, y.toFloat()), crossX(m, x + 1f), crossY(m, y.toFloat()), dots)
            for (x in 0 until Streets.COLS) c.drawLine(crossX(m, x.toFloat()), crossY(m, 0f), crossX(m, x.toFloat()), crossY(m, Streets.ROWS - 1f), dots)
        }
        if (s.river >= 0) {
            val a = crossX(m, s.river - 1f) + road * 0.5f; val b = crossX(m, s.river.toFloat()) - road * 0.5f; val y = crossY(m, s.bridge.toFloat())
            r.set(a, y - road * 0.72f, b, y + road * 0.72f); box(c, r, road * 0.16f, 0xFF9E2F22.toInt()); r.inset(0f, road * 0.2f); box(c, r, 0f, 0xFFE9C48F.toInt()); p.color = 0x40301408; var x = a + road * 0.3f; while (x < b) { c.drawRect(x, r.top, x + road * 0.07f, r.bottom, p); x += road * 0.34f }
        }
        val size = min(cw, ch) * 0.86f
        s.fountain?.let { (x, y) -> art.fountain?.let { image(c, it, crossX(m, x.toFloat()), crossY(m, y.toFloat()) - ch * 0.08f, size * 0.9f) } }
        for ((at, name) in s.places) {
            val x = crossX(m, at.first.toFloat()); val y = crossY(m, at.second.toFloat()) - ch * 0.1f
            image(c, art.places[name] ?: continue, x, y, size)
        }
    }
    /** The whole map as one picture, so that a frame has little to draw. For the loading thread, with a painter of its own. */
    fun map(w: Int, h: Int, s: Streets, art: MapArt): Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { map(Canvas(it), RectF(0f, 0f, w.toFloat(), h.toFloat()), s, art); it.prepareToDraw() }

    fun glow(c: Canvas, m: RectF, at: Pair<Int, Int>, time: Float) { val cw = m.width() / Streets.COLS; val ch = m.height() / Streets.ROWS; val size = min(cw, ch) * 0.86f; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.09f; p.color = 0xD9F2A91E.toInt(); c.drawCircle(crossX(m, at.first.toFloat()), crossY(m, at.second.toFloat()) - ch * 0.1f, size * (0.58f + 0.04f * sin(time * 4)), p); p.style = Paint.Style.FILL }

    fun trail(c: Canvas, m: RectF, from: Walker, x: Float, y: Float) { dots.color = Palette.RED; dots.strokeWidth = min(m.width() / Streets.COLS, m.height() / Streets.ROWS) * 0.07f; c.drawLine(crossX(m, from.x.toFloat()), crossY(m, from.y.toFloat()), x, y, dots) }

    /** The customer on the map, with a point that shows which way they face; [turn] is in quarters from the top. */
    fun walker(c: Canvas, x: Float, y: Float, turn: Float, size: Float, who: Bitmap) {
        c.save(); c.translate(x, y); c.rotate(turn * 90f); path.rewind(); path.moveTo(0f, -size * 0.86f); path.lineTo(size * 0.34f, -size * 0.4f); path.lineTo(-size * 0.34f, -size * 0.4f); path.close(); p.color = Palette.RED; c.drawPath(path, p); p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.05f; p.strokeJoin = Paint.Join.ROUND; p.color = Palette.INK; c.drawPath(path, p); p.style = Paint.Style.FILL; c.restore()
        image(c, who, x, y, size)
    }

    /** Rings of sound, for a sentence that is only heard. */
    fun waves(c: Canvas, x: Float, y: Float, h: Float, time: Float, loud: Boolean, colour: Int) {
        p.color = colour; val n = 9; val w = h * 0.12f
        for (i in 0 until n) { val k = if (loud) 0.25f + 0.75f * kotlin.math.abs(sin(time * 7 + i * 1.7f)) else 0.18f; val q = h * k * sin((PI * (i + 1) / (n + 1)).toFloat()); val xx = x + (i - (n - 1) / 2f) * w * 1.9f; r.set(xx - w / 2, y - q / 2, xx + w / 2, y + q / 2); c.drawRoundRect(r, w / 2, w / 2, p) }
    }
}
