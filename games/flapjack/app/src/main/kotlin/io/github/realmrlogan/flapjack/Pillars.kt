package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.ceil

/** Decoration on a pillar's body. Collision is always the plain rectangle. */
enum class PillarPattern {
    PLAIN, DOTS, BRICKS, WOOD, STEEL, ZIGZAG, STRIPES, ICE, CACTUS, TREE, CORAL, CRYSTAL, RAINBOW, HONEY, GIFT,
    CHECKERS, BAMBOO, GIRAFFE, PENCIL, NEON
}

// Scratch shapes: pillars are drawn every frame and must not allocate.
private val path = Path()
private val oval = RectF()
private val BANDS = intArrayOf(
    0xFFFF6B6B.toInt(), 0xFFFFA94D.toInt(), 0xFFFFE066.toInt(), 0xFF69DB7C.toInt(), 0xFF4DABF7.toInt(), 0xFFB197FC.toInt(),
)
// Giraffe patches (x, y, radius) in units of the width, for one repeat; every other repeat is mirrored.
private val PATCHES = floatArrayOf(0.24f, 0.22f, 0.2f, 0.74f, 0.36f, 0.23f, 0.3f, 0.7f, 0.17f, 0.8f, 0.83f, 0.14f)
private const val BLACK = 0xFF000000.toInt()

/** Pillar hanging from [top] down to [bottom], cap band of height [capH] with rounded corners at the bottom end. */
fun drawPillarDown(c: Canvas, x: Float, w: Float, top: Float, bottom: Float, capH: Float, look: Cosmetic, p: Paint) {
    p.color = look.accent
    c.drawRoundRect(x, bottom - 2 * capH, x + w, bottom, capH, capH, p)
    p.color = look.color
    c.drawRect(x, top, x + w, bottom - capH, p)
    drawPillarPattern(c, x, top, x + w, bottom - capH, capH, false, look, p)
}

/** Pillar standing from [bottom] up to [top], cap band with rounded corners at the top end. */
fun drawPillarUp(c: Canvas, x: Float, w: Float, top: Float, bottom: Float, capH: Float, look: Cosmetic, p: Paint) {
    p.color = look.accent
    c.drawRoundRect(x, top, x + w, top + 2 * capH, capH, capH, p)
    p.color = look.color
    c.drawRect(x, top + capH, x + w, bottom, p)
    drawPillarPattern(c, x, top + capH, x + w, bottom, capH, true, look, p)
}

/** Rows of height [s] needed to cover [h]. */
private fun rows(h: Float, s: Float) = ceil(h / s).toInt()

/** Top of row [i] of height [s], counted from the cap end so every pillar's pattern starts the same under its cap. */
private fun rowTop(i: Int, s: Float, t: Float, b: Float, capAtTop: Boolean) = if (capAtTop) t + i * s else b - (i + 1) * s

/**
 * Pattern over the pillar body rectangle ([l],[t])–([r],[b]); the cap band ([capH] tall) is just above the body if
 * [capAtTop], else just below. Sizes are fractions of the width; everything is clipped to the body (+ cap for the few that decorate it).
 */
private fun drawPillarPattern(
    c: Canvas, l: Float, t: Float, r: Float, b: Float, capH: Float, capAtTop: Boolean, look: Cosmetic, p: Paint,
) {
    val w = r - l
    if (look.pillar == PillarPattern.PLAIN || w <= 0f || b <= t) return
    val h = b - t
    val capT = if (capAtTop) t - capH else b
    val capY = capT + capH / 2
    val save = c.save()
    // Only these decorate the cap; any other pattern stays off it, so its rounded corners stay round.
    val onCap = look.pillar == PillarPattern.CACTUS || look.pillar == PillarPattern.TREE || look.pillar == PillarPattern.GIFT
    if (onCap) c.clipRect(l, minOf(t, capT), r, maxOf(b, capT + capH)) else c.clipRect(l, t, r, b)
    p.color = look.extra
    when (look.pillar) {
        PillarPattern.PLAIN -> Unit
        PillarPattern.DOTS -> {
            val s = 0.6f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                val left = i % 2 == 0
                c.drawCircle(l + (if (left) 0.3f else 0.7f) * w, y, 0.15f * w, p)
                c.drawCircle(l + (if (left) 0.76f else 0.24f) * w, y + 0.1f * w, 0.07f * w, p)
            }
        }
        PillarPattern.BRICKS -> {
            val s = 0.4f * w
            val th = 0.06f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop)
                val jx = l + (if (i % 2 == 0) 0.7f else 0.35f) * w
                c.drawRect(l, y + s - th, r, y + s, p)
                c.drawRect(jx - th / 2, y, jx + th / 2, y + s, p)
            }
        }
        PillarPattern.WOOD -> {
            for (f in 0 until 3) {
                val x = l + (0.2f + 0.26f * f) * w
                c.drawRect(x, t, x + (0.03f + 0.01f * f) * w, b, p)
            }
            val s = 1.8f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                val x = l + (if (i % 2 == 0) 0.33f else 0.62f) * w
                p.color = look.extra
                oval.set(x - 0.12f * w, y - 0.22f * w, x + 0.12f * w, y + 0.22f * w)
                c.drawOval(oval, p)
                p.color = look.color
                oval.set(x - 0.05f * w, y - 0.12f * w, x + 0.05f * w, y + 0.12f * w)
                c.drawOval(oval, p)
            }
        }
        PillarPattern.STEEL -> {
            val s = 0.9f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop)
                p.color = look.accent
                c.drawRect(l, y + s - 0.05f * w, r, y + s, p)
                p.color = look.extra
                c.drawCircle(l + 0.16f * w, y + 0.18f * w, 0.06f * w, p)
                c.drawCircle(l + 0.84f * w, y + 0.18f * w, 0.06f * w, p)
            }
            p.color = alpha(look.extra, 0x55)
            c.drawRect(l + 0.3f * w, t, l + 0.38f * w, b, p)
        }
        PillarPattern.ZIGZAG -> {
            val s = 0.5f * w
            path.reset()
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + 0.12f * w
                path.moveTo(l - 0.1f * w, y + 0.25f * w)
                for (k in 0..4) path.lineTo(l + 0.25f * k * w, y + (if (k % 2 == 0) 0.25f else 0f) * w)
                path.lineTo(r + 0.1f * w, y)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.1f * w
            c.drawPath(path, p)
        }
        PillarPattern.STRIPES -> {
            val s = 0.7f * w
            path.reset()
            for (i in -1..rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop)
                path.moveTo(l, y + 0.5f * w); path.lineTo(r, y); path.lineTo(r, y + 0.3f * w); path.lineTo(l, y + 0.8f * w); path.close()
            }
            c.drawPath(path, p)
        }
        PillarPattern.ICE -> {
            p.color = alpha(look.extra, 0xB0)
            c.drawRect(l + 0.14f * w, t, l + 0.24f * w, b, p)
            c.drawRect(l + 0.3f * w, t, l + 0.35f * w, b, p)
            p.color = look.extra
            val s = 1.6f * w
            path.reset()
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                val x = l + (if (i % 2 == 0) 0.7f else 0.58f) * w
                val z = 0.13f * w
                path.moveTo(x, y - 1.4f * z); path.lineTo(x + z, y); path.lineTo(x, y + 1.4f * z); path.lineTo(x - z, y); path.close()
            }
            c.drawPath(path, p)
        }
        PillarPattern.CACTUS -> {
            p.color = look.accent
            c.drawRect(l + 0.28f * w, t, l + 0.32f * w, b, p)
            c.drawRect(l + 0.68f * w, t, l + 0.72f * w, b, p)
            p.color = Palette.WHITE
            val sp = 0.8f * w
            for (i in 0 until rows(h, sp)) {
                val y = rowTop(i, sp, t, b, capAtTop)
                c.drawCircle(l + 0.3f * w, y + 0.2f * w, 0.035f * w, p)
                c.drawCircle(l + 0.7f * w, y + 0.6f * w, 0.035f * w, p)
            }
            p.color = look.extra // flower on the cap
            c.drawCircle(l + 0.5f * w, capY, 0.42f * capH, p)
            p.color = Palette.SUN
            c.drawCircle(l + 0.5f * w, capY, 0.16f * capH, p)
        }
        PillarPattern.TREE -> {
            p.color = mix(look.color, BLACK, 0.25f)
            c.drawRect(l + 0.28f * w, t, l + 0.32f * w, b, p)
            c.drawRect(l + 0.64f * w, t, l + 0.68f * w, b, p)
            val s = 2.5f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                oval.set(l + 0.4f * w, y - 0.14f * w, l + 0.56f * w, y + 0.14f * w)
                c.drawOval(oval, p)
            }
            p.color = look.extra // leaves on the cap
            for (k in 0 until 3) c.drawCircle(l + (0.22f + 0.28f * k) * w, capY, 0.45f * capH, p)
        }
        PillarPattern.CORAL -> {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.05f * w
            val s = 0.55f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                val left = i % 3
                c.drawCircle(l + (0.25f + 0.12f * left) * w, y, 0.11f * w, p)
                c.drawCircle(l + 0.82f * w, y + 0.2f * w, 0.07f * w, p)
            }
        }
        PillarPattern.CRYSTAL -> {
            val s = w
            val n = rows(h, s)
            path.reset()
            for (i in 0 until n) {
                val y = rowTop(i, s, t, b, capAtTop)
                path.moveTo(l + 0.5f * w, y); path.lineTo(r, y + 0.5f * w); path.lineTo(l + 0.5f * w, y + w); path.lineTo(l, y + 0.5f * w); path.close()
            }
            c.drawPath(path, p)
            path.reset()
            for (i in 0 until n) {
                val y = rowTop(i, s, t, b, capAtTop)
                path.moveTo(l + 0.5f * w, y); path.lineTo(r, y + 0.5f * w); path.lineTo(l + 0.5f * w, y + w); path.close()
            }
            p.color = mix(look.extra, look.color, 0.5f)
            c.drawPath(path, p)
        }
        PillarPattern.RAINBOW -> for (k in BANDS.indices) {
            p.color = BANDS[k]
            c.drawRect(l + k * w / BANDS.size, t, l + (k + 1) * w / BANDS.size, b, p)
        }
        PillarPattern.HONEY -> {
            val rad = 0.2887f * w // hex width = w / 2
            val s = 1.5f * rad
            path.reset()
            for (i in 0 until rows(h, s) + 1) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                val odd = i % 2 == 1
                for (k in 0..(if (odd) 2 else 1)) {
                    val x = l + (if (odd) 0f else 0.25f * w) + 0.5f * w * k
                    path.moveTo(x, y - rad)
                    path.lineTo(x + 0.866f * rad, y - 0.5f * rad); path.lineTo(x + 0.866f * rad, y + 0.5f * rad)
                    path.lineTo(x, y + rad); path.lineTo(x - 0.866f * rad, y + 0.5f * rad); path.lineTo(x - 0.866f * rad, y - 0.5f * rad)
                    path.close()
                }
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.05f * w
            c.drawPath(path, p)
        }
        PillarPattern.GIFT -> {
            c.drawRect(l + 0.4f * w, t, l + 0.6f * w, b, p)
            val s = 2.5f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                c.drawRect(l, y - 0.1f * w, r, y + 0.1f * w, p)
            }
            p.color = look.color // bow on the cap, in the paper's colour
            oval.set(l + 0.2f * w, capY - 0.3f * capH, l + 0.5f * w, capY + 0.3f * capH)
            c.drawOval(oval, p)
            oval.set(l + 0.5f * w, capY - 0.3f * capH, l + 0.8f * w, capY + 0.3f * capH)
            c.drawOval(oval, p)
            p.color = mix(look.color, BLACK, 0.25f)
            c.drawCircle(l + 0.5f * w, capY, 0.26f * capH, p)
        }
        PillarPattern.CHECKERS -> {
            val s = w / 3
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop)
                if (i % 2 == 1) c.drawRect(l, y, l + s, y + s, p)
                if (i % 2 == 1) c.drawRect(r - s, y, r, y + s, p) else c.drawRect(l + s, y, r - s, y + s, p)
            }
        }
        PillarPattern.BAMBOO -> {
            p.color = mix(look.color, Palette.WHITE, 0.3f)
            c.drawRect(l + 0.16f * w, t, l + 0.28f * w, b, p)
            val s = 1.1f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                p.color = look.accent // joint
                c.drawRect(l, y - 0.05f * w, r, y + 0.05f * w, p)
                p.color = look.extra // a pair of leaves sprouting from it
                val side = if (i % 2 == 0) 1f else -1f
                val x = l + (0.5f + 0.1f * side) * w
                c.save()
                c.rotate(-35f * side, x, y)
                oval.set(minOf(x, x + 0.42f * side * w), y - 0.09f * w, maxOf(x, x + 0.42f * side * w), y + 0.09f * w)
                c.drawOval(oval, p)
                c.rotate(70f * side, x, y)
                c.drawOval(oval, p)
                c.restore()
            }
        }
        PillarPattern.GIRAFFE -> {
            val s = w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop)
                for (k in PATCHES.indices step 3) {
                    val fx = if (i % 2 == 0) PATCHES[k] else 1f - PATCHES[k]
                    val rad = PATCHES[k + 2] * w
                    drawStar(c, l + fx * w, y + PATCHES[k + 1] * w, rad, 0.88f * rad, 3, p)
                }
            }
        }
        PillarPattern.PENCIL -> {
            p.color = mix(look.color, BLACK, 0.14f) // the pencil's side faces
            c.drawRect(l, t, l + 0.26f * w, b, p)
            p.color = mix(look.color, Palette.WHITE, 0.35f)
            c.drawRect(l + 0.68f * w, t, r, b, p)
            val fh = 0.5f * w // metal band holding the eraser (the cap)
            val ft = if (capAtTop) t else b - fh
            p.color = look.extra
            c.drawRect(l, ft, r, ft + fh, p)
            p.color = mix(look.extra, BLACK, 0.25f)
            c.drawRect(l, ft + 0.12f * w, r, ft + 0.18f * w, p)
            c.drawRect(l, ft + 0.32f * w, r, ft + 0.38f * w, p)
        }
        PillarPattern.NEON -> {
            val s = 0.8f * w
            path.reset() // chevrons pointing at the gap
            val tip = if (capAtTop) -0.24f * w else 0.24f * w
            for (i in 0 until rows(h, s)) {
                val y = rowTop(i, s, t, b, capAtTop) + s / 2
                path.moveTo(l + 0.26f * w, y - tip / 2); path.lineTo(l + 0.5f * w, y + tip / 2); path.lineTo(l + 0.74f * w, y - tip / 2)
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.18f * w
            p.color = alpha(look.extra, 0x50)
            c.drawPath(path, p)
            p.strokeWidth = 0.07f * w
            p.color = look.extra
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
            p.color = alpha(look.accent, 0x50) // glowing edges keep the dark body clear against night skies
            c.drawRect(l, t, l + 0.14f * w, b, p)
            c.drawRect(r - 0.14f * w, t, r, b, p)
            p.color = look.accent
            c.drawRect(l, t, l + 0.06f * w, b, p)
            c.drawRect(r - 0.06f * w, t, r, b, p)
        }
    }
    p.style = Paint.Style.FILL
    c.restoreToCount(save)
}

private fun alpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a shl 24)
