package io.github.realmrlogan.pinchpot.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import io.github.realmrlogan.pinchpot.play.COLS
import io.github.realmrlogan.pinchpot.play.Place
import io.github.realmrlogan.pinchpot.play.ROWS
import io.github.realmrlogan.pinchpot.play.TIDE_COL
import kotlin.math.min
import kotlin.math.sin

// As in tools/art/places.py: what the picture of a place spans, in tiles, and how high a row is.
private const val LEFT = -3.2f; private const val RIGHT = 10.8f; private const val BELOW = 0.5f; private const val TALL = 8.6f
const val ROW = 0.9f

/** Where everything goes on this screen: the shelf of tubs down the left, the board, and the bar along the top. */
class Layout(val w: Int, val h: Int, val dp: Float, safeLeft: Float, safeRight: Float, val buttons: Float) {
    val safe = safeRight
    val shelfX = safeLeft
    /** Six things stand on the shelf, one above the other. */
    val slot = min(h / 6f, 104 * dp)
    val shelfW = min(slot * 1.06f, 100 * dp)
    val shelfY = (h - slot * 6) / 2
    val top = min(h * 0.13f, 64 * dp)
    /** One tile's width. */
    val unit = min((w - shelfW - safeLeft - safeRight) / (COLS + 0.95f), (h - top) / (ROWS * ROW + 0.32f))
    val x: Float; val y: Float
    init {
        val spare = w - shelfW - safeLeft - safeRight - unit * (COLS + 0.95f)
        x = min(safeLeft + shelfW + spare * 0.45f + unit * 1.1f, -LEFT * unit) // the middle of the first column
        val under = min((h - top - unit * ROWS * ROW) * 0.3f, BELOW * unit * 0.98f).coerceAtLeast(unit * 0.12f)
        y = h - under - unit * (ROWS - 0.5f) * ROW // the middle of the first row
    }
    fun px(col: Float) = x + col * unit
    fun py(row: Float) = y + row * unit * ROW
    fun col(px: Float) = (px - x) / unit
    fun row(py: Float) = (py - y) / (unit * ROW)
}

/** The pictures that are painted once for a screen's size, and then only copied. Make it away from the main thread. */
class Board(assets: AssetManager, val place: Place, val l: Layout, val shelf: Boolean) {
    val back: Bitmap = Bitmap.createBitmap(l.w, l.h, Bitmap.Config.ARGB_8888)
    val disc: Bitmap?; val tide: Bitmap?

    init {
        val c = Canvas(back); val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val pic = assets.picture("places/${place.name.lowercase()}"); val bottom = l.y + (ROWS - 0.5f) * ROW * l.unit + BELOW * l.unit
        val box = RectF(l.px(LEFT), bottom - TALL * l.unit, l.px(RIGHT), bottom)
        c.drawColor(pic.getPixel(pic.width / 2, 3)) // above it, on a very tall screen
        c.drawBitmap(pic, null, box, p)
        if (box.right < l.w) c.drawBitmap(pic, android.graphics.Rect(pic.width - 8, 0, pic.width, pic.height), RectF(box.right - 1, box.top, l.w.toFloat(), box.bottom), p)
        pic.recycle()
        if (shelf) shelf(c, p)
        back.prepareToDraw()
        disc = if (place == Place.WHEEL) assets.picture("places/disc").apply { prepareToDraw() } else null
        tide = if (place == Place.ROCKPOOLS) wave() else null
    }

    /** The boards the tubs stand on. */
    private fun shelf(c: Canvas, p: Paint) {
        p.shader = LinearGradient(l.shelfX, 0f, l.shelfX + l.shelfW, 0f, intArrayOf(0xFF8A5434.toInt(), 0xFFA86A42.toInt(), 0xFF7A4628.toInt()), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(-40f, -40f, l.shelfX + l.shelfW, l.h + 40f, 20f, 20f, p); p.shader = null
        for (i in 0..6) { val y = l.shelfY + i * l.slot - l.slot * 0.03f; p.color = 0xFF5E341C.toInt(); c.drawRect(0f, y - l.slot * 0.075f, l.shelfX + l.shelfW * 0.97f, y + l.slot * 0.02f, p); p.color = 0xFFC48A5A.toInt(); c.drawRect(0f, y - l.slot * 0.085f, l.shelfX + l.shelfW * 0.97f, y - l.slot * 0.045f, p) }
    }

    /** Wet clay: see-through blue with a crest down its left side. */
    private fun wave(): Bitmap {
        val w = (l.w - l.px(TIDE_COL) + l.unit).toInt().coerceAtLeast(8); val h = (ROWS * ROW * l.unit + l.unit * 0.3f).toInt()
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG); val path = Path()
        fun edge(at: Float) = path.apply { rewind(); moveTo(w.toFloat(), 0f); for (i in 0..40) { val t = i / 40f; lineTo(at + l.unit * 0.13f * sin(t * 26f), h * t) }; lineTo(w.toFloat(), h.toFloat()); close() }
        p.color = 0xB0F4FCFF.toInt(); c.drawPath(edge(l.unit * 0.2f), p)
        p.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC); p.color = 0x903FB4DC.toInt(); c.drawPath(edge(l.unit * 0.42f), p)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = l.unit * 0.05f; p.color = 0x90D8F6FF.toInt()
        for (i in 0..13) { val x = l.unit * (0.9f + (i * 1.7f) % 3.4f); val y = h * ((i * 0.37f) % 1f); path.rewind(); path.moveTo(x, y); path.quadTo(x + l.unit * 0.2f, y - l.unit * 0.12f, x + l.unit * 0.4f, y); c.drawPath(path, p) }
        return b.apply { prepareToDraw() }
    }
}
