package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

const val STEP_S = 1f / 240
const val GRAVITY = 14f          // units a second, every second; down is up in numbers
private const val FASTEST = 34f  // slow enough that nothing slips through a line in one step
private const val SLIP = 0.012f  // friction of a line
private const val ZIP_PUSH = 24f
private const val ZIP_TO = 27f
private const val SPRING = 0.82f
private const val SPRING_LEAST = 8f
private const val AIR_TURN = 9f  // how hard the sled turns to point where it flies
private const val AIR_CALM = 2.2f
private const val END_FELT = 0.45f // a bump over the end of a line is no crash
private const val CORNER = 0.5f   // from this hard a knock on, a corner in the line would cost speed
private const val KEPT = 0.92f   // and this much of it stays, unless the line turns by more than about 70 degrees
private const val PAWS = 11f     // the rider pushes along when it gets slow, enough for a slope of 50 degrees
private const val PAWS_TO = 8f
private const val MOST_TOUCHES = 24

/** Something stiff that slides over the lines: a few round feet around a middle. */
class Body(private val fx: FloatArray, private val fy: FloatArray, private val fr: FloatArray, /** Turning takes this much more than moving. */ private val heft: Float, /** 0 for a sled, 1 for a ball. */ private val roll: Boolean, /** Somebody on it pushes along. */ private val rider: Boolean = false) {
    var x = 0f; var y = 0f; var a = 0f; var vx = 0f; var vy = 0f; var w = 0f
    val speed get() = sqrt(vx * vx + vy * vy)

    /** What the last step found. */
    var touching = false; private set
    var zipping = false; private set
    var sprung = false; private set
    /** The rider is pushing: which way, and whether now. */
    var pushing = false; private set
    private var ahead = 1f
    /** How hard the hardest knock was, and on which foot. A spring never knocks. */
    var knock = 0f; private set
    var knockFoot = 0; private set
    /** Bits of the feet that touch. */
    var feet = 0; private set

    private val nx = FloatArray(MOST_TOUCHES); private val ny = FloatArray(MOST_TOUCHES); private val rx = FloatArray(MOST_TOUCHES); private val ry = FloatArray(MOST_TOUCHES)
    private val out = FloatArray(MOST_TOUCHES); private val push = FloatArray(MOST_TOUCHES); private val rub = FloatArray(MOST_TOUCHES); private val deep = FloatArray(MOST_TOUCHES); private val of = IntArray(MOST_TOUCHES)
    private var n = 0

    fun put(px: Float, py: Float, angle: Float, sx: Float, sy: Float, spin: Float) { x = px; y = py; a = angle; vx = sx; vy = sy; w = spin; touching = false; zipping = false; knock = 0f; feet = 0; pushing = false; ahead = if (sx < 0) -1f else 1f }

    fun step(pane: Pane, ax: Float, ay: Float) {
        vx += ax * STEP_S; vy += (GRAVITY + ay) * STEP_S
        val v = speed; if (v > FASTEST) { vx *= FASTEST / v; vy *= FASTEST / v }
        val bx = vx; val by = vy; touch(pane); solve()
        if (!roll) { carry(bx, by); if (rider) paws() }
        if (!touching && !roll) steer()
        x += vx * STEP_S; y += vy * STEP_S; a += w * STEP_S
        // Out of any line it has sunk into, a little at a time.
        for (i in 0 until n) if (deep[i] > 0.01f) { val k = (deep[i] - 0.01f) * 0.25f; x += nx[i] * k; y += ny[i] * k }
    }

    private fun touch(pane: Pane) {
        n = 0; feet = 0; zipping = false; sprung = false; knock = 0f; val c = cos(a); val s = sin(a)
        for (f in fx.indices) {
            val ox = fx[f] * c - fy[f] * s; val oy = fx[f] * s + fy[f] * c; val px = x + ox; val py = y + oy; val r = fr[f]
            pane.near(px - r, py - r, px + r, py + r)
            for (k in 0 until pane.hits) {
                if (n == MOST_TOUCHES) break
                val i = pane.found[k]; val t = pane.along(i, px, py); val qx = pane.x0[i] + (pane.x1[i] - pane.x0[i]) * t; val qy = pane.y0[i] + (pane.y1[i] - pane.y0[i]) * t
                val dx = px - qx; val dy = py - qy; val d = sqrt(dx * dx + dy * dy); if (d >= r || d < 1e-5f) continue
                val mx = dx / d; val my = dy / d; nx[n] = mx; ny[n] = my; rx[n] = ox - mx * r; ry[n] = oy - my * r; deep[n] = r - d; of[n] = f; push[n] = 0f; rub[n] = 0f; feet = feet or (1 shl f)
                val hit = -((vx - w * ry[n]) * mx + (vy + w * rx[n]) * my); out[n] = 0f
                when (pane.ink[i].toInt()) {
                    Ink.BOUNCE.ordinal -> if (hit > 1.2f) { out[n] = max(SPRING_LEAST, hit * SPRING); sprung = true }
                    else -> {
                        val felt = if (t == 0f || t == 1f) hit * END_FELT else hit; if (felt > knock) { knock = felt; knockFoot = f }
                        if (roll && hit > 2f) out[n] = hit * 0.35f
                        if (pane.ink[i].toInt() == Ink.ZIP.ordinal) zipping = true
                    }
                }
                n++
            }
        }
        touching = n > 0
    }

    private fun solve() {
        if (n == 0) return
        val turn = 1 / heft
        for (round in 0 until 8) for (i in 0 until n) {
            val ux = vx - w * ry[i]; val uy = vy + w * rx[i]; val cross = rx[i] * ny[i] - ry[i] * nx[i]
            val j = (out[i] - (ux * nx[i] + uy * ny[i])) / (1 + cross * cross * turn); val was = push[i]; push[i] = max(0f, was + j); val dj = push[i] - was
            vx += nx[i] * dj; vy += ny[i] * dj; w += cross * dj * turn
            // Across the line: next to nothing for a sled, while a ball rolls.
            val tx = -ny[i]; val ty = nx[i]; val side = (vx - w * ry[i]) * tx + (vy + w * rx[i]) * ty; val ct = rx[i] * ty - ry[i] * tx; val most = push[i] * if (roll) 0.6f else SLIP
            val g = -side / (1 + ct * ct * turn); val old = rub[i]; rub[i] = (old + g).coerceIn(-most, most); val dg = rub[i] - old
            vx += tx * dg; vy += ty * dg; w += ct * dg * turn
        }
        if (zipping) { val v = speed; if (v in 0.2f..ZIP_TO) { val k = 1 + ZIP_PUSH * STEP_S / v; vx *= k; vy *= k } }
        if (roll) { val k = exp(-0.25f * STEP_S); w *= k; vx *= k }
    }

    /** Lines drawn by hand have corners. A sled goes round them with nearly all of its speed. */
    private fun carry(bx: Float, by: Float) {
        if (!touching || sprung || knock < CORNER) return
        val was = sqrt(bx * bx + by * by) * KEPT; val now = speed; if (now < 0.3f || now >= was || bx * vx + by * vy < 0.34f * (was / KEPT) * now) return
        vx *= was / now; vy *= was / now
    }

    /** The slower the sled, the harder the push, the way it was going. */
    private fun paws() {
        pushing = false; if (abs(vx) > 5f) ahead = if (vx > 0) 1f else -1f
        val v = speed; if (!touching || sprung || v > PAWS_TO) return
        var tx = 0f; var ty = 0f; for (i in 0 until n) if (of[i] != HEAD) { tx -= ny[i]; ty += nx[i] }
        val d = sqrt(tx * tx + ty * ty); if (d < 0.01f) return
        if (tx * ahead < 0) { tx = -tx; ty = -ty }; if (ty > 0.35f * d) return // downhill it goes by itself
        val k = PAWS * (1 - v / PAWS_TO) * STEP_S / d; vx += tx * k; vy += ty * k; pushing = true
    }

    /** In the air the nose turns to where the sled is going, so that it lands on its runners. */
    private fun steer() {
        w *= exp(-AIR_CALM * STEP_S)
        val v = speed; if (v < 2f) return
        var want = if (vx >= 0) atan2(vy, vx) else atan2(-vy, -vx); want = want.coerceIn(-0.95f, 0.95f)
        var off = (want - a) % (2 * PI.toFloat()); if (off > PI) off -= 2 * PI.toFloat(); if (off < -PI) off += 2 * PI.toFloat()
        // A sled that is mostly upside down goes on turning the way it does.
        val pull = if (abs(off) > 2.2f && abs(w) > 1f) (if (w > 0) 1f else -1f) * 1.5f else off
        w += pull * AIR_TURN * min(1f, v / 8) * STEP_S
    }

    /** Thrown off something round at ([ox], [oy]) with [speed]. */
    fun thrown(ox: Float, oy: Float, speed: Float) {
        val dx = x - ox; val dy = y - oy; val d = max(0.01f, sqrt(dx * dx + dy * dy)); val mx = dx / d; val my = dy / d; val v = vx * mx + vy * my
        vx += (max(speed, -v * 0.8f) - v) * mx; vy += (max(speed, -v * 0.8f) - v) * my
    }

    companion object {
        /** Which foot is the rider's head. */
        const val HEAD = 5
        /** Runners with a nose that turns up, and somebody on top. */
        fun sled(rider: Boolean) = Body(if (rider) floatArrayOf(-0.95f, -0.32f, 0.32f, 0.92f, 1.25f, -0.1f) else floatArrayOf(-0.95f, -0.32f, 0.32f, 0.92f, 1.25f), if (rider) floatArrayOf(0.36f, 0.38f, 0.38f, 0.34f, 0.12f, -0.85f) else floatArrayOf(0.36f, 0.38f, 0.38f, 0.34f, 0.12f),
            if (rider) floatArrayOf(0.22f, 0.22f, 0.22f, 0.22f, 0.22f, 0.5f) else FloatArray(5) { 0.22f }, 0.62f, roll = false, rider = rider)
        fun ball() = Body(floatArrayOf(0f), floatArrayOf(0f), floatArrayOf(0.68f), 0.2f, roll = true)
    }
}
