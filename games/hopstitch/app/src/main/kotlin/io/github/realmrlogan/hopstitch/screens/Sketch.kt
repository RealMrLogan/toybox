package io.github.realmrlogan.hopstitch.screens

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import io.github.realmrlogan.hopstitch.Palette

/** The small flat things that turn up on more than one screen. [d] is the pixels in a dp. */
class Sketch(private val d: Float) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val box = RectF()

    /** A Knit's face [r] across its middle, or only the shape of one if it's still [missing]. */
    fun knit(c: Canvas, x: Float, y: Float, r: Float, wool: Int, missing: Boolean) {
        fill.color = if (missing) MISSING else wool or OPAQUE
        for (s in -1..1 step 2) {
            c.save()
            c.rotate(s * 14f, x, y)
            box.set(x + s * r * 0.42f - r * 0.24f, y - r * 1.72f, x + s * r * 0.42f + r * 0.24f, y - r * 0.4f)
            c.drawRoundRect(box, r * 0.24f, r * 0.24f, fill)
            c.restore()
        }
        c.drawCircle(x, y, r, fill)
        if (missing) return
        line.color = EDGE
        line.strokeWidth = r * 0.1f
        c.drawCircle(x, y, r, line)
        fill.color = Palette.INK
        for (s in -1..1 step 2) c.drawCircle(x + s * r * 0.40f, y - r * 0.05f, r * 0.15f, fill)
        line.color = Palette.INK
        line.strokeWidth = r * 0.11f
        box.set(x - r * 0.2f, y + r * 0.08f, x + r * 0.2f, y + r * 0.4f)
        c.drawArc(box, 20f, 140f, false, line)
    }

    fun button(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        fill.color = color or OPAQUE
        c.drawCircle(x, y, r, fill)
        line.color = Palette.INK
        line.strokeWidth = 2.4f * d
        c.drawCircle(x, y, r, line)
        fill.color = Palette.INK
        for (k in 0..3) c.drawCircle(x + (k % 2 * 2 - 1) * r * 0.3f, y + (k / 2 * 2 - 1) * r * 0.3f, r * 0.14f, fill)
    }

    /** One stitch: two slanting loops that make a V, in a square [s] wide with its corner at [x], [y]. */
    fun stitch(p: Path, x: Float, y: Float, s: Float) {
        for (k in 0..1) {
            val o = if (k == 0) x + s * 0.02f else x + s * 0.98f
            val i = x + s * 0.5f
            p.moveTo(o, y); p.quadTo(i, y + s * 0.25f, i, y + s * 0.62f); p.lineTo(i, y + s * 1.08f); p.quadTo(o, y + s * 0.85f, o, y + s * 0.42f); p.close()
        }
    }

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()
        const val MISSING = 0x553A2A45
        const val EDGE = 0x663A2A45 // so that a cream one shows on cream
    }
}
