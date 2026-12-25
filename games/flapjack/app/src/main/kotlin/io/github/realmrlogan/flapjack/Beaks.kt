package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** Beak shapes; each [Cosmetic] of slot BEAK picks one. */
enum class BeakShape {
    CLASSIC, POINTY, BUTTON, OPEN, DUCK, TOUCAN, PARROT, MUSTACHE, NOSE, LOLLIPOP, FLOWER, BLOWER, BUBBLE, RAINBOW, GOLD,
    WORM, CHOMPERS, FISH, ICE_CREAM, TRUMPET
}

// Scratch shapes reused by every call (UI thread only), so beaks allocate nothing.
private val path = Path()
private val oval = RectF()

// Five petal offsets round a flower centre, unit radius; computed once at load.
private val petalX = FloatArray(5) { i -> kotlin.math.sin(i * 2 * Math.PI / 5).toFloat() }
private val petalY = FloatArray(5) { i -> -kotlin.math.cos(i * 2 * Math.PI / 5).toFloat() }

/** Fills a triangle given in units of [r] from ([x],[y]). */
private fun tri(c: Canvas, x: Float, y: Float, r: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, p: Paint) {
    path.reset()
    path.moveTo(x + x1 * r, y + y1 * r)
    path.lineTo(x + x2 * r, y + y2 * r)
    path.lineTo(x + x3 * r, y + y3 * r)
    path.close()
    c.drawPath(path, p)
}

/** A cone from ([x1], [top]..[bottom]) to the shared beak tip, its base bulging back into the face. Units of [r] from ([x],[y]). */
private fun cone(c: Canvas, x: Float, y: Float, r: Float, x1: Float, top: Float, bottom: Float, p: Paint) {
    path.reset()
    path.moveTo(x + x1 * r, y + top * r)
    path.lineTo(x + 1.44f * r, y + 0.24f * r)
    path.lineTo(x + x1 * r, y + bottom * r)
    path.quadTo(x + (x1 - 0.12f) * r, y + 0.24f * r, x + x1 * r, y + top * r)
    path.close()
    c.drawPath(path, p)
}

/** The lower half of [cone] at the face, for a shaded jaw. */
private fun lowerCone(c: Canvas, x: Float, y: Float, r: Float, bottom: Float, p: Paint) {
    path.reset()
    path.moveTo(x + 0.6f * r, y + 0.24f * r)
    path.lineTo(x + 1.44f * r, y + 0.24f * r)
    path.lineTo(x + 0.66f * r, y + bottom * r)
    path.quadTo(x + 0.6f * r, y + (0.24f + bottom) / 2 * r, x + 0.6f * r, y + 0.24f * r)
    path.close()
    c.drawPath(path, p)
}

/** A short beak that props held items (lollipop, flower, blower, bubble). */
private fun stubBeak(c: Canvas, x: Float, y: Float, r: Float, color: Int, p: Paint) {
    p.color = color
    c.drawRoundRect(x + 0.7f * r, y + 0.08f * r, x + 1.04f * r, y + 0.36f * r, 0.12f * r, 0.12f * r, p)
}

/**
 * The beak of a character of radius [r] centred at ([x],[y]), drawn over the eye and wing.
 * Bounds: today's beak is x+0.714r..x+1.25r, y+0.07r..y+0.39r; stay within about x+0.6r..x+1.5r,
 * y−0.05r..y+0.6r so it clears the eye (centre x+0.4r, y−0.29r, radius 0.32r) and hats (y−2.1r..y−0.6r).
 * CLASSIC: a coral rounded rectangle. Other styles use [beak]'s colours (color/accent/extra).
 * Leaves [p] in FILL.
 */
fun drawBeak(c: Canvas, x: Float, y: Float, r: Float, beak: Cosmetic, p: Paint) {
    val color = beak.color
    val accent = beak.accent
    val extra = beak.extra
    when (beak.beak) {
        BeakShape.CLASSIC -> {
            p.color = Palette.CORAL
            c.drawRoundRect(x + 0.714f * r, y + 0.07f * r, x + 1.25f * r, y + 0.39f * r, 0.16f * r, 0.16f * r, p)
        }
        BeakShape.POINTY -> {
            p.color = color
            cone(c, x, y, r, 0.66f, 0.03f, 0.45f, p)
            p.color = accent // lower jaw shade
            lowerCone(c, x, y, r, 0.45f, p)
        }
        BeakShape.BUTTON -> {
            p.color = color
            c.drawCircle(x + 0.94f * r, y + 0.22f * r, 0.18f * r, p)
            p.color = accent
            c.drawCircle(x + 0.88f * r, y + 0.16f * r, 0.06f * r, p)
        }
        BeakShape.OPEN -> {
            p.color = accent // mouth inside
            path.reset()
            path.moveTo(x + 0.62f * r, y + 0.1f * r)
            path.lineTo(x + 1.24f * r, y + 0.16f * r)
            path.lineTo(x + 1.12f * r, y + 0.46f * r)
            path.lineTo(x + 0.62f * r, y + 0.5f * r)
            path.close()
            c.drawPath(path, p)
            p.color = extra // tongue
            oval.set(x + 0.7f * r, y + 0.29f * r, x + 1.08f * r, y + 0.5f * r)
            c.drawOval(oval, p)
            p.color = color
            path.reset() // upper jaw
            path.moveTo(x + 0.66f * r, y - 0.02f * r)
            path.quadTo(x + 1.16f * r, y - 0.06f * r, x + 1.46f * r, y + 0.18f * r)
            path.quadTo(x + 1.05f * r, y + 0.13f * r, x + 0.62f * r, y + 0.22f * r)
            path.quadTo(x + 0.58f * r, y + 0.08f * r, x + 0.66f * r, y - 0.02f * r)
            path.close()
            // lower jaw
            path.moveTo(x + 0.62f * r, y + 0.38f * r)
            path.quadTo(x + 0.98f * r, y + 0.45f * r, x + 1.3f * r, y + 0.38f * r)
            path.quadTo(x + 1.14f * r, y + 0.6f * r, x + 0.7f * r, y + 0.58f * r)
            path.quadTo(x + 0.6f * r, y + 0.5f * r, x + 0.62f * r, y + 0.38f * r)
            path.close()
            c.drawPath(path, p)
        }
        BeakShape.DUCK -> { // one long bill that turns up at the end
            p.color = accent // lower jaw
            path.reset()
            path.moveTo(x + 0.62f * r, y + 0.24f * r)
            path.lineTo(x + 1.4f * r, y + 0.24f * r)
            path.quadTo(x + 1.34f * r, y + 0.42f * r, x + 1.08f * r, y + 0.42f * r)
            path.quadTo(x + 0.76f * r, y + 0.42f * r, x + 0.62f * r, y + 0.24f * r)
            path.close()
            c.drawPath(path, p)
            p.color = color
            path.reset()
            path.moveTo(x + 0.66f * r, y + 0.04f * r)
            path.quadTo(x + 0.92f * r, y + 0.16f * r, x + 1.18f * r, y + 0.06f * r)
            path.quadTo(x + 1.5f * r, y - 0.04f * r, x + 1.48f * r, y + 0.2f * r)
            path.quadTo(x + 1.44f * r, y + 0.31f * r, x + 1.1f * r, y + 0.31f * r)
            path.quadTo(x + 0.8f * r, y + 0.32f * r, x + 0.64f * r, y + 0.36f * r)
            path.quadTo(x + 0.56f * r, y + 0.2f * r, x + 0.66f * r, y + 0.04f * r)
            path.close()
            c.drawPath(path, p)
            p.color = accent // nostril
            c.drawCircle(x + 1.02f * r, y + 0.18f * r, 0.04f * r, p)
        }
        BeakShape.TOUCAN -> {
            p.color = color
            path.reset()
            path.moveTo(x + 0.64f * r, y + 0.0f * r)
            path.quadTo(x + 1.3f * r, y - 0.04f * r, x + 1.5f * r, y + 0.34f * r)
            path.quadTo(x + 1.1f * r, y + 0.28f * r, x + 0.58f * r, y + 0.3f * r)
            path.quadTo(x + 0.56f * r, y + 0.1f * r, x + 0.64f * r, y + 0.0f * r)
            path.close()
            c.drawPath(path, p)
            p.color = accent
            path.reset()
            path.moveTo(x + 0.58f * r, y + 0.3f * r)
            path.quadTo(x + 1.1f * r, y + 0.28f * r, x + 1.5f * r, y + 0.34f * r)
            path.quadTo(x + 1.2f * r, y + 0.56f * r, x + 0.64f * r, y + 0.52f * r)
            path.quadTo(x + 0.58f * r, y + 0.44f * r, x + 0.58f * r, y + 0.3f * r)
            path.close()
            c.drawPath(path, p)
            p.color = extra // dark tip, following both outlines
            path.reset()
            path.moveTo(x + 1.4f * r, y + 0.205f * r)
            path.quadTo(x + 1.46f * r, y + 0.264f * r, x + 1.5f * r, y + 0.34f * r)
            path.quadTo(x + 1.44f * r, y + 0.384f * r, x + 1.37f * r, y + 0.418f * r)
            path.quadTo(x + 1.33f * r, y + 0.31f * r, x + 1.4f * r, y + 0.205f * r)
            path.close()
            c.drawPath(path, p)
        }
        BeakShape.PARROT -> {
            p.color = accent // lower jaw, behind the hook
            c.drawRoundRect(x + 0.66f * r, y + 0.28f * r, x + 1.06f * r, y + 0.48f * r, 0.1f * r, 0.1f * r, p)
            p.color = color
            path.reset()
            path.moveTo(x + 0.64f * r, y + 0.02f * r)
            path.quadTo(x + 1.4f * r, y - 0.02f * r, x + 1.3f * r, y + 0.5f * r)
            path.quadTo(x + 1.14f * r, y + 0.3f * r, x + 0.64f * r, y + 0.34f * r)
            path.quadTo(x + 0.56f * r, y + 0.18f * r, x + 0.64f * r, y + 0.02f * r)
            path.close()
            c.drawPath(path, p)
        }
        BeakShape.MUSTACHE -> {
            p.color = color
            c.drawRoundRect(x + 0.7f * r, y + 0.02f * r, x + 1.24f * r, y + 0.32f * r, 0.15f * r, 0.15f * r, p)
            p.color = accent // two mirrored halves with curled-up ends
            for (i in 0 until 2) {
                val s = if (i == 0) -r else r
                val mx = x + 0.98f * r
                path.reset()
                path.moveTo(mx, y + 0.25f * r)
                path.quadTo(mx + 0.16f * s, y + 0.18f * r, mx + 0.24f * s, y + 0.32f * r)
                path.quadTo(mx + 0.34f * s, y + 0.38f * r, mx + 0.38f * s, y + 0.2f * r)
                path.quadTo(mx + 0.5f * s, y + 0.52f * r, mx + 0.2f * s, y + 0.52f * r)
                path.quadTo(mx + 0.06f * s, y + 0.52f * r, mx, y + 0.4f * r)
                path.close()
                c.drawPath(path, p)
            }
        }
        BeakShape.NOSE -> {
            p.color = color
            c.drawCircle(x + 1.0f * r, y + 0.24f * r, 0.27f * r, p)
            p.color = accent // shine
            c.drawCircle(x + 0.92f * r, y + 0.14f * r, 0.07f * r, p)
        }
        BeakShape.LOLLIPOP -> {
            p.color = Palette.WHITE // stick
            c.drawRoundRect(x + 0.9f * r, y + 0.18f * r, x + 1.24f * r, y + 0.27f * r, 0.04f * r, 0.04f * r, p)
            stubBeak(c, x, y, r, extra, p)
            p.color = color
            c.drawCircle(x + 1.3f * r, y + 0.22f * r, 0.19f * r, p)
            p.color = accent // swirl
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.06f * r
            oval.set(x + 1.21f * r, y + 0.13f * r, x + 1.39f * r, y + 0.31f * r)
            c.drawArc(oval, 0f, 270f, false, p)
            p.style = Paint.Style.FILL
        }
        BeakShape.FLOWER -> {
            p.color = Palette.MINT // stem
            c.drawRoundRect(x + 0.9f * r, y + 0.22f * r, x + 1.2f * r, y + 0.3f * r, 0.04f * r, 0.04f * r, p)
            stubBeak(c, x, y, r, extra, p)
            p.color = color
            for (i in 0 until 5) c.drawCircle(x + 1.28f * r + petalX[i] * 0.12f * r, y + 0.26f * r + petalY[i] * 0.12f * r, 0.09f * r, p)
            p.color = accent
            c.drawCircle(x + 1.28f * r, y + 0.26f * r, 0.08f * r, p)
        }
        BeakShape.BLOWER -> {
            stubBeak(c, x, y, r, extra, p)
            p.color = color
            c.drawRoundRect(x + 0.98f * r, y + 0.12f * r, x + 1.4f * r, y + 0.28f * r, 0.06f * r, 0.06f * r, p)
            p.color = accent
            c.drawRect(x + 1.08f * r, y + 0.12f * r, x + 1.15f * r, y + 0.28f * r, p)
            c.drawRect(x + 1.23f * r, y + 0.12f * r, x + 1.3f * r, y + 0.28f * r, p)
            p.style = Paint.Style.STROKE // the curl at the end
            p.strokeWidth = 0.08f * r
            oval.set(x + 1.24f * r, y + 0.22f * r, x + 1.46f * r, y + 0.44f * r)
            c.drawArc(oval, 270f, 270f, false, p)
            p.style = Paint.Style.FILL
        }
        BeakShape.BUBBLE -> {
            stubBeak(c, x, y, r, extra, p)
            p.color = color
            c.drawCircle(x + 1.18f * r, y + 0.26f * r, 0.29f * r, p)
            p.color = accent // shine
            oval.set(x + 1.04f * r, y + 0.08f * r, x + 1.16f * r, y + 0.2f * r)
            c.drawOval(oval, p)
        }
        BeakShape.RAINBOW -> { // nested cones sharing the tip
            p.color = color
            cone(c, x, y, r, 0.66f, 0.02f, 0.46f, p)
            p.color = mix(color, accent, 0.5f)
            cone(c, x, y, r, 0.88f, 0.082f, 0.398f, p)
            p.color = accent
            cone(c, x, y, r, 1.07f, 0.136f, 0.344f, p)
            p.color = extra
            cone(c, x, y, r, 1.25f, 0.187f, 0.293f, p)
        }
        BeakShape.GOLD -> {
            p.color = color
            cone(c, x, y, r, 0.66f, 0.0f, 0.48f, p)
            p.color = accent // deeper lower half
            lowerCone(c, x, y, r, 0.48f, p)
            p.color = extra // shine streak and twinkle
            c.drawRoundRect(x + 0.72f * r, y + 0.12f * r, x + 0.98f * r, y + 0.18f * r, 0.03f * r, 0.03f * r, p)
            drawStar(c, x + 1.3f * r, y + 0.08f * r, 0.15f * r, 0.045f * r, 4, p)
        }
        BeakShape.WORM -> {
            val cap = p.strokeCap
            p.color = color
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.14f * r
            p.strokeCap = Paint.Cap.ROUND
            path.reset() // wriggling out of the beak, head up
            path.moveTo(x + 0.95f * r, y + 0.24f * r)
            path.quadTo(x + 1.12f * r, y + 0.62f * r, x + 1.24f * r, y + 0.36f * r)
            path.quadTo(x + 1.3f * r, y + 0.16f * r, x + 1.39f * r, y + 0.08f * r)
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
            p.strokeCap = cap
            c.drawCircle(x + 1.39f * r, y + 0.07f * r, 0.1f * r, p)
            p.color = accent
            c.drawCircle(x + 1.42f * r, y + 0.05f * r, 0.03f * r, p)
            stubBeak(c, x, y, r, extra, p)
        }
        BeakShape.CHOMPERS -> { // two big front teeth under the beak
            p.color = accent
            c.drawRoundRect(x + 0.84f * r, y + 0.2f * r, x + 1.02f * r, y + 0.56f * r, 0.05f * r, 0.05f * r, p)
            c.drawRoundRect(x + 1.05f * r, y + 0.2f * r, x + 1.23f * r, y + 0.56f * r, 0.05f * r, 0.05f * r, p)
            p.color = color
            c.drawRoundRect(x + 0.66f * r, y + 0.0f * r, x + 1.36f * r, y + 0.33f * r, 0.16f * r, 0.16f * r, p)
            p.color = extra // nostril
            c.drawCircle(x + 1.18f * r, y + 0.1f * r, 0.04f * r, p)
        }
        BeakShape.FISH -> { // a fish held crosswise, nose up
            p.color = accent
            tri(c, x, y, r, 1.16f, 0.36f, 1.0f, 0.6f, 1.32f, 0.6f, p) // tail
            tri(c, x, y, r, 1.24f, 0.08f, 1.42f, 0.24f, 1.24f, 0.32f, p) // fin
            p.color = color
            oval.set(x + 1.02f * r, y - 0.05f * r, x + 1.3f * r, y + 0.46f * r)
            c.drawOval(oval, p)
            p.color = Palette.WHITE
            c.drawCircle(x + 1.18f * r, y + 0.06f * r, 0.05f * r, p)
            p.color = Palette.INK
            c.drawCircle(x + 1.19f * r, y + 0.055f * r, 0.025f * r, p)
            stubBeak(c, x, y, r, extra, p)
        }
        BeakShape.ICE_CREAM -> {
            p.color = accent // cone
            tri(c, x, y, r, 1.02f, 0.2f, 1.42f, 0.2f, 1.22f, 0.6f, p)
            p.color = color // scoop with a dripping edge
            c.drawCircle(x + 1.22f * r, y + 0.12f * r, 0.19f * r, p)
            c.drawCircle(x + 1.1f * r, y + 0.23f * r, 0.07f * r, p)
            c.drawCircle(x + 1.22f * r, y + 0.26f * r, 0.07f * r, p)
            c.drawCircle(x + 1.34f * r, y + 0.23f * r, 0.07f * r, p)
            p.color = Palette.WHITE
            c.drawCircle(x + 1.16f * r, y + 0.05f * r, 0.045f * r, p)
            stubBeak(c, x, y, r, extra, p)
        }
        BeakShape.TRUMPET -> {
            p.color = accent
            p.style = Paint.Style.STROKE // looped tube below
            p.strokeWidth = 0.07f * r
            c.drawRoundRect(x + 0.82f * r, y + 0.22f * r, x + 1.18f * r, y + 0.46f * r, 0.12f * r, 0.12f * r, p)
            p.style = Paint.Style.FILL
            for (i in 0 until 3) { // valves
                val vx = x + (0.86f + 0.1f * i) * r
                c.drawRoundRect(vx, y + 0.02f * r, vx + 0.06f * r, y + 0.2f * r, 0.03f * r, 0.03f * r, p)
            }
            p.color = color
            c.drawRoundRect(x + 0.66f * r, y + 0.15f * r, x + 1.2f * r, y + 0.27f * r, 0.05f * r, 0.05f * r, p)
            path.reset() // bell
            path.moveTo(x + 1.1f * r, y + 0.15f * r)
            path.quadTo(x + 1.32f * r, y + 0.14f * r, x + 1.42f * r, y - 0.05f * r)
            path.lineTo(x + 1.42f * r, y + 0.47f * r)
            path.quadTo(x + 1.32f * r, y + 0.28f * r, x + 1.1f * r, y + 0.27f * r)
            path.close()
            c.drawPath(path, p)
            p.color = extra
            oval.set(x + 1.37f * r, y - 0.05f * r, x + 1.48f * r, y + 0.47f * r)
            c.drawOval(oval, p)
        }
    }
}
