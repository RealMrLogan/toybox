package io.github.realmrlogan.dabblewing.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/**
 * A scripted player. The good one looks where Dab would land curled up, and dives when that's down a slope.
 * One that [seeks] steers for the next sun when it can. One with a [lag] only follows the hill under Dab, late,
 * and now and then ([slips]) does nothing at all.
 */
class Bot(private val run: Run, seed: Int = 1, private val lag: Float = 0f, private val slips: Float = 0f, private val seeks: Boolean = false) {
    private val random = Random(seed)
    private val h = run.hills
    private var wait = 0f; private var next = false; private var steps = 0

    fun play(most: Float = 400f): Run { while (!run.over && run.time < most) step(); return run }

    fun step() {
        if (lag > 0f && !(seeks && sun() != null)) { wait -= STEP_S; if (wait <= 0f) { run.tucked = next; wait = lag * (0.6f + 0.8f * random.nextFloat()); if (random.nextFloat() >= slips) next = down(run.x) } }
        else if (steps++ % 6 == 0) { if (wait > 0f) wait -= 6 * STEP_S else if (random.nextFloat() < 0.012f) wait = 0.25f else run.tucked = (if (seeks) sun()?.let(::towards) else null) ?: good() } // nobody is that good all the time
        run.step()
    }

    private fun down(x: Float) = h.ground(x) != NOWHERE && !h.water(x + 1f) && h.slope(x) < -0.12f
    private fun good(): Boolean {
        if (run.onGround) return down(run.x) && !h.water(run.x + run.vx * 0.12f)
        if (h.inside(h.drafts, run.x) != null) return false
        var x = run.x; var y = run.y; val vx = run.vx; var vy = run.vy; val d = 1f / 40
        repeat(160) {
            vy -= HEAVY * d; x += vx * d; y += vy * d; val g = h.ground(x)
            if (g == NOWHERE) { if (y < h.bed(x)) return false } else if (y <= g) { val s = h.slope(x); val into = abs(vx * s - vy) / (hypot(1f, s) * hypot(vx, vy)); return s < -0.12f && into < SWOOP_LOSS && !h.water(x) }
        }
        return false
    }

    /** The next sun, if Dab is in the air not far from it. */
    private fun sun(): Item? = if (run.onGround) null else h.items.firstOrNull { it.kind == ItemKind.SUN && !it.taken && it.x > run.x && it.x < run.x + 45f }

    /** Tries out a few ways to get to [s], and takes the first step of the best. Null if none comes near. */
    private fun towards(s: Item): Boolean? {
        var best = 2.0f; var how: Boolean? = null
        for (first in listOf(false, true)) for (turn in 0..24) {
            var x = run.x; var y = run.y; var vy = run.vy; val d = 1f / 40; var near = 99f
            for (k in 0..120) { vy -= (if ((k < turn * 2) == first) HEAVY else LIGHT) * d; x += run.vx * d; y += vy * d; near = min(near, hypot(x - s.x, y + DAB_R - s.y)); if (x > s.x + 2 || y < h.bed(x)) break }
            if (near < best) { best = near; how = if (turn == 0) !first else first }
        }
        return how
    }
}
