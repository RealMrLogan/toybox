package io.github.realmrlogan.tanglewick.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.nio.ByteBuffer
import kotlin.math.sqrt

private const val CELL = 2 // the dark is drawn in blocks this many pixels wide
private val BANDS = byteArrayOf(0, 60, 125, 185.toByte(), 226.toByte())

/** The dark in a night maze or a cave, with holes round whatever gives light. As big as the screen, and drawn again every frame. */
class Light(wide: Int, tall: Int) {
    private val w = (wide / CELL + 5) / 4 * 4; private val h = tall / CELL + 2
    private val dark = ByteArray(w * h)
    private val bytes = ByteBuffer.wrap(dark)
    private val picture = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
    private val paint = Paint().apply { isFilterBitmap = false; color = 0xFF120A2E.toInt() }
    private val to = RectF()

    fun clear() = dark.fill(BANDS[4])

    /** A light at [x], [y] pixels from the screen's corner, that reaches [r]. It fades in steps, like the rest of the art. */
    fun hole(x: Float, y: Float, r: Float) {
        val cx = x / CELL; val cy = y / CELL; val far = r / CELL
        val x0 = (cx - far).toInt().coerceAtLeast(0); val x1 = (cx + far).toInt().coerceAtMost(w - 1)
        for (j in (cy - far).toInt().coerceAtLeast(0)..(cy + far).toInt().coerceAtMost(h - 1)) {
            val dy = j + 0.5f - cy; val row = j * w
            for (i in x0..x1) {
                val dx = i + 0.5f - cx; val d = sqrt(dx * dx + dy * dy) / far
                // A chequered edge between two steps, as in old games.
                val soft = d + if ((i + j) and 1 == 0) 0.025f else -0.025f
                val b = if (soft < 0.62f) BANDS[0] else if (soft < 0.75f) BANDS[1] else if (soft < 0.87f) BANDS[2] else if (soft < 1f) BANDS[3] else continue
                if ((b.toInt() and 255) < (dark[row + i].toInt() and 255)) dark[row + i] = b
            }
        }
    }

    fun draw(c: Canvas) {
        bytes.rewind(); picture.copyPixelsFromBuffer(bytes)
        to.set(0f, 0f, (w * CELL).toFloat(), (h * CELL).toFloat())
        c.drawBitmap(picture, null, to, paint)
    }
}
