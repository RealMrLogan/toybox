package io.github.realmrlogan.gamekit

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** An icon as lines on a 24×24 grid. */
typealias Shape = Path.() -> Unit

/** Icons more than one game uses. */
object Shapes {
    val PLAY: Shape = { moveTo(8f, 5.5f); lineTo(18.5f, 12f); lineTo(8f, 18.5f); close() }
    val AGAIN: Shape = {
        addArc(4.5f, 4.5f, 19.5f, 19.5f, -20f, -290f)
        moveTo(20.5f, 3.5f); lineTo(19.2f, 9.6f); lineTo(13.2f, 8.4f)
    }
    val PAUSE: Shape = { moveTo(8.5f, 5.5f); lineTo(8.5f, 18.5f); moveTo(15.5f, 5.5f); lineTo(15.5f, 18.5f) }
    val HOME: Shape = {
        moveTo(3.5f, 11.5f); lineTo(12f, 4f); lineTo(20.5f, 11.5f)
        moveTo(6.5f, 10.5f); lineTo(6.5f, 19.5f); lineTo(17.5f, 19.5f); lineTo(17.5f, 10.5f)
    }
    /** Out through a door: leaves the game for Toybox. */
    val EXIT: Shape = {
        moveTo(10.5f, 4f); lineTo(4.5f, 4f); lineTo(4.5f, 20f); lineTo(10.5f, 20f)
        moveTo(10f, 12f); lineTo(20.5f, 12f); moveTo(15.5f, 7f); lineTo(20.5f, 12f); lineTo(15.5f, 17f)
    }
    val LOCK: Shape = {
        addRoundRect(5f, 11f, 19f, 20.5f, 2.5f, 2.5f, Path.Direction.CW)
        addArc(8f, 3.5f, 16f, 12f, 180f, 180f); moveTo(8f, 8f); lineTo(8f, 11f); moveTo(16f, 8f); lineTo(16f, 11f)
    }
    private val SPEAKER: Shape = {
        moveTo(3.5f, 9.5f); lineTo(7f, 9.5f); lineTo(11.5f, 5.5f); lineTo(11.5f, 18.5f); lineTo(7f, 14.5f); lineTo(3.5f, 14.5f); close()
    }
    val SOUND: Shape = { SPEAKER(); addArc(10f, 7.5f, 18f, 16.5f, -50f, 100f); addArc(9f, 4f, 22f, 20f, -45f, 90f) }
    val SILENT: Shape = { SPEAKER(); moveTo(15.5f, 9.5f); lineTo(20.5f, 14.5f); moveTo(20.5f, 9.5f); lineTo(15.5f, 14.5f) }
}

/** A [size]px square icon, drawn with a round pen; [filled] paints its insides too. */
class IconDrawable(shape: Shape, color: Int, private val size: Int, filled: Boolean = false) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; strokeWidth = 3f
        style = if (filled) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
    }
    private val path = Path().apply(shape)

    init { setBounds(0, 0, size, size) }

    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size

    override fun draw(c: Canvas) {
        c.save()
        c.translate(bounds.left.toFloat(), bounds.top.toFloat())
        c.scale(bounds.width() / 24f, bounds.width() / 24f)
        c.drawPath(path, p)
        c.restore()
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** Puts a five-pointed star into [path], reusing it. */
fun starPath(path: Path, x: Float, y: Float, r: Float) = path.apply {
    rewind()
    for (i in 0 until 10) {
        val a = Math.PI * i / 5 - Math.PI / 2
        val k = if (i % 2 == 0) r else r * 0.5f
        val px = x + k * kotlin.math.cos(a).toFloat()
        val py = y + k * kotlin.math.sin(a).toFloat()
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
