package io.github.realmrlogan.moonmelt.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import kotlin.math.abs

/** The Moon, as much of it lit as [full] says: 0 is new, 1 is full. It grows from the right. */
class MoonPhase {
    private val dark = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(0xE8261C58.toInt(), PorterDuff.Mode.SRC_ATOP) }
    private val bright = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val at = RectF(); private val lit = Path(); private val edge = RectF()
    private var drawn = -1f

    fun draw(c: Canvas, moon: Bitmap, x: Float, y: Float, r: Float, full: Float) {
        at.set(-r * ROOM, -r * ROOM, r * ROOM, r * ROOM)
        c.save(); c.translate(x, y)
        if (full < 0.999f) c.drawBitmap(moon, null, at, dark)
        if (full > 0.001f) {
            if (full < 0.999f) { if (drawn != full) shape(full); c.scale(r, r); c.clipPath(lit); c.scale(1 / r, 1 / r) }
            c.drawBitmap(moon, null, at, bright)
        }
        c.restore()
    }

    private fun shape(full: Float) {
        drawn = full
        val k = 1 - 2 * full
        lit.rewind()
        edge.set(-1.1f, -1.1f, 1.1f, 1.1f); lit.addArc(edge, -90f, 180f)
        edge.set(-abs(k), -1f, abs(k), 1f); lit.arcTo(edge, 90f, if (k > 0) -180f else 180f)
        lit.close()
    }
}
