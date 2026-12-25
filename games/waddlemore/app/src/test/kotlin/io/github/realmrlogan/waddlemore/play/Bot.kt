package io.github.realmrlogan.waddlemore.play

import kotlin.math.abs
import kotlin.random.Random

/** A scripted player. It gets [good] of its sums right, takes [lag] seconds to act, and steers round what it sees. */
class Bot(val run: Run, seed: Int, private val good: Float = 0.9f, private val lag: Float = 0.25f, private val eager: Boolean = true) {
    private val random = Random(seed)
    private var known: Gate? = null; private var choice = 0f; private var at = 0f; private var next = 0f
    fun step() { look(); run.step() }

    /** Looks at the road and steers. */
    fun look() {
        val g = run.gate
        if (g !== known) { known = g; if (g != null) { choice = g.middle(choose(g)); val seen = g.nest?.steps == 2 && g.last; at = run.time + if (seen) 0.2f else 0.8f + (if (seen) 0.3f else random.nextFloat() * 2f) } }
        if (g != null) { if (run.time > at) { if (abs(run.aim - choice) > 0.01f) run.aim = choice; if (eager) run.go() } }
        else if (run.time > next) { next = run.time + lag; steer() }
    }

    private fun choose(g: Gate): Int {
        val right = if (g.nest == null) g.signs.indices.maxBy { g.signs[it].of(run.n) } else {
            val then = run.gates.firstOrNull { it !== g && it.nest === g.nest && it.went < 0 }
            g.signs.indices.firstOrNull { i -> val m = g.signs[i].of(run.n); if (then == null) m == g.nest!!.target else then.signs.any { it.of(m) == g.nest!!.target } } ?: 0
        }
        return if (random.nextFloat() < good) right else (right + 1 + random.nextInt(g.signs.size - 1)) % g.signs.size
    }

    private fun steer() {
        val x = run.x; val b = run.bars.filter { it.x1 > x && it.x0 < x + 5f }.minByOrNull { it.x0 }
        if (b != null) { val same = run.bars.filter { it.x0 == b.x0 }; val lo = same.filter { it.y0 <= -ROAD + 0.1f }.maxOfOrNull { it.y1 } ?: -ROAD; val hi = same.filter { it.y1 >= ROAD - 0.1f }.minOfOrNull { it.y0 } ?: ROAD; run.aim = (lo + hi) / 2; return }
        val m = run.movers.filter { it.x > x - 1f && it.x < x + 5f }.minByOrNull { it.x }
        if (m != null) { val t = run.time + (m.x - x) / 3f; run.aim = if (m.kind == Piece.MALLETS || m.kind == Piece.TOPS) (if (m.y > 0) -1.7f else 1.7f) else if (m.atY(t) > 0) -2f else 2f; return }
        val s = run.bands.filter { it.x > x - 1f && it.x < x + 7f && it.left > 0 }
        if (s.isNotEmpty()) { val far = s.sumOf { if (it.y < 0) it.left else 0 }; val near = s.sumOf { if (it.y > 0) it.left else 0 }; run.aim = if (far <= near) -2f else 2f; return }
        run.loose.firstOrNull { !it.taken && it.x > x && it.x < x + 5f }?.let { run.aim = it.y }
    }

    fun play(most: Float = 600f): Run { while (!run.over && run.time < most) step(); return run }
}
