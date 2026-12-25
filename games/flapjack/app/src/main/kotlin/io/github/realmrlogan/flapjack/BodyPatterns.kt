package io.github.realmrlogan.flapjack

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Markings on the character's body. Drawing only. */
enum class BodyPattern { PLAIN, CHEEKS, SPOTS, STRIPES, BELLY, STAR, HEART, ZIGZAG, HALF, ROBOT, RAINBOW, GALAXY, BEE, PANDA, WATERMELON, EGGSHELL, LAVA }

// Scratch geometry reused every frame so drawing allocates nothing.
private val zig = Path()
private val oval = RectF()

// Marks as (x, y, radius) in units of r, all clear of the eye, beak and wing and inside the body.
private val SPOTS = floatArrayOf(-0.45f, -0.6f, 0.2f, -0.05f, -0.78f, 0.12f, 0.1f, 0.6f, 0.22f, -0.5f, 0.55f, 0.15f, 0.55f, 0.5f, 0.14f)
private val STARDUST = floatArrayOf(0.25f, 0.35f, 0.07f, 0.45f, 0.62f, 0.09f, -0.05f, 0.8f, 0.07f, -0.6f, 0.5f, 0.08f, -0.15f, -0.8f, 0.07f, -0.7f, -0.3f, 0.06f)
// Where the tiger stripes start on the rim, in degrees clockwise from the beak side.
private val STRIPES = floatArrayOf(218f, 243f, 268f, 70f, 95f, 120f)

private val SEEDS = floatArrayOf(-0.32f, 0.52f, 0.02f, 0.62f, 0.36f, 0.5f, 0.16f, 0.32f, -0.42f, -0.52f, -0.1f, -0.62f)
// Lava cracks as polylines of (x, y) in units of r, NaN between lines.
private val CRACKS = floatArrayOf(
    -0.62f, 0.62f, -0.32f, 0.42f, -0.12f, 0.6f, 0.16f, 0.34f, 0.4f, 0.56f, 0.6f, 0.5f, Float.NaN, Float.NaN,
    -0.12f, 0.6f, -0.06f, 0.86f, Float.NaN, Float.NaN,
    -0.72f, -0.48f, -0.46f, -0.56f, -0.3f, -0.42f, -0.12f, -0.66f, -0.16f, -0.86f,
)

/**
 * Markings on a body circle of radius [r] at ([x],[y]), drawn after the body and before the wing, eye and beak.
 * The canvas is already rotated with the character.
 */
fun drawBodyPattern(c: Canvas, x: Float, y: Float, r: Float, look: Cosmetic, p: Paint) {
    val width = p.strokeWidth
    val cap = p.strokeCap
    val join = p.strokeJoin
    p.color = look.extra
    when (look.pattern) {
        BodyPattern.PLAIN -> Unit
        BodyPattern.CHEEKS -> {
            oval.set(x + 0.22f * r, y + 0.09f * r, x + 0.62f * r, y + 0.35f * r)
            c.drawOval(oval, p)
        }
        BodyPattern.SPOTS -> dots(c, x, y, r, SPOTS, p)
        BodyPattern.STRIPES -> { // wedges tapering inwards from the rim
            oval.set(x - r, y - r, x + r, y + r)
            for (a in STRIPES) {
                zig.reset()
                zig.arcTo(oval, a - 6f, 12f, true)
                val rad = a * PI.toFloat() / 180f
                zig.lineTo(x + 0.52f * r * cos(rad), y + 0.52f * r * sin(rad))
                zig.close()
                c.drawPath(zig, p)
            }
        }
        BodyPattern.BELLY -> c.drawCircle(x + 0.1f * r, y + 0.48f * r, 0.5f * r, p) // touches the rim, so it reads as a tummy
        BodyPattern.STAR -> drawStar(c, x + 0.1f * r, y + 0.52f * r, 0.36f * r, 0.16f * r, 5, p)
        BodyPattern.HEART -> drawHeart(c, x + 0.12f * r, y + 0.5f * r, 0.3f * r, p)
        BodyPattern.ZIGZAG -> {
            zig.reset()
            zig.moveTo(x - 0.5f * r, y + 0.66f * r)
            for (i in 1..4) zig.lineTo(x + (-0.5f + 0.25f * i) * r, y + (if (i % 2 == 0) 0.66f else 0.42f) * r)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.16f * r
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            c.drawPath(zig, p)
        }
        BodyPattern.HALF -> {
            oval.set(x - r, y - r, x + r, y + r)
            c.drawArc(oval, 10f, 160f, false, p)
        }
        BodyPattern.ROBOT -> {
            c.drawCircle(x - 0.55f * r, y - 0.5f * r, 0.08f * r, p)
            c.drawCircle(x - 0.2f * r, y - 0.75f * r, 0.08f * r, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.09f * r
            c.drawRoundRect(x - 0.3f * r, y + 0.18f * r, x + 0.5f * r, y + 0.7f * r, 0.14f * r, 0.14f * r, p)
            p.style = Paint.Style.FILL
            p.color = look.accent
            c.drawCircle(x - 0.02f * r, y + 0.44f * r, 0.11f * r, p)
            c.drawCircle(x + 0.24f * r, y + 0.44f * r, 0.11f * r, p)
        }
        BodyPattern.RAINBOW -> {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.14f * r
            arch(c, x, y, r, 0.5f, Palette.CORAL, p)
            arch(c, x, y, r, 0.36f, Palette.SUN, p)
            arch(c, x, y, r, 0.22f, look.extra, p)
        }
        BodyPattern.GALAXY -> {
            dots(c, x, y, r, STARDUST, p)
            drawStar(c, x - 0.12f * r, y + 0.5f * r, 0.24f * r, 0.07f * r, 4, p)
            drawStar(c, x - 0.45f * r, y - 0.55f * r, 0.18f * r, 0.05f * r, 4, p)
        }
        BodyPattern.BEE -> {
            band(c, x, y, r, 131.3f, 111.1f, p)
            band(c, x, y, r, 93.4f, 76.1f, p)
        }
        BodyPattern.PANDA -> {
            c.drawCircle(x + 0.4f * r, y - 0.27f * r, 0.46f * r, p) // patch round the eye
            oval.set(x - r, y - r, x + r, y + r)
            c.drawArc(oval, 32f, 116f, false, p)
        }
        BodyPattern.WATERMELON -> { // the body colour is the rind
            p.color = mix(look.color, Palette.WHITE, 0.75f)
            c.drawCircle(x, y, 0.86f * r, p)
            p.color = look.extra
            c.drawCircle(x, y, 0.77f * r, p)
            p.color = look.accent
            for (i in SEEDS.indices step 2) {
                oval.set(x + (SEEDS[i] - 0.05f) * r, y + (SEEDS[i + 1] - 0.08f) * r, x + (SEEDS[i] + 0.05f) * r, y + (SEEDS[i + 1] + 0.08f) * r)
                c.drawOval(oval, p)
            }
        }
        BodyPattern.EGGSHELL -> { // lower half still in the shell, with a cracked edge
            zig.reset()
            zig.moveTo(x - 0.954f * r, y + 0.3f * r)
            for (i in 1..7) zig.lineTo(x + (-0.954f + 0.2385f * i) * r, y + (if (i % 2 == 0) 0.4f else 0.16f) * r)
            oval.set(x - r, y - r, x + r, y + r)
            zig.arcTo(oval, 17.46f, 145.08f, false)
            zig.close()
            c.drawPath(zig, p)
        }
        BodyPattern.LAVA -> {
            zig.reset()
            var start = true
            for (i in CRACKS.indices step 2) {
                if (CRACKS[i].isNaN()) { start = true; continue }
                if (start) zig.moveTo(x + CRACKS[i] * r, y + CRACKS[i + 1] * r) else zig.lineTo(x + CRACKS[i] * r, y + CRACKS[i + 1] * r)
                start = false
            }
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            p.strokeWidth = 0.2f * r
            c.drawPath(zig, p)
            p.color = Palette.SUN
            p.strokeWidth = 0.08f * r
            c.drawPath(zig, p)
        }
    }
    p.style = Paint.Style.FILL
    p.strokeWidth = width
    p.strokeCap = cap
    p.strokeJoin = join
}

private fun dots(c: Canvas, x: Float, y: Float, r: Float, d: FloatArray, p: Paint) {
    for (i in d.indices step 3) c.drawCircle(x + d[i] * r, y + d[i + 1] * r, d[i + 2] * r, p)
}

/** One rainbow band: upper half-ring of radius [k]·r centred low on the belly. */
private fun arch(c: Canvas, x: Float, y: Float, r: Float, k: Float, color: Int, p: Paint) {
    p.color = color
    oval.set(x + (0.05f - k) * r, y + (0.7f - k) * r, x + (0.05f + k) * r, y + (0.7f + k) * r)
    c.drawArc(oval, 180f, 180f, false, p)
}

/** Vertical band across the body between the rim points at angles [from] and [to] (degrees, from > to), following the rim. */
private fun band(c: Canvas, x: Float, y: Float, r: Float, from: Float, to: Float, p: Paint) {
    oval.set(x - r, y - r, x + r, y + r)
    zig.reset()
    zig.arcTo(oval, -from, from - to, true)
    zig.arcTo(oval, to, from - to, false)
    zig.close()
    c.drawPath(zig, p)
}
