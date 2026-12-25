package io.github.realmrlogan.dangledusk.play

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

const val NODES = 12
private const val FALL = 14f
/** Seconds that a cut thread takes to go. */
const val FRAY = 0.9f

/** How a thread hangs and swings. Only for looks, and for where a finger can cut it: what pulls on the spark is in [Stage]. */
class Strand {
    val x = FloatArray(NODES); val y = FloatArray(NODES)
    private val ox = FloatArray(NODES); private val oy = FloatArray(NODES)
    /** The first node after the cut; 0 while whole. */
    var cut = 0; private set
    var gone = 0f; private set
    private var link = 0f

    fun lay(ax: Float, ay: Float, bx: Float, by: Float) { cut = 0; gone = 0f; for (i in 0 until NODES) { val k = i / (NODES - 1f); x[i] = ax + (bx - ax) * k; y[i] = ay + (by - ay) * k; ox[i] = x[i]; oy[i] = y[i] } }
    fun snip(at: Int) { cut = at.coerceIn(1, NODES - 1) }

    /** From its pin at [ax] to the spark at [bx], [len] long. [held] is false once nothing holds the lower end. */
    fun step(dt: Float, ax: Float, ay: Float, bx: Float, by: Float, len: Float, held: Boolean) {
        if (cut > 0) gone += dt / FRAY else link = len / (NODES - 1)
        for (i in 0 until NODES) { val vx = (x[i] - ox[i]) * 0.985f; val vy = (y[i] - oy[i]) * 0.985f; ox[i] = x[i]; oy[i] = y[i]; x[i] += vx; y[i] += vy - FALL * dt * dt }
        repeat(if (cut > 0) 5 else 9) {
            x[0] = ax; y[0] = ay; if (held) { x[NODES - 1] = bx; y[NODES - 1] = by }
            for (i in 1 until NODES) {
                if (i == cut) continue
                val dx = x[i] - x[i - 1]; val dy = y[i] - y[i - 1]; val d = hypot(dx, dy); if (d <= link || d == 0f) continue
                val k = (d - link) / d * 0.5f; x[i] -= dx * k; y[i] -= dy * k; x[i - 1] += dx * k; y[i - 1] += dy * k
            }
        }
        x[0] = ax; y[0] = ay; if (held) { x[NODES - 1] = bx; y[NODES - 1] = by }
    }

    /** Which link the line from p to q goes through, or 0. */
    fun crossed(px: Float, py: Float, qx: Float, qy: Float): Int { if (cut == 0) for (i in 1 until NODES) if (cross(px, py, qx, qy, x[i - 1], y[i - 1], x[i], y[i])) return i; return 0 }
}

private fun side(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
fun cross(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float, dx: Float, dy: Float): Boolean {
    if (max(ax, bx) < min(cx, dx) || max(cx, dx) < min(ax, bx) || max(ay, by) < min(cy, dy) || max(cy, dy) < min(ay, by)) return false
    return side(ax, ay, bx, by, cx, cy) * side(ax, ay, bx, by, dx, dy) <= 0f && side(cx, cy, dx, dy, ax, ay) * side(cx, cy, dx, dy, bx, by) <= 0f
}
