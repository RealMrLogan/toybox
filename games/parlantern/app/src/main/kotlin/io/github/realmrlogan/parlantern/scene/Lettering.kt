package io.github.realmrlogan.parlantern.scene

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.max

/** Words set into a box as big as they fit. Set once, then drawn without any work. */
class Lettering(font: Typeface, colour: Int, private val centred: Boolean = false) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = font; color = colour }
    private val lines = ArrayList<String>(); private val wide = ArrayList<Float>()
    var text = ""; private set
    var width = 0f; private set
    var height = 0f; private set
    private var step = 0f; private var rise = 0f
    var alpha: Int get() = p.alpha; set(v) { p.alpha = v }
    var colour: Int get() = p.color; set(v) { p.color = v }

    /** [most] is the size to use if there's room, [least] the smallest it may get. */
    fun set(s: String, w: Float, h: Float, most: Float, least: Float = most * 0.5f) {
        text = s; val t = s.replace('\u202f', '\u00a0'); var size = most
        while (true) { p.textSize = size; wrap(t, w); step = size * 1.16f; height = lines.size * step; if ((height <= h && width <= w) || size <= least) break; size = max(least, size * 0.94f) }
        rise = size * 0.86f
    }
    private fun wrap(t: String, w: Float) {
        lines.clear(); wide.clear(); width = 0f
        for (part in t.split('\n')) {
            var line = ""
            for (word in part.split(' ')) { val more = if (line.isEmpty()) word else "$line $word"; if (line.isEmpty() || p.measureText(more) <= w) line = more else { add(line); line = word } }
            add(line)
        }
    }
    private fun add(l: String) { lines += l; val m = p.measureText(l); wide += m; width = max(width, m) }

    /** From its top left corner, or with [x] in the middle when it is centred. */
    fun draw(c: Canvas, x: Float, y: Float) { for (i in lines.indices) c.drawText(lines[i], if (centred) x - wide[i] / 2 else x, y + rise + i * step, p) }
}

/** One word tile. It glides to where it belongs. */
class Tile(val text: String, val from: Int) {
    val at = RectF(); val to = RectF()
    /** Pressed, just now, from 1 to 0. */
    var pop = 0f
    var kept = false
    fun jump() { at.set(to) }
    fun step(dt: Float) {
        val k = (dt * 16f).coerceAtMost(1f); at.left += (to.left - at.left) * k; at.top += (to.top - at.top) * k; at.right += (to.right - at.right) * k; at.bottom += (to.bottom - at.bottom) * k
        if (pop > 0f) pop = max(0f, pop - dt * 5f)
    }
}

/** Lays tiles out in rows that fit a box, all with letters of one size. */
class Setter(font: Typeface) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = font; textAlign = Paint.Align.CENTER }

    /** Returns the size of the letters. [rowLeast] is as low as a row may get; it only goes lower if nothing else helps. [side] is room for an icon. */
    fun lay(tiles: List<Tile>, box: RectF, most: Float, gap: Float, rowMost: Float, side: Float = 0f, centred: Boolean = true): Float {
        var size = most; if (tiles.isEmpty()) return size
        while (true) {
            p.textSize = size; val pad = size * 0.52f; var rows = 1; var x = 0f; var over = false
            for (t in tiles) { val w = p.measureText(t.text) + pad * 2 + side; if (w > box.width()) over = true; if (x > 0 && x + gap + w > box.width()) { rows++; x = 0f }; x += (if (x > 0) gap else 0f) + w }
            val room = (box.height() - gap * (rows - 1)) / rows
            if ((!over && room >= size * 1.55f) || size < most * 0.4f) { place(tiles, box, pad, gap, minOf(room, rowMost), side, centred, rows); return size }
            size *= 0.95f
        }
    }
    private fun place(tiles: List<Tile>, box: RectF, pad: Float, gap: Float, tall: Float, side: Float, centred: Boolean, rows: Int) {
        var y = box.centerY() - (rows * tall + (rows - 1) * gap) / 2; var i = 0
        while (i < tiles.size) {
            var j = i; var w = 0f
            while (j < tiles.size) { val m = p.measureText(tiles[j].text) + pad * 2 + side; if (j > i && w + gap + m > box.width()) break; w += (if (j > i) gap else 0f) + m; j++ }
            var x = if (centred) box.centerX() - w / 2 else box.left
            for (k in i until j) { val m = p.measureText(tiles[k].text) + pad * 2 + side; tiles[k].to.set(x, y, x + m, y + tall); x += m + gap }
            y += tall + gap; i = j
        }
    }
}
