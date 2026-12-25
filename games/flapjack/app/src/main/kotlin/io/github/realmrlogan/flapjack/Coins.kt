package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Coin shapes. Collection always uses the round hit circle, whatever the shape. */
enum class CoinShape {
    ROUND, STAR, HEART, GEM, HEXAGON, FLOWER, DONUT, MOON, GIFT, COOKIE, BUTTON, SUN, PAW, CLOVER, CANDY, PLANET, RAINBOW
}

// Scratch geometry reused every frame so drawing allocates nothing.
private val path = Path()
private val oval = RectF()

// Gem outline in units of r: flat top, pointed bottom.
private val GEM = floatArrayOf(-0.55f, -0.75f, 0.55f, -0.75f, 0.95f, -0.2f, 0f, 0.95f, -0.95f, -0.2f)
private val GEM_TABLE = floatArrayOf(-0.3f, -0.48f, 0.3f, -0.48f, 0.5f, -0.17f, -0.5f, -0.17f)
// Chips (x, y, radius) in units of r.
private val CHIPS = floatArrayOf(-0.35f, -0.3f, 0.14f, 0.3f, -0.38f, 0.12f, 0.38f, 0.25f, 0.15f, -0.25f, 0.38f, 0.13f, 0.02f, -0.02f, 0.11f)
// Rainbow rings, outside in: fixed so it is always a real rainbow.
private val RINGS = intArrayOf(
    0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFE066.toInt(), 0xFF69DB7C.toInt(), 0xFF4DABF7.toInt(), 0xFFB197FC.toInt(),
)

/** A coin of radius [r] at ([x],[y]) in [look]'s colours and shape. */
fun drawCoin(c: Canvas, x: Float, y: Float, r: Float, look: Cosmetic, p: Paint) {
    val fill = look.color
    val rim = look.accent
    val detail = look.extra
    val width = p.strokeWidth
    val cap = p.strokeCap
    when (look.coinShape) {
        CoinShape.ROUND -> {
            p.color = rim
            c.drawCircle(x, y, r, p)
            p.color = fill
            c.drawCircle(x, y, r * 0.75f, p)
            shine(c, x, y, r, fill, p)
        }
        CoinShape.STAR -> {
            p.color = rim
            drawStar(c, x, y + 0.08f * r, r, 0.5f * r, 5, p)
            p.color = fill
            drawStar(c, x, y + 0.08f * r, 0.66f * r, 0.33f * r, 5, p)
            p.color = mix(fill, Palette.WHITE, 0.6f)
            c.drawCircle(x - 0.12f * r, y - 0.1f * r, 0.12f * r, p)
        }
        CoinShape.HEART -> {
            p.color = rim
            drawHeart(c, x, y, 0.96f * r, p)
            p.color = fill
            drawHeart(c, x, y + 0.04f * r, 0.7f * r, p)
            p.color = mix(fill, Palette.WHITE, 0.6f)
            c.drawCircle(x - 0.38f * r, y - 0.3f * r, 0.13f * r, p)
        }
        CoinShape.GEM -> {
            p.color = rim
            poly(c, x, y, r, GEM, p)
            p.color = fill
            poly(c, x, y, 0.74f * r, GEM, p)
            p.color = mix(fill, Palette.WHITE, 0.45f)
            poly(c, x, y, r, GEM_TABLE, p)
        }
        CoinShape.HEXAGON -> {
            p.color = rim
            drawStar(c, x, y, r, r, 3, p)
            p.color = fill
            drawStar(c, x, y, 0.72f * r, 0.72f * r, 3, p)
            shine(c, x, y, r, fill, p)
        }
        CoinShape.FLOWER -> {
            for (i in 0 until 6) {
                val a = (PI / 3 * i).toFloat()
                val px = x + 0.55f * r * cos(a)
                val py = y + 0.55f * r * sin(a)
                p.color = rim
                c.drawCircle(px, py, 0.44f * r, p)
                p.color = fill
                c.drawCircle(px, py, 0.3f * r, p)
            }
            p.color = detail
            c.drawCircle(x, y, 0.38f * r, p)
        }
        CoinShape.DONUT -> {
            // A real hole: the sky shows through the middle.
            p.style = Paint.Style.STROKE
            p.color = rim
            p.strokeWidth = 0.56f * r
            c.drawCircle(x, y, 0.7f * r, p)
            p.color = fill
            p.strokeWidth = 0.4f * r
            c.drawCircle(x, y, 0.68f * r, p)
            p.color = detail
            p.strokeWidth = 0.1f * r
            p.strokeCap = Paint.Cap.ROUND
            c.drawLine(x + 0.26f * r, y - 0.59f * r, x + 0.42f * r, y - 0.59f * r, p)
            c.drawLine(x + 0.59f * r, y + 0.26f * r, x + 0.59f * r, y + 0.42f * r, p)
            c.drawLine(x - 0.42f * r, y + 0.59f * r, x - 0.26f * r, y + 0.59f * r, p)
            c.drawLine(x - 0.59f * r, y - 0.42f * r, x - 0.59f * r, y - 0.26f * r, p)
        }
        CoinShape.MOON -> {
            crescent(x + 0.1f * r, y, 0.92f * r)
            p.color = fill
            c.drawPath(path, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.13f * r
            p.color = rim
            c.drawPath(path, p)
        }
        CoinShape.GIFT -> {
            p.color = rim
            c.drawRoundRect(x - 0.76f * r, y - 0.7f * r, x + 0.76f * r, y + 0.8f * r, 0.22f * r, 0.22f * r, p)
            p.color = fill
            c.drawRoundRect(x - 0.6f * r, y - 0.54f * r, x + 0.6f * r, y + 0.64f * r, 0.14f * r, 0.14f * r, p)
            p.color = detail
            c.drawRect(x - 0.13f * r, y - 0.7f * r, x + 0.13f * r, y + 0.8f * r, p)
            c.drawRect(x - 0.76f * r, y - 0.08f * r, x + 0.76f * r, y + 0.18f * r, p)
            c.drawCircle(x - 0.2f * r, y - 0.76f * r, 0.17f * r, p)
            c.drawCircle(x + 0.2f * r, y - 0.76f * r, 0.17f * r, p)
        }
        CoinShape.COOKIE -> {
            p.color = rim
            c.drawCircle(x, y, r, p)
            p.color = fill
            c.drawCircle(x, y, 0.84f * r, p)
            p.color = detail
            for (i in CHIPS.indices step 3) c.drawCircle(x + CHIPS[i] * r, y + CHIPS[i + 1] * r, CHIPS[i + 2] * r, p)
        }
        CoinShape.BUTTON -> {
            p.color = rim
            c.drawCircle(x, y, r, p)
            p.color = fill
            c.drawCircle(x, y, 0.82f * r, p)
            p.color = detail
            c.drawCircle(x - 0.22f * r, y - 0.22f * r, 0.13f * r, p)
            c.drawCircle(x + 0.22f * r, y - 0.22f * r, 0.13f * r, p)
            c.drawCircle(x - 0.22f * r, y + 0.22f * r, 0.13f * r, p)
            c.drawCircle(x + 0.22f * r, y + 0.22f * r, 0.13f * r, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.08f * r
            p.color = rim
            c.drawCircle(x, y, 0.62f * r, p)
        }
        CoinShape.SUN -> {
            p.color = rim
            drawStar(c, x, y, r, 0.68f * r, 12, p)
            p.color = fill
            c.drawCircle(x, y, 0.62f * r, p)
            shine(c, x, y, 0.85f * r, fill, p)
        }
        CoinShape.PAW -> {
            p.color = rim
            c.drawCircle(x, y, r, p)
            p.color = fill
            c.drawCircle(x, y, 0.84f * r, p)
            p.color = detail
            oval.set(x - 0.36f * r, y - 0.02f * r, x + 0.36f * r, y + 0.54f * r)
            c.drawOval(oval, p)
            c.drawCircle(x - 0.5f * r, y - 0.08f * r, 0.14f * r, p)
            c.drawCircle(x - 0.19f * r, y - 0.36f * r, 0.16f * r, p)
            c.drawCircle(x + 0.19f * r, y - 0.36f * r, 0.16f * r, p)
            c.drawCircle(x + 0.5f * r, y - 0.08f * r, 0.14f * r, p)
        }
        CoinShape.CLOVER -> { // four hearts meeting in the middle, on a stem
            p.color = rim
            c.drawRoundRect(x - 0.08f * r, y, x + 0.08f * r, y + r, 0.08f * r, 0.08f * r, p)
            val save = c.save()
            c.rotate(45f, x, y)
            for (pass in 0 until 2) {
                p.color = if (pass == 0) rim else fill
                for (i in 0 until 4) {
                    drawHeart(c, x, y - 0.52f * r, (if (pass == 0) 0.48f else 0.34f) * r, p)
                    c.rotate(90f, x, y)
                }
            }
            c.restoreToCount(save)
        }
        CoinShape.CANDY -> { // wrapped sweet, tilted
            val save = c.save()
            c.rotate(-25f, x, y)
            p.color = rim // twisted ends
            for (i in 0 until 2) {
                val s = if (i == 0) -r else r
                path.reset()
                path.moveTo(x + 0.4f * s, y); path.lineTo(x + s, y - 0.46f * r); path.lineTo(x + 0.84f * s, y); path.lineTo(x + s, y + 0.46f * r)
                path.close()
                c.drawPath(path, p)
            }
            c.drawCircle(x, y, 0.64f * r, p)
            p.color = fill
            c.drawCircle(x, y, 0.52f * r, p)
            p.color = detail
            c.drawRoundRect(x - 0.3f * r, y - 0.4f * r, x - 0.14f * r, y + 0.4f * r, 0.08f * r, 0.08f * r, p)
            c.drawRoundRect(x + 0.14f * r, y - 0.4f * r, x + 0.3f * r, y + 0.4f * r, 0.08f * r, 0.08f * r, p)
            c.restoreToCount(save)
        }
        CoinShape.PLANET -> { // ring over the planet, then the planet's top half over the back of the ring
            p.color = detail
            c.drawCircle(x, y, 0.66f * r, p)
            p.color = fill
            c.drawCircle(x, y, 0.55f * r, p)
            val save = c.save()
            c.rotate(-20f, x, y)
            p.color = rim
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.17f * r
            oval.set(x - 0.92f * r, y - 0.24f * r, x + 0.92f * r, y + 0.24f * r)
            c.drawOval(oval, p)
            p.style = Paint.Style.FILL
            c.clipRect(x - r, y - r, x + r, y)
            p.color = detail
            c.drawCircle(x, y, 0.66f * r, p)
            p.color = fill
            c.drawCircle(x, y, 0.55f * r, p)
            p.color = mix(fill, Palette.WHITE, 0.6f)
            c.drawCircle(x - 0.2f * r, y - 0.28f * r, 0.12f * r, p)
            c.restoreToCount(save)
        }
        CoinShape.RAINBOW -> {
            for (i in RINGS.indices) {
                p.color = RINGS[i]
                c.drawCircle(x, y, (1f - 0.14f * i) * r, p)
            }
            p.color = fill
            c.drawCircle(x, y, 0.16f * r, p)
        }
    }
    p.style = Paint.Style.FILL
    p.strokeWidth = width
    p.strokeCap = cap
}

/** The classic coin highlight: a light rounded bar upper left. */
private fun shine(c: Canvas, x: Float, y: Float, r: Float, fill: Int, p: Paint) {
    p.color = mix(fill, Palette.WHITE, 0.6f)
    c.drawRoundRect(x - 0.45f * r, y - 0.6f * r, x - 0.05f * r, y + 0.1f * r, 0.2f * r, 0.2f * r, p)
}

/** Star with [points] tips at [outer], dips at [inner], first tip straight up. inner == outer gives a regular (2 × points)-gon. */
internal fun drawStar(c: Canvas, x: Float, y: Float, outer: Float, inner: Float, points: Int, p: Paint) {
    path.reset()
    for (i in 0 until points * 2) {
        val a = (-PI / 2 + PI * i / points).toFloat()
        val rad = if (i % 2 == 0) outer else inner
        if (i == 0) path.moveTo(x + rad * cos(a), y + rad * sin(a)) else path.lineTo(x + rad * cos(a), y + rad * sin(a))
    }
    path.close()
    c.drawPath(path, p)
}

/** Heart filling about a circle of radius [s] at ([x],[y]). */
internal fun drawHeart(c: Canvas, x: Float, y: Float, s: Float, p: Paint) {
    c.drawCircle(x - 0.48f * s, y - 0.3f * s, 0.52f * s, p)
    c.drawCircle(x + 0.48f * s, y - 0.3f * s, 0.52f * s, p)
    path.reset()
    path.moveTo(x - 0.48f * s, y - 0.3f * s)
    path.lineTo(x + 0.48f * s, y - 0.3f * s)
    path.lineTo(x + 0.855f * s, y + 0.06f * s) // where the sides leave the circles, so the outline has no kink
    path.lineTo(x, y + 0.95f * s)
    path.lineTo(x - 0.855f * s, y + 0.06f * s)
    path.close()
    c.drawPath(path, p)
}

/** Closed polygon from (x, y) pairs in units of [s]. */
private fun poly(c: Canvas, x: Float, y: Float, s: Float, pts: FloatArray, p: Paint) {
    path.reset()
    path.moveTo(x + pts[0] * s, y + pts[1] * s)
    for (i in 2 until pts.size step 2) path.lineTo(x + pts[i] * s, y + pts[i + 1] * s)
    path.close()
    c.drawPath(path, p)
}

/** Crescent opening right: circle of radius [s] minus a circle 0.85s offset 0.5s right; arc angles from their intersections. */
private fun crescent(x: Float, y: Float, s: Float) {
    path.reset()
    oval.set(x - s, y - s, x + s, y + s)
    path.arcTo(oval, 58.2f, 243.6f, true)
    val cx = x + 0.5f * s
    oval.set(cx - 0.85f * s, y - 0.85f * s, cx + 0.85f * s, y + 0.85f * s)
    path.arcTo(oval, -88.15f, -183.7f, false)
    path.close()
}
