package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/** Eye styles; each [Cosmetic] of slot EYE picks one. */
enum class EyeStyle {
    CLASSIC, HAPPY, SLEEPY, LASHES, GOOGLY, STAR, HEART, WOW, CAT, SPARKLE, PATCH, MONOCLE, GOGGLES, SHADES, ROBOT,
    GRUMPY, BUTTON, GLASSES, ALIEN, HERO
}

// Scratch shapes reused by every call (sprites are only drawn on the UI thread), so eyes allocate nothing.
private val path = Path()
private val rect = RectF()

// Unit 5-point star (outer 1, inner 0.45, point up) and a 2-turn unit spiral from the centre out; computed once at load.
private val starX = FloatArray(10) { i -> (if (i % 2 == 0) 1f else 0.45f) * kotlin.math.sin(i * Math.PI / 5).toFloat() }
private val starY = FloatArray(10) { i -> -(if (i % 2 == 0) 1f else 0.45f) * kotlin.math.cos(i * Math.PI / 5).toFloat() }
private val spiralX = FloatArray(25) { i -> i / 24f * kotlin.math.cos(i / 24.0 * 4 * Math.PI).toFloat() }
private val spiralY = FloatArray(25) { i -> i / 24f * kotlin.math.sin(i / 24.0 * 4 * Math.PI).toFloat() }

private fun stroke(p: Paint, w: Float) {
    p.style = Paint.Style.STROKE
    p.strokeWidth = w
    p.strokeCap = Paint.Cap.ROUND
    p.strokeJoin = Paint.Join.ROUND
}

/** An X of half-size [d] and line width [w]. Leaves [p] in FILL. */
private fun cross(c: Canvas, cx: Float, cy: Float, d: Float, w: Float, color: Int, p: Paint) {
    p.color = color
    stroke(p, w)
    c.drawLine(cx - d, cy - d, cx + d, cy + d, p)
    c.drawLine(cx - d, cy + d, cx + d, cy - d, p)
    p.style = Paint.Style.FILL
}

/** Dead variant on a white eye of radius [s]: an X, or a dizzy spiral. Leaves [p] in FILL. */
private fun deadEye(c: Canvas, cx: Float, cy: Float, s: Float, color: Int, dizzy: Boolean, p: Paint) {
    p.color = Palette.WHITE
    c.drawCircle(cx, cy, s, p)
    if (!dizzy) return cross(c, cx, cy, 0.58f * s, 0.38f * s, color, p)
    p.color = color
    stroke(p, 0.24f * s)
    path.reset()
    path.moveTo(cx, cy)
    val k = 0.8f * s
    for (i in 1 until spiralX.size) path.lineTo(cx + spiralX[i] * k, cy + spiralY[i] * k)
    c.drawPath(path, p)
    p.style = Paint.Style.FILL
}

private fun star(c: Canvas, cx: Float, cy: Float, s: Float, p: Paint) {
    path.reset()
    path.moveTo(cx + starX[0] * s, cy + starY[0] * s)
    for (i in 1 until 10) path.lineTo(cx + starX[i] * s, cy + starY[i] * s)
    path.close()
    c.drawPath(path, p)
}

/**
 * The eye of a character of radius [r] centred at ([x],[y]), already rotated with the body.
 * Bounds: today's eye is centred at (x+0.4r, y−0.29r) with radius 0.32r; stay within about 0.42r of that centre
 * (x−0.02r..x+0.82r, y−0.71r..y+0.13r) so it clears the wing (x−1.214r..x−0.214r, y−0.357r..y+0.286r),
 * the beak (from x+0.714r, y+0.07r down) and hats (y−2.1r..y−0.6r).
 * CLASSIC: white circle, pupil in [body].accent, so every body keeps its own eye colour. Other styles may use
 * [eye]'s own colours (color/accent/extra) instead. Every style must draw a clear [dead] variant (CLASSIC: X eyes).
 */
fun drawEye(c: Canvas, x: Float, y: Float, r: Float, eye: Cosmetic, body: Cosmetic, dead: Boolean, p: Paint) {
    val ex = x + 0.4f * r
    val ey = y - 0.29f * r
    when (eye.eye) {
        EyeStyle.CLASSIC -> if (dead) {
            p.color = body.accent
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.2f * r
            p.strokeCap = Paint.Cap.ROUND
            val d = 0.22f * r
            c.drawLine(ex - d, ey - d, ex + d, ey + d, p)
            c.drawLine(ex - d, ey + d, ex + d, ey - d, p)
            p.style = Paint.Style.FILL
        } else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = body.accent
            c.drawCircle(x + 0.5f * r, ey, 0.143f * r, p)
        }
        EyeStyle.HAPPY -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.color, false, p) else {
            p.color = eye.accent // rosy cheek
            rect.set(ex - 0.12f * r, ey + 0.18f * r, ex + 0.18f * r, ey + 0.34f * r)
            c.drawOval(rect, p)
            p.color = eye.color
            stroke(p, 0.15f * r)
            rect.set(ex - 0.24f * r, ey - 0.18f * r, ex + 0.24f * r, ey + 0.3f * r)
            c.drawArc(rect, 190f, 160f, false, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.SLEEPY -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.color, false, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = eye.color
            c.drawCircle(ex + 0.08f * r, ey + 0.1f * r, 0.14f * r, p)
            p.color = body.color // heavy lid over the top 60%
            rect.set(ex - 0.34f * r, ey - 0.34f * r, ex + 0.34f * r, ey + 0.34f * r)
            c.drawArc(rect, 165f, 210f, false, p)
            p.color = eye.accent
            stroke(p, 0.08f * r)
            c.drawLine(ex - 0.3f * r, ey + 0.088f * r, ex + 0.3f * r, ey + 0.088f * r, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.LASHES -> {
            val cy = ey + 0.03f * r
            if (dead) deadEye(c, ex, cy, 0.28f * r, eye.color, false, p) else {
                p.color = Palette.WHITE
                c.drawCircle(ex, cy, 0.28f * r, p)
                p.color = eye.color
                c.drawCircle(ex + 0.08f * r, cy, 0.13f * r, p)
            }
            p.color = eye.accent
            stroke(p, 0.07f * r) // lid line, and three lashes growing out of it
            rect.set(ex - 0.28f * r, cy - 0.28f * r, ex + 0.28f * r, cy + 0.28f * r)
            c.drawArc(rect, 195f, 150f, false, p)
            c.drawLine(ex + 0.23f * r, cy - 0.16f * r, ex + 0.35f * r, cy - 0.25f * r, p)
            c.drawLine(ex + 0.12f * r, cy - 0.25f * r, ex + 0.19f * r, cy - 0.39f * r, p)
            c.drawLine(ex - 0.02f * r, cy - 0.28f * r, ex - 0.04f * r, cy - 0.43f * r, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.GOOGLY -> {
            if (dead) deadEye(c, ex, ey, 0.37f * r, eye.color, true, p) else {
                p.color = Palette.WHITE
                c.drawCircle(ex, ey, 0.37f * r, p)
                p.color = eye.color
                c.drawCircle(ex - 0.05f * r, ey + 0.15f * r, 0.18f * r, p) // rolled off to one side
            }
            p.color = eye.accent
            stroke(p, 0.05f * r)
            c.drawCircle(ex, ey, 0.37f * r, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.STAR -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.color, false, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = eye.color
            star(c, ex + 0.05f * r, ey + 0.02f * r, 0.23f * r, p)
        }
        EyeStyle.HEART -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.color, false, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = eye.color
            drawHeart(c, ex + 0.03f * r, ey + 0.02f * r, 0.21f * r, p)
        }
        EyeStyle.WOW -> if (dead) deadEye(c, ex, ey, 0.4f * r, eye.color, true, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.4f * r, p)
            p.color = eye.color
            c.drawCircle(ex + 0.1f * r, ey, 0.1f * r, p)
        }
        EyeStyle.CAT -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.accent, false, p) else {
            p.color = eye.color
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = eye.accent
            rect.set(ex + 0.02f * r, ey - 0.25f * r, ex + 0.15f * r, ey + 0.25f * r)
            c.drawOval(rect, p)
            p.color = Palette.WHITE
            c.drawCircle(ex - 0.1f * r, ey - 0.11f * r, 0.06f * r, p)
        }
        EyeStyle.SPARKLE -> if (dead) deadEye(c, ex, ey, 0.36f * r, eye.color, true, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.36f * r, p)
            p.color = eye.color
            c.drawCircle(ex + 0.06f * r, ey + 0.03f * r, 0.27f * r, p)
            p.color = eye.accent
            c.drawCircle(ex + 0.08f * r, ey + 0.05f * r, 0.14f * r, p)
            p.color = eye.extra
            c.drawCircle(ex - 0.02f * r, ey - 0.07f * r, 0.1f * r, p)
            c.drawCircle(ex + 0.17f * r, ey + 0.14f * r, 0.05f * r, p)
        }
        EyeStyle.PATCH -> {
            p.color = eye.color
            stroke(p, 0.07f * r) // strap across the head
            c.drawLine(x, y - 0.6f * r, x + 0.8f * r, y - 0.14f * r, p)
            p.style = Paint.Style.FILL
            rect.set(ex - 0.28f * r, ey - 0.24f * r, ex + 0.3f * r, ey + 0.26f * r)
            c.drawOval(rect, p)
            if (dead) cross(c, ex + 0.01f * r, ey + 0.01f * r, 0.12f * r, 0.08f * r, eye.accent, p)
            else { p.color = eye.accent; star(c, ex + 0.01f * r, ey + 0.02f * r, 0.13f * r, p) }
        }
        EyeStyle.MONOCLE -> {
            if (dead) deadEye(c, ex, ey, 0.29f * r, eye.accent, false, p) else {
                p.color = Palette.WHITE
                c.drawCircle(ex, ey, 0.29f * r, p)
                p.color = eye.accent
                c.drawCircle(ex + 0.07f * r, ey, 0.13f * r, p)
            }
            p.color = eye.color
            stroke(p, 0.08f * r)
            c.drawCircle(ex, ey, 0.33f * r, p)
            p.strokeWidth = 0.05f * r // chain
            path.reset()
            path.moveTo(ex - 0.2f * r, ey + 0.27f * r)
            path.quadTo(ex - 0.26f * r, y + 0.12f * r, x, y + 0.1f * r)
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.GOGGLES -> {
            p.color = eye.accent
            stroke(p, 0.12f * r) // strap stub
            c.drawLine(x, ey - 0.02f * r, ex, ey, p)
            p.style = Paint.Style.FILL
            c.drawCircle(ex, ey, 0.38f * r, p)
            p.color = eye.color
            c.drawCircle(ex, ey, 0.27f * r, p)
            if (dead) cross(c, ex, ey, 0.13f * r, 0.1f * r, eye.extra, p) else {
                p.color = eye.extra
                c.drawCircle(ex + 0.06f * r, ey + 0.02f * r, 0.12f * r, p)
                p.color = Palette.WHITE
                c.drawCircle(ex - 0.09f * r, ey - 0.1f * r, 0.06f * r, p)
            }
        }
        EyeStyle.SHADES -> {
            p.color = eye.accent
            stroke(p, 0.09f * r) // arm back to the ear
            c.drawLine(x, ey - 0.08f * r, ex - 0.28f * r, ey - 0.06f * r, p)
            p.style = Paint.Style.FILL
            p.color = eye.color
            rect.set(ex - 0.3f * r, ey - 0.2f * r, ex + 0.38f * r, ey + 0.18f * r)
            c.drawRoundRect(rect, 0.14f * r, 0.14f * r, p)
            p.color = eye.accent
            stroke(p, 0.06f * r)
            c.drawRoundRect(rect, 0.14f * r, 0.14f * r, p)
            if (dead) cross(c, ex + 0.04f * r, ey - 0.01f * r, 0.11f * r, 0.08f * r, eye.extra, p) else {
                p.color = eye.extra
                stroke(p, 0.07f * r) // shine
                c.drawLine(ex - 0.16f * r, ey + 0.06f * r, ex - 0.04f * r, ey - 0.09f * r, p)
                c.drawLine(ex + 0.0f * r, ey + 0.07f * r, ex + 0.06f * r, ey - 0.01f * r, p)
                p.style = Paint.Style.FILL
            }
        }
        EyeStyle.ROBOT -> {
            p.color = eye.color
            rect.set(ex - 0.34f * r, ey - 0.18f * r, ex + 0.4f * r, ey + 0.18f * r)
            c.drawRoundRect(rect, 0.18f * r, 0.18f * r, p)
            p.color = eye.accent
            stroke(p, 0.06f * r)
            c.drawRoundRect(rect, 0.18f * r, 0.18f * r, p)
            p.style = Paint.Style.FILL
            if (dead) cross(c, ex + 0.06f * r, ey, 0.1f * r, 0.08f * r, eye.extra, p) else {
                p.color = eye.extra
                rect.set(ex - 0.08f * r, ey - 0.08f * r, ex + 0.3f * r, ey + 0.08f * r)
                c.drawRoundRect(rect, 0.08f * r, 0.08f * r, p)
                p.color = Palette.WHITE
                c.drawCircle(ex + 0.2f * r, ey, 0.04f * r, p)
            }
        }
        EyeStyle.GRUMPY -> if (dead) deadEye(c, ex, ey, 0.32f * r, eye.color, false, p) else {
            p.color = Palette.WHITE
            c.drawCircle(ex, ey, 0.32f * r, p)
            p.color = eye.color
            c.drawCircle(ex + 0.1f * r, ey + 0.09f * r, 0.14f * r, p)
            p.color = body.color // lid sloping down towards the beak
            rect.set(ex - 0.34f * r, ey - 0.34f * r, ex + 0.34f * r, ey + 0.34f * r)
            c.drawArc(rect, 212f, 150f, false, p)
            p.color = eye.accent
            stroke(p, 0.12f * r)
            c.drawLine(ex - 0.32f * r, ey - 0.24f * r, ex + 0.36f * r, ey, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.BUTTON -> {
            p.color = eye.accent
            c.drawCircle(ex, ey, 0.36f * r, p)
            p.color = eye.color
            c.drawCircle(ex, ey, 0.27f * r, p)
            if (dead) cross(c, ex, ey, 0.13f * r, 0.09f * r, eye.extra, p) else {
                p.color = eye.extra
                val d = 0.09f * r
                c.drawCircle(ex - d, ey - d, 0.05f * r, p)
                c.drawCircle(ex + d, ey - d, 0.05f * r, p)
                c.drawCircle(ex - d, ey + d, 0.05f * r, p)
                c.drawCircle(ex + d, ey + d, 0.05f * r, p)
            }
        }
        EyeStyle.GLASSES -> {
            if (dead) deadEye(c, ex, ey, 0.29f * r, eye.accent, false, p) else {
                p.color = Palette.WHITE
                c.drawCircle(ex, ey, 0.29f * r, p)
                p.color = eye.accent
                c.drawCircle(ex + 0.07f * r, ey, 0.13f * r, p)
            }
            p.color = eye.color
            stroke(p, 0.1f * r)
            c.drawLine(x - 0.02f * r, ey - 0.1f * r, ex - 0.33f * r, ey - 0.08f * r, p) // arm back to the ear
            rect.set(ex - 0.33f * r, ey - 0.31f * r, ex + 0.35f * r, ey + 0.31f * r)
            c.drawRoundRect(rect, 0.13f * r, 0.13f * r, p)
            p.style = Paint.Style.FILL
        }
        EyeStyle.ALIEN -> { // big slanted almond with a glowing rim
            val save = c.save()
            c.rotate(24f, ex, ey)
            p.color = eye.accent
            rect.set(ex - 0.42f * r, ey - 0.3f * r, ex + 0.42f * r, ey + 0.3f * r)
            c.drawOval(rect, p)
            p.color = eye.color
            rect.inset(0.07f * r, 0.07f * r)
            c.drawOval(rect, p)
            c.restoreToCount(save)
            if (dead) cross(c, ex, ey, 0.12f * r, 0.09f * r, eye.extra, p) else {
                p.color = eye.extra
                c.drawCircle(ex - 0.13f * r, ey - 0.13f * r, 0.08f * r, p)
                c.drawCircle(ex + 0.14f * r, ey + 0.08f * r, 0.04f * r, p)
            }
        }
        EyeStyle.HERO -> { // half mask with a swept-back point
            path.reset()
            path.moveTo(ex - 0.42f * r, ey - 0.36f * r)
            path.quadTo(ex + 0.02f * r, ey - 0.3f * r, ex + 0.36f * r, ey - 0.3f * r)
            path.quadTo(ex + 0.46f * r, ey, ex + 0.34f * r, ey + 0.26f * r)
            path.quadTo(ex - 0.02f * r, ey + 0.42f * r, ex - 0.32f * r, ey + 0.12f * r)
            path.close()
            p.color = eye.color
            c.drawPath(path, p)
            p.color = eye.accent
            stroke(p, 0.06f * r)
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
            if (dead) deadEye(c, ex + 0.03f * r, ey, 0.2f * r, eye.extra, false, p) else {
                p.color = Palette.WHITE
                rect.set(ex - 0.2f * r, ey - 0.16f * r, ex + 0.27f * r, ey + 0.18f * r)
                c.drawOval(rect, p)
                p.color = eye.extra
                c.drawCircle(ex + 0.1f * r, ey + 0.01f * r, 0.11f * r, p)
            }
        }
    }
}
