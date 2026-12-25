package io.github.realmrlogan.swishtail.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import io.github.realmrlogan.swishtail.play.COLUMNS
import io.github.realmrlogan.swishtail.play.Cover
import io.github.realmrlogan.swishtail.play.Picture
import io.github.realmrlogan.swishtail.play.ROWS
import kotlin.math.max

private const val ACROSS = 8
private const val DOWN = 4
private const val DABS_A_FRAME = 2

/**
 * A landscape that starts in ink and takes on colour.
 * Colour is kept in small tiles: changing one sends only that tile to the graphics chip again, not the whole screen.
 * Building one decodes two pictures, so do it away from the main thread.
 */
class Painting(assets: AssetManager, val picture: Picture, private val viewW: Int, private val viewH: Int) {
    private val zoom = max(viewW / 1600f, viewH / 800f).coerceAtLeast(1f) // no more pixels than the art has
    private val w = (viewW / zoom).toInt()
    private val h = (viewH / zoom).toInt()
    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    private val ink = fit(assets.picture("pictures/${picture.index + 1}-ink"))
    private val colour = fit(assets.picture("pictures/${picture.index + 1}-colour"))

    private class Tile(val at: Rect, val to: RectF) { val bitmap: Bitmap = Bitmap.createBitmap(at.width(), at.height(), Bitmap.Config.ARGB_8888); val canvas = Canvas(bitmap); var used = false; var full = false }
    private val tiles = Array(ACROSS * DOWN) { i ->
        val x = i % ACROSS; val y = i / ACROSS
        val at = Rect(w * x / ACROSS, h * y / DOWN, w * (x + 1) / ACROSS, h * (y + 1) / DOWN)
        val kx = viewW.toFloat() / w; val ky = viewH.toFloat() / h
        Tile(at, RectF(at.left * kx, at.top * ky, at.right * kx, at.bottom * ky))
    }

    // A dab: a piece of the coloured picture, cut out with a soft bloom.
    private val dabSize = (max(w.toFloat() / COLUMNS, h.toFloat() / ROWS) * 2.35f).toInt()
    private val bloom = assets.picture("ui/bloom").let { Bitmap.createScaledBitmap(it, dabSize, dabSize, true) }
    private val washSize = (dabSize * 1.45f).toInt() // a wash takes the soft edges off too
    private val washer = Bitmap.createScaledBitmap(bloom, washSize, washSize, true)
    private val scratch = Bitmap.createBitmap(dabSize, dabSize, Bitmap.Config.ARGB_8888)
    private val scratchCanvas = Canvas(scratch)
    private val copy = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC) }
    private val keep = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val rub = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private val whole = RectF(0f, 0f, viewW.toFloat(), viewH.toFloat())
    private var filling = -1

    fun fits(viewW: Int, viewH: Int) = viewW == this.viewW && viewH == this.viewH

    /** Crops the middle of the art to the shape of the screen. */
    private fun fit(art: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val k = max(w / art.width.toFloat(), h / art.height.toFloat())
        val dx = (w - art.width * k) / 2; val dy = (h - art.height * k) / 2
        Canvas(out).drawBitmap(art, null, RectF(dx, dy, dx + art.width * k, dy + art.height * k), smooth)
        out.setHasAlpha(false)
        art.recycle()
        out.prepareToDraw() // sends it to the graphics chip before the first frame needs it
        return out
    }

    /** All ink again. */
    fun clear() { filling = -1; for (t in tiles) if (t.used) { t.bitmap.eraseColor(0); t.used = false; t.full = false } }

    /** The last of the colour floods in, a few tiles a frame. */
    fun fill() { if (filling < 0) filling = 0 }

    /** All the colour at once, for a picture that was finished before. */
    fun fillNow() { fill(); while (filling in tiles.indices) flood() }

    /** Catches up with what [cover] has painted and washed, a little each frame. */
    fun follow(cover: Cover) {
        if (filling >= 0) { if (filling < tiles.size) flood(); if (filling < tiles.size) flood(); return }
        repeat(DABS_A_FRAME) { val i = cover.nextChange(); if (i >= 0) dab(i, cover.painted[i]) }
    }

    private fun flood() {
        val t = tiles[filling++]
        t.canvas.drawBitmap(colour, -t.at.left.toFloat(), -t.at.top.toFloat(), copy)
        t.used = true; t.full = true
    }

    private fun dab(cell: Int, on: Boolean) {
        val x = ((cell % COLUMNS + 0.5f) * w / COLUMNS).toInt() - dabSize / 2
        val y = ((cell / COLUMNS + 0.5f) * h / ROWS).toInt() - dabSize / 2
        if (on) {
            scratch.eraseColor(0)
            scratchCanvas.drawBitmap(colour, -x.toFloat(), -y.toFloat(), null)
            scratchCanvas.save()
            scratchCanvas.rotate(90f * (cell * 7 % 4), dabSize / 2f, dabSize / 2f)
            scratchCanvas.drawBitmap(bloom, 0f, 0f, keep)
            scratchCanvas.restore()
        }
        val more = if (on) 0 else (washSize - dabSize) / 2
        for (t in tiles) if (t.at.intersects(x - more, y - more, x + dabSize + more, y + dabSize + more)) {
            t.canvas.drawBitmap(if (on) scratch else washer, (x - more - t.at.left).toFloat(), (y - more - t.at.top).toFloat(), if (on) null else rub)
            t.used = true
        }
    }

    fun draw(c: Canvas) {
        c.drawBitmap(ink, null, whole, smooth)
        for (t in tiles) if (t.used) c.drawBitmap(t.bitmap, null, t.to, smooth)
    }
}
