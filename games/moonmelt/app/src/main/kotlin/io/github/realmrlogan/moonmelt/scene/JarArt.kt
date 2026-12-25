package io.github.realmrlogan.moonmelt.scene

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import io.github.realmrlogan.moonmelt.Palette
import io.github.realmrlogan.moonmelt.fade
import io.github.realmrlogan.moonmelt.lift
import io.github.realmrlogan.moonmelt.play.Jar
import io.github.realmrlogan.moonmelt.play.LINE
import io.github.realmrlogan.moonmelt.play.RIM
import io.github.realmrlogan.moonmelt.play.Tint
import kotlin.math.hypot

private const val THICK = 0.30f
private const val MARGIN = 0.9f

/**
 * A jar, painted once for its size: [back] goes behind the animals and [front] over them.
 * Both cover the jar with [MARGIN] all round; [left] and [top] are where they start, from the middle of the floor.
 */
class JarArt(val jar: Jar, val tint: Tint, val unit: Float, val afloat: Boolean) {
    private val wide = jar.widest + MARGIN
    val left = -wide * unit
    val top = if (afloat) -MARGIN * unit else -(RIM + MARGIN) * unit
    private val w = (2 * wide * unit).toInt().coerceAtLeast(1)
    private val h = ((RIM + 2 * MARGIN) * unit).toInt().coerceAtLeast(1)
    val back = paint(::paintBack)
    val front = paint(::paintFront)

    private fun paint(draw: (Canvas) -> Unit) = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { b ->
        val c = Canvas(b)
        c.scale(unit, if (afloat) unit else -unit); c.translate(wide, if (afloat) MARGIN else -(RIM + MARGIN))
        draw(c); b.prepareToDraw()
    }

    /** The outline, [out] units outside the inner wall. */
    private fun outline(out: Float) = Path().apply {
        val q = jar.walls
        for (i in q.indices step 2) {
            val a = maxOf(0, i - 2); val b = minOf(q.size - 2, i + 2)
            val dx = q[b] - q[a]; val dy = q[b + 1] - q[a + 1]; val l = hypot(dx, dy)
            val x = q[i] + dy / l * out; val y = q[i + 1] - dx / l * out
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }

    private fun down(alpha: Int, pale: Float = 0f) = Palette.of(tint).let { t -> LinearGradient(0f, RIM, 0f, 0f, IntArray(t.size) { lift(t[it], pale).fade(alpha) }, null, Shader.TileMode.CLAMP) }

    private fun paintBack(c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val inside = outline(THICK * 0.6f).apply { close() }
        p.color = 0x59100A30; c.drawPath(inside, p)
        p.shader = down(34); c.drawPath(inside, p); p.shader = null
        // Light coming off the outside.
        p.style = Paint.Style.STROKE; p.strokeWidth = THICK * 1.6f; p.shader = down(90); p.maskFilter = BlurMaskFilter(0.42f, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(outline(THICK * 0.5f), p); p.maskFilter = null; p.shader = null
        // The line.
        p.color = 0x66FFFFFF; p.strokeWidth = 0.05f; p.strokeCap = Paint.Cap.ROUND; p.pathEffect = DashPathEffect(floatArrayOf(0.22f, 0.3f), 0f)
        c.drawLine(-jar.mouth + 0.25f, LINE, jar.mouth - 0.25f, LINE, p)
        p.pathEffect = null; p.color = 0x40FFFFFF; p.strokeWidth = 0.07f; c.drawOval(-jar.mouth - THICK * 0.6f, RIM - 0.22f, jar.mouth + THICK * 0.6f, RIM + 0.22f, p)
    }

    private fun paintFront(c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        p.strokeWidth = THICK; p.shader = down(150); c.drawPath(outline(THICK / 2), p)
        p.strokeWidth = THICK * 0.16f; p.shader = down(235, 0.55f); c.drawPath(outline(THICK * 0.92f), p)
        p.strokeWidth = THICK * 0.12f; p.shader = down(150, 0.5f); c.drawPath(outline(0.02f), p); p.shader = null
        // The lip.
        p.strokeWidth = THICK * 1.25f; p.color = Palette.of(tint)[0].fade(220)
        for (s in -1..1 step 2) c.drawLine(s * (jar.mouth + THICK * 0.45f), RIM - 0.02f, s * (jar.mouth + THICK * 0.8f), RIM + 0.05f, p)
        // Gleams: long down the left, short down the right.
        p.maskFilter = BlurMaskFilter(0.05f, BlurMaskFilter.Blur.NORMAL)
        p.strokeWidth = 0.17f; p.color = 0x66FFFFFF; c.drawPath(along(3f, 9.2f, -1f, 0.45f), p)
        p.strokeWidth = 0.1f; p.color = 0x4DFFFFFF; c.drawPath(along(6.4f, 9.4f, 1f, 0.34f), p)
    }

    /** Follows the left (-1) or right (1) wall from one height to another, a little way in. */
    private fun along(from: Float, to: Float, side: Float, inset: Float) = Path().apply {
        val q = jar.walls
        for (n in 0..20) {
            val y = from + (to - from) * n / 20
            var i = 0
            while (i < q.size - 4 && q[i + 3] > y) i += 2 // down the left wall to y
            val k = ((q[i + 1] - y) / (q[i + 1] - q[i + 3]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
            val x = -side * (q[i] + (q[i + 2] - q[i]) * k) - side * inset
            if (n == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
}
