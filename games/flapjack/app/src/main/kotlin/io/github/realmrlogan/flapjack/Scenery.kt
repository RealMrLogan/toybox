package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** What decorates a background's sky. Purely visual. */
enum class Scenery {
    MOON, SUN, SUNSET, SNOW, BUBBLES, RAINBOW, LEAVES, BALLOONS, CANDY, CITY, FIREFLIES, AURORA, KITES, SPACE,
    RAIN, MEADOW, VOLCANO, CASTLE, FIREWORKS
}

// Scratch shapes: drawSkyDecor runs every frame and must not allocate.
private val path = Path()
private val oval = RectF()

// Data rows: x as a fraction of the sky width, then y and sizes in design px (sky = 704 px tall).
private val STARS = floatArrayOf(
    220 / 1280f, 120f, 3.5f, 600 / 1280f, 210f, 3f, 1180 / 1280f, 300f, 3.5f,
    860 / 1280f, 90f, 3f, 142 / 1280f, 92f, 3.5f, 361 / 1280f, 181f, 3f,
)
private val MORE_STARS = floatArrayOf(
    0.05f, 260f, 3f, 0.30f, 330f, 4f, 0.46f, 60f, 3f, 0.52f, 360f, 2.5f, 0.62f, 150f, 4f, 0.80f, 420f, 3f,
    0.93f, 80f, 4f, 0.40f, 450f, 3f, 0.12f, 400f, 2.5f, 0.70f, 330f, 2.5f, 0.88f, 210f, 3f, 0.24f, 240f, 3.5f,
)
// Bright colours shared by balloons, lollipops, sprinkles, kites and the rainbow (red → purple).
private val BRIGHT = intArrayOf(
    0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFE066.toInt(), 0xFF69DB7C.toInt(), 0xFF4DABF7.toInt(), 0xFFB197FC.toInt(),
)
private val SNOW_DOTS = floatArrayOf(
    0.06f, 90f, 10f, 0.18f, 250f, 8f, 0.27f, 120f, 12f, 0.36f, 330f, 9f, 0.44f, 200f, 11f, 0.55f, 90f, 8f,
    0.60f, 300f, 12f, 0.70f, 170f, 9f, 0.80f, 380f, 10f, 0.90f, 120f, 12f, 0.96f, 290f, 8f, 0.12f, 420f, 11f,
    0.50f, 430f, 9f, 0.74f, 460f, 8f,
)
private val SNOW_FLAKES = floatArrayOf(0.22f, 190f, 30f, 0.66f, 110f, 26f, 0.86f, 260f, 30f)
private val BUBBLES = floatArrayOf(
    0.10f, 420f, 36f, 0.16f, 300f, 16f, 0.22f, 160f, 26f, 0.40f, 380f, 20f, 0.47f, 240f, 40f, 0.58f, 110f, 18f,
    0.70f, 330f, 30f, 0.82f, 180f, 22f, 0.90f, 400f, 14f, 0.94f, 90f, 28f,
)
private val LEAVES = floatArrayOf(
    0.07f, 120f, 30f, 0.20f, 300f, -40f, 0.30f, 90f, 70f, 0.39f, 220f, 10f, 0.50f, 400f, -60f, 0.58f, 140f, 45f,
    0.68f, 290f, -20f, 0.78f, 100f, 80f, 0.86f, 370f, 25f, 0.94f, 210f, -50f, 0.12f, 440f, 60f, 0.46f, 60f, -30f,
)
private val BALLOONS = floatArrayOf(0.08f, 210f, 0.24f, 330f, 0.40f, 170f, 0.60f, 300f, 0.76f, 150f, 0.92f, 280f)
private val LOLLIPOPS = floatArrayOf(0.12f, 330f, 54f, 0.38f, 250f, 64f, 0.66f, 360f, 50f, 0.90f, 270f, 60f)
// Sprinkles: x, y, direction (0 = flat, 1 = rising, 2 = falling).
private val SPRINKLES = floatArrayOf(
    0.05f, 120f, 1f, 0.20f, 60f, 0f, 0.26f, 170f, 2f, 0.47f, 90f, 1f, 0.53f, 170f, 0f, 0.58f, 60f, 2f,
    0.76f, 110f, 0f, 0.80f, 200f, 1f, 0.97f, 120f, 2f, 0.30f, 40f, 1f, 0.70f, 30f, 2f, 0.12f, 220f, 0f,
)
private val SPRINKLE_DIR = floatArrayOf(1f, 0f, 0.7f, -0.7f, 0.7f, 0.7f)
// Buildings: left, right (width fractions), roof y.
private val BUILDINGS = floatArrayOf(
    0.00f, 0.09f, 330f, 0.08f, 0.17f, 240f, 0.17f, 0.24f, 400f, 0.23f, 0.33f, 290f, 0.35f, 0.43f, 360f,
    0.42f, 0.52f, 200f, 0.55f, 0.62f, 320f, 0.61f, 0.71f, 250f, 0.72f, 0.80f, 380f, 0.79f, 0.88f, 280f, 0.90f, 1.00f, 340f,
)
private val WINDOWS = floatArrayOf(
    0.125f, 280f, 0.125f, 340f, 0.28f, 330f, 0.28f, 390f, 0.47f, 240f, 0.47f, 300f, 0.47f, 360f,
    0.665f, 290f, 0.665f, 350f, 0.835f, 320f, 0.835f, 380f, 0.95f, 390f,
)
private val FIREFLIES = floatArrayOf(
    0.08f, 300f, 0.17f, 180f, 0.28f, 400f, 0.37f, 260f, 0.48f, 140f, 0.56f, 350f, 0.66f, 220f, 0.75f, 430f,
    0.84f, 150f, 0.93f, 320f,
)
// Kites: x, y, size, colour index.
private val KITES = floatArrayOf(0.22f, 150f, 60f, 0f, 0.55f, 250f, 48f, 4f, 0.82f, 120f, 56f, 3f)
private val RAINDROPS = floatArrayOf(
    0.05f, 260f, 0.11f, 400f, 0.17f, 310f, 0.23f, 220f, 0.29f, 440f, 0.35f, 340f, 0.41f, 250f, 0.47f, 410f, 0.53f, 300f,
    0.59f, 450f, 0.65f, 260f, 0.71f, 370f, 0.77f, 290f, 0.83f, 430f, 0.89f, 330f, 0.95f, 240f,
)
// Tall flowers: x, y of the head, petal ring radius, colour index.
private val FLOWERS = floatArrayOf(
    0.07f, 400f, 34f, 0f, 0.21f, 300f, 42f, 2f, 0.35f, 430f, 32f, 5f, 0.52f, 340f, 40f, 0f, 0.67f, 420f, 34f, 1f, 0.80f, 290f, 42f, 5f, 0.94f, 390f, 36f, 2f,
)
private val EMBERS = floatArrayOf(
    0.44f, 150f, 8f, 0.50f, 70f, 6f, 0.55f, 180f, 7f, 0.68f, 90f, 8f, 0.74f, 190f, 6f, 0.80f, 130f, 7f, 0.38f, 250f, 6f, 0.86f, 260f, 6f, 0.62f, 40f, 6f,
)
// Castle towers, back to front: centre x and half width in design px from the castle's middle, top y, then 1 for a pointed roof.
private val TOWERS = floatArrayOf(
    0f, 62f, 220f, 1f, -120f, 46f, 320f, 1f, 120f, 46f, 320f, 1f, -230f, 40f, 370f, 1f, 230f, 40f, 370f, 1f, 0f, 270f, 466f, 0f,
)
// Fireworks: x, y, size, colour index.
private val BURSTS = floatArrayOf(0.12f, 190f, 90f, 0f, 0.34f, 330f, 70f, 4f, 0.50f, 140f, 110f, 2f, 0.72f, 300f, 80f, 3f, 0.88f, 130f, 95f, 5f)
// Directions of a firework's ten rays, and of a flower's six petals.
private val RAY_X = FloatArray(10) { i -> kotlin.math.cos(i * Math.PI / 5).toFloat() }
private val RAY_Y = FloatArray(10) { i -> kotlin.math.sin(i * Math.PI / 5).toFloat() }
private val PETAL_X = FloatArray(6) { i -> kotlin.math.cos(i * Math.PI / 3).toFloat() }
private val PETAL_Y = FloatArray(6) { i -> kotlin.math.sin(i * Math.PI / 3).toFloat() }

/** Fluffy cloud centred at ([x],[y]), [s] px per design px. */
private fun cloud(c: Canvas, x: Float, y: Float, s: Float, p: Paint) {
    c.drawCircle(x - 42 * s, y, 30 * s, p)
    c.drawCircle(x, y - 16 * s, 44 * s, p)
    c.drawCircle(x + 42 * s, y, 30 * s, p)
    c.drawRect(x - 42 * s, y, x + 42 * s, y + 30 * s, p) // level with the side puffs: one flat bottom edge
}

private fun alpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a shl 24)

private fun stars(c: Canvas, data: FloatArray, l: Float, t: Float, w: Float, m: Float, p: Paint) {
    for (i in data.indices step 3) c.drawCircle(l + data[i] * w, t + data[i + 1] * m, data[i + 2] * m, p)
}

/**
 * Decorations for [look]'s sky inside ([l],[t])–([r],[b]), the area above the ground. Call after filling the sky
 * colour and before hills. Sizes scale with the sky height (design: 704 px), positions with its width.
 * Called every frame in the game: keep it to a few dozen primitives and allocate nothing.
 */
fun drawSkyDecor(c: Canvas, l: Float, t: Float, r: Float, b: Float, look: Cosmetic, p: Paint) {
    val m = (b - t) / 704f
    val w = r - l
    val sky = look.color
    val save = c.save()
    c.clipRect(l, t, r, b)
    when (look.scenery) {
        Scenery.MOON -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            p.color = Palette.MOON
            c.drawCircle(r - 200 * m, t + 170 * m, 40 * m, p)
            p.color = sky // crescent: cut with the sky colour
            c.drawCircle(r - 178 * m, t + 160 * m, 40 * m, p)
        }
        Scenery.SUN -> {
            val x = l + 0.82f * w
            p.color = mix(sky, Palette.SUN, 0.35f)
            c.drawCircle(x, t + 140 * m, 96 * m, p)
            p.color = Palette.SUN
            c.drawCircle(x, t + 140 * m, 66 * m, p)
            p.color = look.extra
            cloud(c, l + 0.15f * w, t + 140 * m, m, p)
            cloud(c, l + 0.45f * w, t + 250 * m, 1.2f * m, p)
            cloud(c, l + 0.72f * w, t + 380 * m, 0.9f * m, p)
        }
        Scenery.SUNSET -> {
            val x = l + 0.5f * w
            val y = t + 610 * m
            p.color = Palette.MUTED
            for (i in 0 until 9 step 3) c.drawCircle(l + STARS[i] * w, t + STARS[i + 1] * m, 1.4f * STARS[i + 2] * m, p)
            p.color = mix(sky, look.extra, 0.2f)
            c.drawCircle(x, y, 350 * m, p)
            p.color = mix(sky, look.extra, 0.45f)
            c.drawCircle(x, y, 280 * m, p)
            p.color = look.extra
            c.drawCircle(x, y, 210 * m, p)
            p.color = mix(sky, Palette.WHITE, 0.3f)
            c.drawRoundRect(l + 0.08f * w, t + 250 * m, l + 0.08f * w + 220 * m, t + 272 * m, 11 * m, 11 * m, p)
            c.drawRoundRect(l + 0.62f * w, t + 190 * m, l + 0.62f * w + 260 * m, t + 214 * m, 12 * m, 12 * m, p)
            c.drawRoundRect(x - 260 * m, t + 470 * m, x + 40 * m, t + 494 * m, 12 * m, 12 * m, p)
        }
        Scenery.SNOW -> {
            p.color = look.extra
            stars(c, SNOW_DOTS, l, t, w, m, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 7 * m
            for (i in SNOW_FLAKES.indices step 3) {
                val x = l + SNOW_FLAKES[i] * w
                val y = t + SNOW_FLAKES[i + 1] * m
                val s = SNOW_FLAKES[i + 2] * m
                c.drawLine(x - s, y, x + s, y, p)
                c.drawLine(x - 0.5f * s, y - 0.87f * s, x + 0.5f * s, y + 0.87f * s, p)
                c.drawLine(x + 0.5f * s, y - 0.87f * s, x - 0.5f * s, y + 0.87f * s, p)
            }
        }
        Scenery.BUBBLES -> {
            p.color = alpha(look.extra, 0x22) // light rays from the surface
            path.reset()
            for (k in 0 until 3) {
                val x = l + (0.15f + 0.33f * k) * w
                path.moveTo(x, t); path.lineTo(x + 70 * m, t)
                path.lineTo(x + 170 * m, b); path.lineTo(x + 40 * m, b); path.close()
            }
            c.drawPath(path, p)
            p.color = look.extra
            p.style = Paint.Style.STROKE
            p.strokeWidth = 5 * m
            stars(c, BUBBLES, l, t, w, m, p)
            p.style = Paint.Style.FILL
            for (i in BUBBLES.indices step 3) {
                val rad = BUBBLES[i + 2] * m
                if (BUBBLES[i + 2] >= 24f) c.drawCircle(l + BUBBLES[i] * w - 0.35f * rad, t + BUBBLES[i + 1] * m - 0.35f * rad, 0.25f * rad, p)
            }
        }
        Scenery.RAINBOW -> {
            val x = l + 0.5f * w
            val y = t + 600 * m
            p.style = Paint.Style.STROKE
            p.strokeWidth = 31 * m
            for (k in BRIGHT.indices) {
                val rad = (340 - 30 * k) * m
                p.color = BRIGHT[k]
                oval.set(x - rad, y - rad, x + rad, y + rad)
                c.drawArc(oval, 180f, 180f, false, p)
            }
            p.style = Paint.Style.FILL
            p.color = look.extra
            cloud(c, x - 265 * m, y - 10 * m, 1.5f * m, p)
            cloud(c, x + 265 * m, y - 10 * m, 1.5f * m, p)
        }
        Scenery.LEAVES -> {
            for (i in LEAVES.indices step 3) {
                val x = l + LEAVES[i] * w
                val y = t + LEAVES[i + 1] * m
                p.color = when ((i / 3) % 4) { 0 -> look.extra; 1 -> Palette.SUN_DEEP; 2 -> 0xFFC0392B.toInt(); else -> 0xFFF08A24.toInt() }
                c.save()
                c.rotate(LEAVES[i + 2], x, y)
                path.reset() // pointed leaf on a short stem
                path.moveTo(x - 28 * m, y); path.quadTo(x, y - 30 * m, x + 28 * m, y); path.quadTo(x, y + 30 * m, x - 28 * m, y); path.close()
                c.drawPath(path, p)
                c.drawRect(x - 40 * m, y - 2 * m, x - 24 * m, y + 2 * m, p)
                c.restore()
            }
        }
        Scenery.BALLOONS -> {
            p.color = look.extra
            cloud(c, l + 0.32f * w, t + 470 * m, m, p)
            cloud(c, l + 0.85f * w, t + 440 * m, 0.8f * m, p)
            val string = mix(sky, 0xFF000000.toInt(), 0.35f)
            for (i in BALLOONS.indices step 2) {
                val x = l + BALLOONS[i] * w
                val y = t + BALLOONS[i + 1] * m
                p.color = string
                c.drawRect(x - 1.5f * m, y + 54 * m, x + 1.5f * m, y + 150 * m, p)
                p.color = BRIGHT[i / 2]
                oval.set(x - 44 * m, y - 54 * m, x + 44 * m, y + 54 * m)
                c.drawOval(oval, p)
                c.drawCircle(x, y + 56 * m, 8 * m, p)
                p.color = 0x66FFFFFF
                oval.set(x - 28 * m, y - 38 * m, x - 12 * m, y - 8 * m)
                c.drawOval(oval, p)
            }
        }
        Scenery.CANDY -> {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 10 * m
            for (i in SPRINKLES.indices step 3) {
                val x = l + SPRINKLES[i] * w
                val y = t + SPRINKLES[i + 1] * m
                val d = 2 * SPRINKLES[i + 2].toInt()
                p.color = BRIGHT[(i / 3) % BRIGHT.size]
                c.drawLine(x - 12 * m * SPRINKLE_DIR[d], y - 12 * m * SPRINKLE_DIR[d + 1], x + 12 * m * SPRINKLE_DIR[d], y + 12 * m * SPRINKLE_DIR[d + 1], p)
            }
            for (i in LOLLIPOPS.indices step 3) {
                val x = l + LOLLIPOPS[i] * w
                val y = t + LOLLIPOPS[i + 1] * m
                val rad = LOLLIPOPS[i + 2] * m
                p.style = Paint.Style.FILL
                p.color = look.extra
                c.drawRect(x - 7 * m, y, x + 7 * m, b, p)
                p.color = BRIGHT[(i / 3 * 5) % BRIGHT.size]
                c.drawCircle(x, y, rad, p)
                p.color = look.extra
                c.drawCircle(x, y, 0.16f * rad, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 0.16f * rad
                c.drawCircle(x, y, 0.58f * rad, p)
            }
        }
        Scenery.CITY -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            p.color = Palette.MOON
            c.drawCircle(l + 0.86f * w, t + 120 * m, 46 * m, p)
            for (back in 1 downTo 0) { // every other building stands behind, a shade lighter
                p.color = if (back == 1) mix(look.extra, sky, 0.35f) else look.extra
                for (i in 3 * (1 - back) until BUILDINGS.size step 6) c.drawRect(l + BUILDINGS[i] * w, t + BUILDINGS[i + 2] * m, l + BUILDINGS[i + 1] * w, b, p)
            }
            p.color = Palette.SUN
            for (i in WINDOWS.indices step 2) {
                val x = l + WINDOWS[i] * w
                val y = t + WINDOWS[i + 1] * m
                c.drawRect(x - 10 * m, y, x + 10 * m, y + 26 * m, p)
            }
        }
        Scenery.FIREFLIES -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            for (i in FIREFLIES.indices step 2) {
                val x = l + FIREFLIES[i] * w
                val y = t + FIREFLIES[i + 1] * m
                p.color = alpha(look.extra, 0x44)
                c.drawCircle(x, y, 30 * m, p)
                p.color = look.extra
                c.drawCircle(x, y, 11 * m, p)
            }
        }
        Scenery.AURORA -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 46 * m
            for (k in 0 until 3) {
                val y = t + (130 + 80 * k) * m
                val bend = (if (k == 1) -1 else 1) * 110 * m
                path.reset()
                path.moveTo(l - 30 * m, y)
                path.cubicTo(l + 0.3f * w, y - bend, l + 0.6f * w, y + bend, r + 30 * m, y - 0.3f * bend)
                p.color = when (k) {
                    0 -> alpha(look.extra, 0xA0)
                    1 -> alpha(mix(look.extra, 0xFF6FA8FF.toInt(), 0.6f), 0x80)
                    else -> alpha(mix(look.extra, 0xFFC08CFF.toInt(), 0.7f), 0x66)
                }
                c.drawPath(path, p)
            }
        }
        Scenery.KITES -> {
            p.color = look.extra
            cloud(c, l + 0.38f * w, t + 420 * m, m, p)
            cloud(c, l + 0.92f * w, t + 360 * m, 0.8f * m, p)
            for (i in KITES.indices step 4) {
                val x = l + KITES[i] * w
                val y = t + KITES[i + 1] * m
                val s = KITES[i + 2] * m
                val col = BRIGHT[KITES[i + 3].toInt()]
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3 * m
                p.color = mix(sky, 0xFF000000.toInt(), 0.3f)
                c.drawLine(x, y + 1.3f * s, x - 0.1f * w, b, p)
                p.strokeWidth = 6 * m
                p.color = col
                path.reset()
                path.moveTo(x, y + 1.3f * s)
                for (k in 1..4) path.lineTo(x + (if (k % 2 == 1) 16 else -16) * m, y + 1.3f * s + 28 * k * m)
                c.drawPath(path, p)
                p.style = Paint.Style.FILL
                p.color = col
                path.reset()
                path.moveTo(x, y - s); path.lineTo(x + 0.7f * s, y); path.lineTo(x, y + 1.3f * s); path.lineTo(x - 0.7f * s, y); path.close()
                c.drawPath(path, p)
                p.color = mix(col, 0xFF000000.toInt(), 0.18f)
                path.reset()
                path.moveTo(x, y - s); path.lineTo(x + 0.7f * s, y); path.lineTo(x, y + 1.3f * s); path.close()
                c.drawPath(path, p)
            }
        }
        Scenery.SPACE -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            p.color = Palette.WHITE
            stars(c, MORE_STARS, l, t, w, m, p)
            // shooting star
            val sx = l + 0.36f * w
            p.style = Paint.Style.STROKE
            p.strokeWidth = 5 * m
            p.color = 0x99FFFFFF.toInt()
            c.drawLine(sx - 110 * m, t + 90 * m, sx, t + 140 * m, p)
            p.style = Paint.Style.FILL
            p.color = Palette.WHITE
            c.drawCircle(sx, t + 140 * m, 8 * m, p)
            // small moon with craters
            val mx = l + 0.16f * w
            p.color = 0xFF9AA5FF.toInt()
            c.drawCircle(mx, t + 360 * m, 34 * m, p)
            p.color = 0xFF7883E0.toInt()
            c.drawCircle(mx - 10 * m, t + 350 * m, 9 * m, p)
            c.drawCircle(mx + 12 * m, t + 372 * m, 6 * m, p)
            // ringed planet: ring drawn over the planet, then the top half of the planet over the ring's back
            val px = l + 0.72f * w
            val py = t + 230 * m
            p.color = look.extra
            c.drawCircle(px, py, 80 * m, p)
            c.save()
            c.rotate(-18f, px, py)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 13 * m
            p.color = mix(look.extra, Palette.WHITE, 0.5f)
            oval.set(px - 150 * m, py - 34 * m, px + 150 * m, py + 34 * m)
            c.drawOval(oval, p)
            p.style = Paint.Style.FILL
            c.clipRect(px - 160 * m, py - 160 * m, px + 160 * m, py)
            p.color = look.extra
            c.drawCircle(px, py, 80 * m, p)
            c.restore()
        }
        Scenery.RAIN -> {
            p.color = mix(sky, Palette.WHITE, 0.45f)
            for (i in RAINDROPS.indices step 2) { // round drops with a pointed top
                val x = l + RAINDROPS[i] * w
                val y = t + RAINDROPS[i + 1] * m
                c.drawCircle(x, y, 9 * m, p)
                path.reset()
                path.moveTo(x - 8.4f * m, y - 3 * m); path.lineTo(x, y - 26 * m); path.lineTo(x + 8.4f * m, y - 3 * m); path.close()
                c.drawPath(path, p)
            }
            p.color = mix(sky, look.extra, 0.6f)
            cloud(c, l + 0.32f * w, t + 80 * m, 1.3f * m, p)
            cloud(c, l + 0.86f * w, t + 90 * m, 1.3f * m, p)
            p.color = look.extra
            cloud(c, l + 0.12f * w, t + 120 * m, 1.4f * m, p)
            cloud(c, l + 0.60f * w, t + 130 * m, 1.6f * m, p)
        }
        Scenery.MEADOW -> {
            p.color = look.extra
            cloud(c, l + 0.40f * w, t + 130 * m, m, p)
            cloud(c, l + 0.66f * w, t + 190 * m, 0.8f * m, p)
            for (i in FLOWERS.indices step 4) {
                val x = l + FLOWERS[i] * w
                val y = t + FLOWERS[i + 1] * m
                val s = FLOWERS[i + 2] * m
                p.color = look.accent
                c.drawRect(x - 6 * m, y, x + 6 * m, b, p)
                p.color = BRIGHT[FLOWERS[i + 3].toInt()]
                for (k in 0 until 6) c.drawCircle(x + PETAL_X[k] * s, y + PETAL_Y[k] * s, 0.6f * s, p)
                p.color = Palette.MOON
                c.drawCircle(x, y, 0.6f * s, p)
            }
        }
        Scenery.VOLCANO -> {
            val x = l + 0.6f * w
            p.color = mix(sky, Palette.WHITE, 0.16f) // smoke
            cloud(c, x - 50 * m, t + 150 * m, 1.3f * m, p)
            cloud(c, x + 70 * m, t + 80 * m, 1.5f * m, p)
            p.color = look.extra
            stars(c, EMBERS, l, t, w, m, p)
            p.color = mix(sky, 0xFF000000.toInt(), 0.4f)
            path.reset()
            path.moveTo(x - 90 * m, t + 270 * m); path.lineTo(x + 90 * m, t + 270 * m)
            path.quadTo(x + 170 * m, t + 520 * m, x + 430 * m, b); path.lineTo(x - 430 * m, b)
            path.quadTo(x - 170 * m, t + 520 * m, x - 90 * m, t + 270 * m)
            path.close()
            c.drawPath(path, p)
            p.color = look.extra // lava brimming over, with three runs down the side
            oval.set(x - 92 * m, t + 248 * m, x + 92 * m, t + 292 * m)
            c.drawOval(oval, p)
            c.drawRoundRect(x - 74 * m, t + 270 * m, x - 38 * m, t + 400 * m, 18 * m, 18 * m, p)
            c.drawRoundRect(x - 20 * m, t + 270 * m, x + 20 * m, t + 480 * m, 20 * m, 20 * m, p)
            c.drawRoundRect(x + 40 * m, t + 270 * m, x + 74 * m, t + 370 * m, 17 * m, 17 * m, p)
            p.color = Palette.SUN
            oval.set(x - 66 * m, t + 256 * m, x + 66 * m, t + 280 * m)
            c.drawOval(oval, p)
        }
        Scenery.CASTLE -> {
            val x = l + 0.5f * w
            p.color = mix(sky, Palette.WHITE, 0.55f)
            cloud(c, l + 0.14f * w, t + 170 * m, 1.1f * m, p)
            cloud(c, l + 0.85f * w, t + 220 * m, 1.2f * m, p)
            for (i in TOWERS.indices step 4) {
                val cx = x + TOWERS[i] * m
                val hw = TOWERS[i + 1] * m
                val top = t + TOWERS[i + 2] * m
                p.color = if (i % 8 == 0) look.extra else mix(look.extra, sky, 0.3f)
                c.drawRect(cx - hw, top, cx + hw, b, p)
                if (TOWERS[i + 3] == 0f) { // battlements along the front wall
                    for (k in 0 until 5) c.drawRect(cx - hw + k * 0.45f * hw, top - 26 * m, cx - hw + (k * 0.45f + 0.2f) * hw, top, p)
                    continue
                }
                p.color = Palette.CORAL
                path.reset()
                path.moveTo(cx - 1.25f * hw, top); path.lineTo(cx, top - 2f * hw); path.lineTo(cx + 1.25f * hw, top); path.close()
                c.drawPath(path, p)
                p.color = Palette.SUN // flag and window
                c.drawRect(cx - 2 * m, top - 2f * hw - 34 * m, cx + 2 * m, top - 2f * hw + 4 * m, p)
                path.reset()
                path.moveTo(cx, top - 2f * hw - 34 * m); path.lineTo(cx + 34 * m, top - 2f * hw - 23 * m); path.lineTo(cx, top - 2f * hw - 12 * m); path.close()
                c.drawPath(path, p)
                c.drawRoundRect(cx - 11 * m, top + 24 * m, cx + 11 * m, top + 62 * m, 11 * m, 11 * m, p)
            }
        }
        Scenery.FIREWORKS -> {
            p.color = Palette.MUTED
            stars(c, STARS, l, t, w, m, p)
            for (i in BURSTS.indices step 4) {
                val x = l + BURSTS[i] * w
                val y = t + BURSTS[i + 1] * m
                val s = BURSTS[i + 2] * m
                p.color = BRIGHT[BURSTS[i + 3].toInt()]
                p.strokeWidth = 0.08f * s
                for (k in 0 until 10) {
                    val out = if (k % 2 == 0) 0.8f * s else 0.6f * s
                    c.drawLine(x + RAY_X[k] * 0.3f * s, y + RAY_Y[k] * 0.3f * s, x + RAY_X[k] * out, y + RAY_Y[k] * out, p)
                    c.drawCircle(x + RAY_X[k] * (out + 0.18f * s), y + RAY_Y[k] * (out + 0.18f * s), 0.07f * s, p)
                }
                p.color = look.extra
                c.drawCircle(x, y, 0.1f * s, p)
            }
        }
    }
    p.style = Paint.Style.FILL
    c.restoreToCount(save)
}
