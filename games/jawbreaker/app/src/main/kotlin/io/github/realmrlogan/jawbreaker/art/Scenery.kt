package io.github.realmrlogan.jawbreaker.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import io.github.realmrlogan.jawbreaker.run.Track
import kotlin.math.floor
import kotlin.random.Random

private const val FAR_SPEED = 0.08f
private const val NEAR_SPEED = 0.3f

/** The scrapyard behind and under the machines. The skyline is painted once into tiles that slide at two speeds. */
class Scenery(private val w: Int, private val h: Int) {
    private val sky = shaded().apply {
        shader = LinearGradient(0f, 0f, 0f, h * 0.85f, intArrayOf(0xFF2B2A33.toInt(), 0xFF7A4632.toInt(), 0xFFE08A45.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
    }
    private val sun = shaded().apply {
        shader = RadialGradient(w * 0.68f, h * 0.5f, h * 0.42f, intArrayOf(0xFFFFE2A6.toInt(), 0x88FFB45E.toInt(), 0x00FF9040), floatArrayOf(0.22f, 0.3f, 1f), Shader.TileMode.CLAMP)
    }
    private val tileW = h * 2 // at least one more tile than the screen is wide is drawn
    private val far = tile(::paintRefinery)
    private val near = tile(::paintHeaps)
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private val ground = Path()
    private val dirt = solid(Metal.IRON)
    private val crust = line(Metal.SOOT, 0.42f).apply { strokeCap = Paint.Cap.BUTT }
    private val rail = line(Metal.GUN_LIGHT, 0.2f).apply { strokeCap = Paint.Cap.BUTT }
    private val shine = line(fade(Metal.STEEL_LIGHT, 0.6f), 0.05f).apply { strokeCap = Paint.Cap.BUTT }
    private val buried = listOf(solid(0xFF2E343B.toInt()), solid(0xFF3A2A22.toInt()), solid(0xFF1B1E22.toInt()))
    private val rivet = solid(Metal.STEEL)
    private val cogs = cog(0.8f, 10, 0.2f)
    private val pole = line(Metal.IRON, 0.16f)
    private val flagA = solid(Metal.YELLOW); private val flagB = solid(Metal.SOOT)

    private fun tile(paint: (Canvas, Float, Float) -> Unit): Bitmap =
        Bitmap.createBitmap(tileW, h, Bitmap.Config.ARGB_8888).also { paint(Canvas(it), tileW.toFloat(), h.toFloat()) }

    fun drawBackdrop(c: Canvas, cameraX: Float, metre: Float) {
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sky)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sun)
        slide(c, far, cameraX * metre * FAR_SPEED)
        slide(c, near, cameraX * metre * NEAR_SPEED)
    }

    private fun slide(c: Canvas, tile: Bitmap, offset: Float) {
        var x = -(offset - floor(offset / tileW) * tileW)
        while (x < w) { c.drawBitmap(tile, x, 0f, bitmapPaint); x += tileW }
    }

    /** In world metres, covering [left]..[right] down to [bottom]. */
    fun drawGround(c: Canvas, track: Track, left: Float, right: Float, bottom: Float) {
        ground.rewind()
        var x = floor(left / STEP) * STEP
        ground.moveTo(x, track.groundY(x))
        while (x < right + STEP) { x += STEP; ground.lineTo(x, track.groundY(x)) }
        c.save()
        c.translate(0f, 0.2f)
        c.drawPath(ground, crust)
        c.restore()
        val end = x
        ground.lineTo(end, bottom); ground.lineTo(floor(left / STEP) * STEP, bottom); ground.close()
        c.drawPath(ground, dirt)

        // Scrap pressed into the ground, always the same piece at the same place.
        var i = floor(left / 2.2f).toInt() - 1
        while (i * 2.2f < right + 2) {
            val seed = (i * 7919) and 0x7FFFFFFF
            val px = i * 2.2f + (seed % 13) * 0.1f
            val py = track.groundY(px) + 1.9f + (seed % 7) * 0.55f
            val paint = buried[seed % 3]
            c.save(); c.translate(px, py); c.rotate((seed % 360).toFloat())
            when (seed % 4) {
                0 -> { c.drawPath(cogs, paint); c.drawCircle(0f, 0f, 0.3f, dirt) }
                1 -> c.drawRect(-1.1f, -0.16f, 1.1f, 0.16f, paint)
                2 -> { c.drawCircle(0f, 0f, 0.62f, paint); c.drawCircle(0f, 0f, 0.32f, dirt) }
                else -> c.drawRect(-0.6f, -0.5f, 0.6f, 0.5f, paint)
            }
            c.restore()
            i++
        }

        // Steel plating along the top, riveted every couple of metres.
        x = floor(left / STEP) * STEP
        while (x < right) {
            val a = track.groundY(x); val b = track.groundY(x + STEP)
            c.drawLine(x, a + 0.12f, x + STEP + 0.02f, b + 0.12f, rail)
            c.drawLine(x, a + 0.03f, x + STEP + 0.02f, b + 0.03f, shine)
            x += STEP
        }
        x = floor(left / 1.5f) * 1.5f
        while (x < right) { c.drawCircle(x, track.groundY(x) + 0.13f, 0.055f, rivet); x += 1.5f }
    }

    /** The finish: a gantry with a chequered sign. */
    fun drawFinish(c: Canvas, track: Track) {
        val x = track.finishX; val y = track.groundY(x)
        for (k in 0..1) c.drawLine(x + k * 0.8f, y, x + k * 0.8f, y - 5.4f, pole)
        for (k in 0 until 6) c.drawLine(x, y - k * 0.9f, x + 0.8f, y - (k + 1) * 0.9f, pole)
        for (row in 0 until 3) for (col in 0 until 7) {
            val fx = x - 1.7f + col * 0.6f; val fy = y - 6.6f + row * 0.5f
            c.drawRect(fx, fy, fx + 0.6f, fy + 0.5f, if ((row + col) % 2 == 0) flagA else flagB)
        }
    }

    private fun paintRefinery(c: Canvas, w: Float, h: Float) {
        val rnd = Random(4)
        val p = solid(0xFF5E3B34.toInt()); val thin = line(0xFF5E3B34.toInt(), h * 0.006f)
        val lamp = solid(0xFFFFC070.toInt())
        val base = h * 0.74f
        c.drawRect(0f, base, w, h, p)
        var x = h * 0.02f
        while (x < w - h * 0.2f) {
            val tall = h * (0.16f + rnd.nextFloat() * 0.24f)
            when (rnd.nextInt(4)) {
                0 -> { // chimney
                    c.drawPath(polygon(x, base, x + h * 0.015f, base - tall * 1.25f, x + h * 0.045f, base - tall * 1.25f, x + h * 0.06f, base), p)
                    c.drawCircle(x + h * 0.03f, base - tall * 1.25f, h * 0.005f, lamp)
                    x += h * 0.09f
                }
                1 -> { // storage tank
                    c.drawRoundRect(x, base - tall * 0.6f, x + h * 0.17f, base + 9, h * 0.03f, h * 0.03f, p)
                    c.drawLine(x, base - tall * 0.7f, x + h * 0.17f, base - tall * 0.7f, thin)
                    c.drawLine(x + h * 0.02f, base - tall * 0.7f, x + h * 0.02f, base - tall * 0.5f, thin)
                    c.drawLine(x + h * 0.15f, base - tall * 0.7f, x + h * 0.15f, base - tall * 0.5f, thin)
                    x += h * 0.2f
                }
                2 -> { // crane
                    val top = base - tall * 1.3f
                    c.drawLine(x + h * 0.06f, base, x + h * 0.06f, top, thin); c.drawLine(x + h * 0.09f, base, x + h * 0.09f, top, thin)
                    var y = base
                    while (y > top) { c.drawLine(x + h * 0.06f, y, x + h * 0.09f, y - h * 0.03f, thin); y -= h * 0.03f }
                    c.drawRect(x - h * 0.06f, top - h * 0.012f, x + h * 0.22f, top + h * 0.004f, p)
                    c.drawLine(x + h * 0.19f, top, x + h * 0.19f, top + tall * 0.4f, thin)
                    c.drawCircle(x + h * 0.075f, top - h * 0.018f, h * 0.005f, lamp)
                    x += h * 0.25f
                }
                else -> { // works with a saw-tooth roof
                    for (k in 0 until 3) {
                        val sx = x + k * h * 0.07f
                        c.drawPath(polygon(sx, base, sx, base - tall * 0.65f, sx + h * 0.07f, base - tall * 0.45f, sx + h * 0.07f, base), p)
                        c.drawRect(sx + h * 0.02f, base - tall * 0.3f, sx + h * 0.045f, base - tall * 0.22f, lamp)
                    }
                    x += h * 0.24f
                }
            }
        }
    }

    private fun paintHeaps(c: Canvas, w: Float, h: Float) {
        val rnd = Random(11)
        val shades = listOf(solid(0xFF38292A.toInt()), solid(0xFF433030.toInt()), solid(0xFF302426.toInt()))
        val base = h * 0.84f
        c.drawRect(0f, base, w, h, shades[0])
        for (heap in 0 until 4) {
            val cx = w * (0.13f + heap * 0.25f); val wide = h * (0.18f + rnd.nextFloat() * 0.05f); val tall = h * (0.12f + rnd.nextFloat() * 0.1f)
            c.drawPath(polygon(cx - wide, base + 2, cx - wide * 0.3f, base - tall, cx + wide * 0.25f, base - tall * 0.92f, cx + wide, base + 2), shades[0])
            repeat(26) {
                val t = rnd.nextFloat() * 2 - 1
                val y = base - rnd.nextFloat() * tall * (1 - kotlin.math.abs(t))
                val s = h * (0.012f + rnd.nextFloat() * 0.022f)
                c.save(); c.translate(cx + t * wide, y); c.rotate(rnd.nextFloat() * 180)
                val p = shades[rnd.nextInt(3)]
                when (rnd.nextInt(3)) {
                    0 -> c.drawPath(cog(s, 8, s * 0.25f), p)
                    1 -> c.drawRect(-s * 1.8f, -s * 0.25f, s * 1.8f, s * 0.25f, p)
                    else -> c.drawRect(-s, -s * 0.6f, s, s * 0.6f, p)
                }
                c.restore()
            }
        }
    }

    private companion object { const val STEP = 0.5f }
}
