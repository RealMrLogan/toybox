package io.github.realmrlogan.scamper.scene

import io.github.realmrlogan.scamper.play.Run
import kotlin.math.sqrt
import kotlin.math.tan

/** Where the view is from. */
enum class Shot {
    /** Behind the runner, looking down the trail. */
    CHASE,
    /** In front of the runner, low and close: the title screen. */
    PORTRAIT,
    /** Closer still, with the runner in the top half: picking an animal. */
    PICKER,
}

private const val NEAR = 0.3f
private const val FAR = 140f
private const val VIEW_DEG = 52.0       // from top to bottom, on a wide screen
private const val LEAST_ACROSS = 0.62f  // half the width seen at one metre, so upright screens still show every lane
private const val LEAST_POSING = 0.36f  // the same for a runner standing alone

/** The runner is always at z = 0 and the trail goes towards -z. Pure maths. */
class Camera {
    /** World to clip space, column by column, as OpenGL wants it. */
    val matrix = FloatArray(16)
    private var width = 1f
    private var height = 1f
    private var x = 0f
    private var y = 0f
    private var shot: Shot? = null

    fun resize(w: Float, h: Float) { width = w; height = h }

    fun follow(run: Run, want: Shot, dt: Float) {
        val snap = want != shot
        shot = want
        val k = if (snap) 1f else minOf(1f, 10f * dt)
        x += (run.x - x) * k
        // Lifts for walls, but hardly for jumps, so the jump itself can be seen.
        y += ((if (run.airborne) minOf(run.y, y + 0.3f) else run.y) - y) * if (snap) 1f else minOf(1f, 4f * dt)
        when (want) {
            Shot.CHASE -> look(x * 0.75f, 3.5f + y * 0.8f, 5.2f, x * 0.8f, 1.1f + y * 0.7f, -6f)
            Shot.PORTRAIT -> look(0f, 1.55f, 5.4f, 0f, 1.15f, 0f)
            Shot.PICKER -> look(0f, 1.1f, 5f, 0f, 0.05f, 0f)
        }
    }

    private fun look(ex: Float, ey: Float, ez: Float, tx: Float, ty: Float, tz: Float) {
        // Back is from the target to the eye; right and up follow.
        var bx = ex - tx; var by = ey - ty; var bz = ez - tz
        val bl = sqrt(bx * bx + by * by + bz * bz)
        bx /= bl; by /= bl; bz /= bl
        val rl = sqrt(bx * bx + bz * bz)
        val rx = bz / rl; val rz = -bx / rl
        val ux = by * rz; val uy = bz * rx - bx * rz; val uz = -by * rx
        val aspect = width / height
        var t = tan(Math.toRadians(VIEW_DEG / 2)).toFloat()
        val least = if (shot == Shot.CHASE) LEAST_ACROSS else LEAST_POSING
        if (t * aspect < least) t = least / aspect
        val fy = 1 / t
        val fx = fy / aspect
        val a = (FAR + NEAR) / (NEAR - FAR)
        val b = 2 * FAR * NEAR / (NEAR - FAR)
        val dr = -(rx * ex + rz * ez); val du = -(ux * ex + uy * ey + uz * ez); val db = -(bx * ex + by * ey + bz * ez)
        val m = matrix
        m[0] = fx * rx; m[4] = 0f; m[8] = fx * rz; m[12] = fx * dr
        m[1] = fy * ux; m[5] = fy * uy; m[9] = fy * uz; m[13] = fy * du
        m[2] = a * bx; m[6] = a * by; m[10] = a * bz; m[14] = a * db + b
        m[3] = -bx; m[7] = -by; m[11] = -bz; m[15] = -db
    }
}
