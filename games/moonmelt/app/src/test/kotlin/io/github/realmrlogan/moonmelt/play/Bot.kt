package io.github.realmrlogan.moonmelt.play

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/** A scripted player. A careful one looks for a match to drop on; one with [slips] lets go just anywhere that often. */
class Bot(private val run: Run, seed: Int, private val slips: Float = 0f) {
    private val random = Random(seed)

    /** Plays until the night ends, or for [seconds]. */
    fun play(seconds: Float = 900f): Run {
        while (!run.over && run.time < seconds) {
            if (run.ready) {
                if (run.danger > 0.45f && run.breaths > 0) run.blow()
                run.aim(if (random.nextFloat() < slips) (random.nextFloat() * 2 - 1) * run.night.jar.mouth else choose(run))
                run.drop()
            }
            repeat(if (slips > 0f) 90 else 100) { if (!run.over) run.step(); run.eachEvent {} }
        }
        return run
    }
}

/** Tries places along the mouth: best on a match, else low down, small by small. */
fun choose(run: Run): Float {
    val r = if (run.heldStuff == Stuff.PRISM) PRISM_R else run.held.r
    val w = run.night.jar.mouth - r - 0.05f
    var best = 0f; var most = -1e9f
    for (i in 0..48) {
        val x = -w + 2 * w * i / 48
        var y = r; var on: Piece? = null
        for (p in run.pile.pieces) if (p.live) {
            val dx = abs(p.x - x); val s = p.r + r
            if (dx < s) { val top = p.y + sqrt(s * s - dx * dx); if (top > y) { y = top; on = p } }
        }
        for (g in run.pile.pegs) { val dx = abs(g.x - x); val s = g.r + r; if (dx < s) y = maxOf(y, g.y + sqrt(s * s - dx * dx)) }
        var good = -y
        val o = on
        if (o != null && !o.frosted && o.stuff == Stuff.GLASS) {
            val step = o.glim.ordinal - run.held.ordinal
            good += when { run.heldStuff == Stuff.PRISM -> o.glim.ordinal * 2f; step == 0 -> 9f - abs(o.x - x); step == 1 -> 1.5f; step < 0 -> -2.5f; else -> -0.3f * step }
        }
        // Melting beside frost or soot is worth more.
        if (o != null && o.glim == run.held) for (p in run.pile.pieces) if (p.live && (p.frosted || p.stuff == Stuff.SOOT) && abs(p.x - o.x) + abs(p.y - o.y) < p.r + o.r + 1.2f) good += 1.5f
        if (good > most) { most = good; best = x }
    }
    return best
}
