package io.github.realmrlogan.bench

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.NinePatch
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Picture
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.sqrt

/** What one frame asks of the graphics chip. */
class Load {
    /** Pixels painted, with everything that gets painted over. */
    var pixels = 0.0
    var calls = 0
    /** Shapes the processor has to turn into pixels or triangles first. */
    var paths = 0
    /** Blurs, soft shadows and off-screen layers: each is drawn at least twice. */
    var slow = 0

    /** When it's not null, adds up which lines of the game ask for what: screens' worth of pixels, then calls. */
    var blame: HashMap<String, DoubleArray>? = null

    fun clear() { pixels = 0.0; calls = 0; paths = 0; slow = 0 }
}

/** A canvas that paints nothing and adds up in [load] what it was asked to. */
class Easel(w: Int, h: Int) : Canvas(Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)) {
    val load = Load()
    private val screen = w.toDouble() * h
    private val m = Matrix(); private val v = FloatArray(9); private val box = RectF(); private val clip = Rect(); private val r = RectF()

    /** Adds what is on the screen of this rectangle, after the canvas has moved, turned and scaled it. */
    private fun add(l: Float, t: Float, right: Float, b: Float, p: Paint?, share: Double = 1.0) {
        load.calls += count; last = null
        val before = load.pixels
        paint(l, t, right, b, p, share)
        load.blame?.getOrPut(here()) { DoubleArray(2) }?.let { it[0] += (load.pixels - before) / screen; it[1] += count.toDouble() }
        if (batch) count = 0
    }
    /** Lines or points drawn together are one call. */
    private var count = 1; private var batch = false
    private var last: Bitmap? = null
    /** So are stamps of the same picture, as long as nothing else is drawn in between. */
    private inline fun stamp(b: Bitmap, draw: () -> Unit) { val same = b === last; if (same) count = 0; draw(); count = 1; last = b }
    private inline fun together(draw: () -> Unit) { batch = true; draw(); batch = false; count = 1 }
    /** The line of the game that is drawing. */
    private fun here() = StackWalker.getInstance().walk { frames -> frames.filter { it.className.startsWith("io.github.realmrlogan.") && !it.className.startsWith("io.github.realmrlogan.bench") }.findFirst().map { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }.orElse("Android") }
    private fun paint(l: Float, t: Float, right: Float, b: Float, p: Paint?, share: Double) {
        if (p != null && (p.maskFilter != null || p.shadowLayerRadius > 0f)) load.slow++
        if (!getClipBounds(clip)) return
        box.set(minOf(l, right), minOf(t, b), maxOf(l, right), maxOf(t, b))
        if (!box.intersect(clip.left.toFloat(), clip.top.toFloat(), clip.right.toFloat(), clip.bottom.toFloat())) return
        @Suppress("DEPRECATION") getMatrix(m)
        m.getValues(v)
        load.pixels += minOf(screen, abs(v[0].toDouble() * v[4] - v[1].toDouble() * v[3]) * box.width() * box.height() * share)
    }
    /** How thick a line is where it is drawn: never under a pixel, however far the canvas is scaled. */
    private fun pen(p: Paint): Float {
        @Suppress("DEPRECATION") getMatrix(m)
        m.getValues(v)
        val scale = sqrt(abs(v[0] * v[4] - v[1] * v[3]))
        return if (scale > 0f) maxOf(1 / scale, p.strokeWidth) else p.strokeWidth
    }
    private fun all(p: Paint? = null) { getClipBounds(clip); add(clip.left.toFloat(), clip.top.toFloat(), clip.right.toFloat(), clip.bottom.toFloat(), p) }
    /** The outline of a rectangle is only as many pixels as its pen is wide. */
    private fun edged(l: Float, t: Float, right: Float, b: Float, p: Paint) {
        val w = abs(right - l); val h = abs(b - t)
        add(l, t, right, b, p, if (p.style == Paint.Style.STROKE && w > 0 && h > 0) minOf(1.0, 2.0 * pen(p) * (w + h) / (w.toDouble() * h)) else 1.0)
    }

    override fun drawColor(color: Int) = all()
    override fun drawColor(color: Long) = all()
    override fun drawColor(color: Int, mode: PorterDuff.Mode) = all()
    override fun drawColor(color: Int, mode: BlendMode) = all()
    override fun drawColor(color: Long, mode: BlendMode) = all()
    override fun drawRGB(r: Int, g: Int, b: Int) = all()
    override fun drawARGB(a: Int, r: Int, g: Int, b: Int) = all()
    override fun drawPaint(paint: Paint) = all(paint)
    override fun drawRect(rect: RectF, paint: Paint) = edged(rect.left, rect.top, rect.right, rect.bottom, paint)
    override fun drawRect(r: Rect, paint: Paint) = edged(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat(), paint)
    override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) = edged(left, top, right, bottom, paint)
    override fun drawRoundRect(rect: RectF, rx: Float, ry: Float, paint: Paint) = edged(rect.left, rect.top, rect.right, rect.bottom, paint)
    override fun drawRoundRect(left: Float, top: Float, right: Float, bottom: Float, rx: Float, ry: Float, paint: Paint) = edged(left, top, right, bottom, paint)
    override fun drawDoubleRoundRect(outer: RectF, a: Float, b: Float, inner: RectF, c: Float, d: Float, paint: Paint) = edged(outer.left, outer.top, outer.right, outer.bottom, paint)
    override fun drawOval(oval: RectF, paint: Paint) = edged(oval.left, oval.top, oval.right, oval.bottom, paint)
    override fun drawOval(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) = edged(left, top, right, bottom, paint)
    override fun drawCircle(cx: Float, cy: Float, radius: Float, paint: Paint) = edged(cx - radius, cy - radius, cx + radius, cy + radius, paint)
    override fun drawArc(oval: RectF, start: Float, sweep: Float, center: Boolean, paint: Paint) = edged(oval.left, oval.top, oval.right, oval.bottom, paint)
    override fun drawArc(left: Float, top: Float, right: Float, bottom: Float, start: Float, sweep: Float, center: Boolean, paint: Paint) = edged(left, top, right, bottom, paint)
    override fun drawLine(x0: Float, y0: Float, x1: Float, y1: Float, paint: Paint) = line(x0, y0, x1, y1, paint)
    override fun drawLines(pts: FloatArray, offset: Int, count: Int, paint: Paint) = together { for (i in offset until offset + count - 3 step 4) line(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], paint) }
    override fun drawLines(pts: FloatArray, paint: Paint) = drawLines(pts, 0, pts.size, paint)
    override fun drawPoint(x: Float, y: Float, paint: Paint) = line(x, y, x, y, paint)
    override fun drawPoints(pts: FloatArray, offset: Int, count: Int, paint: Paint) = together { for (i in offset until offset + count - 1 step 2) line(pts[i], pts[i + 1], pts[i], pts[i + 1], paint) }
    override fun drawPoints(pts: FloatArray, paint: Paint) = drawPoints(pts, 0, pts.size, paint)
    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, p: Paint) {
        val pen = pen(p) / 2; val w = abs(x1 - x0) + 2 * pen; val h = abs(y1 - y0) + 2 * pen
        add(minOf(x0, x1) - pen, minOf(y0, y1) - pen, maxOf(x0, x1) + pen, maxOf(y0, y1) + pen, p, minOf(1.0, 2.0 * pen * maxOf(w, h) / (w.toDouble() * h)))
    }

    override fun drawPath(path: Path, paint: Paint) {
        load.paths++
        @Suppress("DEPRECATION") path.computeBounds(r, true)
        val pen = if (paint.style == Paint.Style.FILL) 0f else paint.strokeWidth / 2
        edged(r.left - pen, r.top - pen, r.right + pen, r.bottom + pen, paint)
    }

    override fun drawBitmap(bitmap: Bitmap, left: Float, top: Float, paint: Paint?) = stamp(bitmap) { add(left, top, left + bitmap.width, top + bitmap.height, paint) }
    override fun drawBitmap(bitmap: Bitmap, src: Rect?, dst: RectF, paint: Paint?) = stamp(bitmap) { add(dst.left, dst.top, dst.right, dst.bottom, paint) }
    override fun drawBitmap(bitmap: Bitmap, src: Rect?, dst: Rect, paint: Paint?) = stamp(bitmap) { add(dst.left.toFloat(), dst.top.toFloat(), dst.right.toFloat(), dst.bottom.toFloat(), paint) }
    override fun drawBitmap(bitmap: Bitmap, matrix: Matrix, paint: Paint?) { val s = save(); concat(matrix); drawBitmap(bitmap, 0f, 0f, paint); restoreToCount(s) }
    override fun drawBitmapMesh(bitmap: Bitmap, w: Int, h: Int, verts: FloatArray, vertOffset: Int, colors: IntArray?, colorOffset: Int, paint: Paint?) = corners(verts, vertOffset, (w + 1) * (h + 1) * 2, paint)
    override fun drawVertices(mode: VertexMode, vertexCount: Int, verts: FloatArray, vertOffset: Int, texs: FloatArray?, texOffset: Int, colors: IntArray?, colorOffset: Int, indices: ShortArray?, indexOffset: Int, indexCount: Int, paint: Paint) {
        val step = when (mode) { VertexMode.TRIANGLES -> 3; VertexMode.TRIANGLE_STRIP -> 1; else -> return corners(verts, vertOffset, vertexCount, paint) }
        var area = 0.0; val n = if (indices != null) indexCount else vertexCount / 2
        fun at(i: Int) = vertOffset + 2 * (if (indices != null) indices[indexOffset + i].toInt() and 0xffff else i)
        for (i in 0 until n - 2 step step) { val a = at(i); val b = at(i + 1); val c = at(i + 2); area += abs((verts[b] - verts[a]).toDouble() * (verts[c + 1] - verts[a + 1]) - (verts[c] - verts[a]).toDouble() * (verts[b + 1] - verts[a + 1])) / 2 }
        corners(verts, vertOffset, vertexCount, paint, area)
    }
    private fun corners(at: FloatArray, from: Int, count: Int, p: Paint?, area: Double = -1.0) {
        if (count < 2) return
        r.set(at[from], at[from + 1], at[from], at[from + 1])
        for (i in from until from + count step 2) r.union(at[i], at[i + 1])
        val whole = r.width().toDouble() * r.height()
        add(r.left, r.top, r.right, r.bottom, p, if (area >= 0 && whole > 0) area / whole else 1.0)
    }
    override fun drawPatch(patch: NinePatch, dst: Rect, paint: Paint?) = drawBitmap(patch.bitmap, null, dst, paint)
    override fun drawPatch(patch: NinePatch, dst: RectF, paint: Paint?) = drawBitmap(patch.bitmap, null, dst, paint)
    override fun drawPicture(picture: Picture) = add(0f, 0f, picture.width.toFloat(), picture.height.toFloat(), null)
    override fun drawPicture(picture: Picture, dst: RectF) = add(dst.left, dst.top, dst.right, dst.bottom, null)
    override fun drawPicture(picture: Picture, dst: Rect) = add(dst.left.toFloat(), dst.top.toFloat(), dst.right.toFloat(), dst.bottom.toFloat(), null)

    override fun drawText(text: String, x: Float, y: Float, paint: Paint) = letters(paint.measureText(text), x, y, paint)
    override fun drawText(text: String, start: Int, end: Int, x: Float, y: Float, paint: Paint) = letters(paint.measureText(text, start, end), x, y, paint)
    override fun drawText(text: CharSequence, start: Int, end: Int, x: Float, y: Float, paint: Paint) = letters(paint.measureText(text, start, end), x, y, paint)
    override fun drawText(text: CharArray, index: Int, count: Int, x: Float, y: Float, paint: Paint) = letters(paint.measureText(text, index, count), x, y, paint)
    override fun drawTextRun(text: CharSequence, start: Int, end: Int, contextStart: Int, contextEnd: Int, x: Float, y: Float, isRtl: Boolean, paint: Paint) = letters(paint.measureText(text, start, end), x, y, paint)
    override fun drawTextOnPath(text: String, path: Path, h: Float, v: Float, paint: Paint) = letters(paint.measureText(text), 0f, 0f, paint)
    private fun letters(w: Float, x: Float, y: Float, p: Paint) {
        val l = when (p.textAlign) { Paint.Align.CENTER -> x - w / 2; Paint.Align.RIGHT -> x - w; else -> x }
        if (p.style != Paint.Style.FILL) load.paths++ // outlined letters are shapes, not pictures of letters
        add(l, y - p.textSize, l + w, y + p.textSize / 4, p, 0.6)
    }

    // A layer is a picture of its own, painted once more when it's done.
    override fun saveLayer(bounds: RectF?, paint: Paint?): Int { layer(bounds, paint); return save() }
    @Deprecated("Android's") override fun saveLayer(bounds: RectF?, paint: Paint?, flags: Int): Int { layer(bounds, paint); return save() }
    override fun saveLayer(l: Float, t: Float, r: Float, b: Float, paint: Paint?): Int { layer(RectF(l, t, r, b), paint); return save() }
    override fun saveLayerAlpha(bounds: RectF?, alpha: Int): Int { layer(bounds, null); return save() }
    override fun saveLayerAlpha(l: Float, t: Float, r: Float, b: Float, alpha: Int): Int { layer(RectF(l, t, r, b), null); return save() }
    private fun layer(b: RectF?, p: Paint?) { load.slow++; if (b == null) all(p) else add(b.left, b.top, b.right, b.bottom, p) }
}
