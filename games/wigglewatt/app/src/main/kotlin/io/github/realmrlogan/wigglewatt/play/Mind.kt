package io.github.realmrlogan.wigglewatt.play

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private val WAYS = floatArrayOf(0f, .25f, -.25f, .55f, -.55f, .95f, -.95f, 1.4f, -1.4f, 1.9f, -1.9f, 2.5f, -2.5f)

/** What the rivals think. A few times a second each one picks something to want, then the clearest way there. */
class Mind(private val a: Arena, private val random: Random) {
    fun step(w: Wiggler, dt: Float) {
        w.think -= dt
        if (w.think > 0f) return
        val wit = a.wit
        w.think = 0.26f - 0.16f * wit + random.nextFloat() * 0.06f
        w.hurry = false
        want(w, wit)
        steer(w, w.gx, w.gy, 3.6f + 6f * wit, 1f - 0.75f * wit, wit > 0.35f)
    }

    private fun want(w: Wiggler, wit: Float) {
        when (w.temper) {
            Temper.CUTTER, Temper.COILER -> {
                val v = victim(w, 9f + 9f * wit)
                if (v != null && w.long > 13f) {
                    val d = hypot(v.x - w.x, v.y - w.y)
                    if (w.temper == Temper.CUTTER) { // to a place just in front of it, faster than it can get there
                        val lead = 2.6f + d * (0.35f + 0.35f * wit); w.gx = v.ahead(lead); w.gy = v.aheadY(lead)
                        w.hurry = w.watts > 16f && d < 10f && random.nextFloat() < 0.35f + 0.6f * wit
                    } else { // round and round it, a little closer each time
                        val r = max(2.6f, w.long / 9f); val at = atan2(w.y - v.y, w.x - v.x) + 0.8f * w.turnOf
                        w.gx = v.x + cos(at) * r; w.gy = v.y + sin(at) * r
                        w.hurry = w.watts > 24f && d < 8f && random.nextFloat() < 0.2f + 0.7f * wit
                    }
                    return
                }
            }
            else -> {}
        }
        // The best spark out of a handful.
        var best = -1; var most = 0f; val far = 7f + 9f * wit
        repeat(if (w.temper == Temper.DASHER) 46 else 26) {
            val i = random.nextInt(SPARKS)
            if (a.sWorth[i] > 0f && a.sTo[i] < 0) { val d = hypot(a.sx[i] - w.x, a.sy[i] - w.y); if (d < far) { val s = a.sWorth[i] / (1.5f + d); if (s > most) { most = s; best = i } } }
        }
        if (best >= 0) {
            w.gx = a.sx[best]; w.gy = a.sy[best]
            w.hurry = w.temper == Temper.DASHER && a.sWorth[best] > 0.6f && w.watts > 15f
        } else if (random.nextFloat() < 0.2f || hypot(w.gx - w.x, w.gy - w.y) < 2f) { val t = random.nextFloat() * 6.28f; val d = random.nextFloat() * a.level.size * 0.8f; w.gx = cos(t) * d; w.gy = sin(t) * d }
    }

    /** Someone near to bother. The player more often than the others, and never someone who can't be hurt. */
    private fun victim(w: Wiggler, reach: Float): Wiggler? {
        var found: Wiggler? = null; var least = reach
        for (v in a.wigglers) {
            if (v === w || !v.alive || v.insulated > 0f) continue
            val d = hypot(v.x - w.x, v.y - w.y) * if (v.id == 0) 0.75f else 1f
            if (d < least) { least = d; found = v }
        }
        return found
    }

    /** Turns [w] to the way that's clear furthest and nearest to where (tx, ty) is. Also what the tests' player steers with. */
    fun steer(w: Wiggler, tx: Float, ty: Float, look: Float, slips: Float, wary: Boolean) {
        val to = atan2(ty - w.y, tx - w.x); var best = to; var most = -99f
        for (k in WAYS) {
            val way = to + k; val clear = a.clear(w, way, look, wary)
            val s = clear / look * 5f - abs(k) * 0.9f - (if (clear < 1.6f) 6f else 0f) - abs(wrap(way - w.heading)) * 0.25f
            if (s > most) { most = s; best = way }
        }
        w.want = wrap(best + (random.nextFloat() - 0.5f) * slips)
        if (most < 1f && w.hurry) w.hurry = false
    }
}
