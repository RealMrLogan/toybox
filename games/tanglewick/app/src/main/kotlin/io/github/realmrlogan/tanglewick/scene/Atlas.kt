package io.github.realmrlogan.tanglewick.scene

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF

/** Pixels to a tile. */
const val TILE = 16

/** One small picture's place on the sheet. [ox] and [oy] are how far in from its cell's corner it was before it was trimmed. */
class Sprite(val x: Int, val y: Int, val w: Int, val h: Int, val ox: Int, val oy: Int) {
    /** The same without its cell's first [rows] rows: a head under a hat. */
    fun below(rows: Int): Sprite { val cut = (rows - oy).coerceIn(0, h - 1); return Sprite(x, y + cut, w, h - cut, ox, oy + cut) }
}

/** Every small picture in the game, on one sheet so that the graphics chip needn't switch. For the main thread. */
class Atlas(assets: AssetManager) {
    val sheet: Bitmap = assets.picture("sprites")
    private val byName = HashMap<String, Sprite>(2048)
    private val src = Rect(); private val dst = RectF()
    val paint = Paint().apply { isFilterBitmap = false }

    init {
        assets.open("art/sprites.txt").bufferedReader().forEachLine { l ->
            val p = l.split(' ')
            if (p.size == 7) byName[p[0]] = Sprite(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p[5].toInt(), p[6].toInt())
        }
        sheet.prepareToDraw()
    }

    /** Look pictures up before a run, not while one draws. */
    operator fun get(name: String): Sprite = byName[name] ?: error("No picture called $name")
    fun find(name: String): Sprite? = byName[name]
    fun row(name: String, n: Int) = Array(n) { get("$name$it") }

    /** With its trimmed corner at [x], [y], [k] times its size. */
    fun put(c: Canvas, s: Sprite, x: Float, y: Float, k: Float = 1f, p: Paint = paint) {
        src.set(s.x, s.y, s.x + s.w, s.y + s.h); dst.set(x, y, x + s.w * k, y + s.h * k)
        c.drawBitmap(sheet, src, dst, p)
    }

    /** Its feet in the middle at [x], [y]. */
    fun stand(c: Canvas, s: Sprite, x: Float, y: Float, k: Float = 1f, p: Paint = paint) = put(c, s, x - s.w * k / 2, y - s.h * k, k, p)

    fun middle(c: Canvas, s: Sprite, x: Float, y: Float, k: Float = 1f, p: Paint = paint) = put(c, s, x - s.w * k / 2, y - s.h * k / 2, k, p)

    /** Part of a cell whose feet are at [ax], [ay] in it, standing at [x], [y] and perhaps turned to the left. */
    fun cell(c: Canvas, s: Sprite, x: Float, y: Float, ax: Int, ay: Int, left: Boolean = false, p: Paint = paint) {
        if (!left) { put(c, s, x + s.ox - ax, y + s.oy - ay, 1f, p); return }
        c.save(); c.translate(x, 0f); c.scale(-1f, 1f)
        put(c, s, (s.ox - ax).toFloat(), y + s.oy - ay, 1f, p)
        c.restore()
    }

    /** Stretches a frame whose corners are [CORNER] pixels square over a rectangle, [k] times its size. */
    fun frame(c: Canvas, s: Sprite, l: Float, t: Float, r: Float, b: Float, k: Float, p: Paint = paint) {
        val e = CORNER * k
        for (j in 0..2) for (i in 0..2) {
            src.set(s.x + i * CORNER, s.y + j * CORNER, s.x + (i + 1) * CORNER, s.y + (j + 1) * CORNER)
            dst.set(if (i == 0) l else if (i == 1) l + e else r - e, if (j == 0) t else if (j == 1) t + e else b - e, if (i == 0) l + e else if (i == 1) r - e else r, if (j == 0) t + e else if (j == 1) b - e else b)
            if (dst.width() > 0 && dst.height() > 0) c.drawBitmap(sheet, src, dst, p)
        }
    }
}
private const val CORNER = 8

fun AssetManager.picture(name: String): Bitmap = open("art/$name.webp").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false }) }!!
