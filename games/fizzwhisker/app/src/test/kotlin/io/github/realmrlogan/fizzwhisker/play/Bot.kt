package io.github.realmrlogan.fizzwhisker.play

import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

private const val DEEP = 13        // moments that are looked ahead
private const val MOMENT = 12      // steps to each
private const val WIDE = 26        // ways that are kept at each

/**
 * A scripted player. It tries out ways to fly, on copies of the captain, and takes the first step of the best.
 * One with a [lag] sees everything late, and one that [slips] now and then does nothing for a while, as people do.
 */
class Bot(private val run: Run, seed: Int = 1, private val lag: Float = 0f, private val slips: Float = 0f, private val greedy: Boolean = true, private val gasps: Float = 0.5f) {
    private val random = Random(seed)
    private class Way { val b = Body(); var first = false; var cost = 0f }
    private var now = Array(WIDE * 2) { Way() }; private var next = Array(WIDE * 2) { Way() }
    private var steps = 0; private var wait = 0f; private var asleep = 0f
    private val queue = ArrayDeque<Boolean>()

    fun play(most: Float = 900f): Run { while (!run.over && run.time < most) step(); return run }

    fun step() { think(1); run.step() }

    /** Only decides. For when the screen moves the run on, two steps to a frame. */
    fun think(each: Int = 2) {
        if (run.phase == Run.Phase.GASP) { if (run.since > 0.5f && random.nextFloat() < 0.02f && (abs(run.needle - 0.5f) < 0.07f) == (random.nextFloat() < gasps)) run.gasp() }
        else if (steps.also { steps += each } % MOMENT == 0) {
            if (asleep > 0f) asleep -= MOMENT * STEP_S else if (random.nextFloat() < slips * MOMENT * STEP_S) asleep = 0.35f
            else { queue.addLast(plan()); while (queue.size > (lag / (MOMENT * STEP_S)).toInt() + 1) queue.removeFirst(); run.held = queue.first() }
        }
    }

    private fun danger(b: Body, t: Float): Float {
        val x = run.x + run.vx * t; var c = 0f
        if (run.fizz > t) return 0f
        for (i in 0 until run.count) {
            val o = run.things[i]
            if (o.hurts) {
                if (o.kind != Kind.BEAM && o.kind != Kind.CORK && abs(o.x + o.vx * t - x) > 3.4f) continue
                val g = if (o.kind == Kind.CORK && o.age in 0f..CORK_WARN_S) cork(o, x, b.y, t) else o.gap(x, b.y, t)
                val r = b.radius
                if (g < r + 0.05f) c += 1000f * (1f - t * 0.3f) else if (g < r + 0.45f) c += (r + 0.45f - g) * 22f
            } else if (greedy && o.kind != Kind.BOT && abs(o.x - x) < 0.7f && abs(o.y - b.y) < 0.8f) c -= if (o.kind == Kind.CAP) 1.2f else 40f
        }
        return c
    }
    /** Where a cork that is still warned of will be, as far as anybody can tell. */
    private fun cork(o: Thing, x: Float, y: Float, t: Float): Float { val f = o.age + t - CORK_WARN_S; return if (f < 0) FAR else maxOf(0f, abs(run.x + run.vx * (CORK_WARN_S - o.age) + run.ahead + 1.2f - 6.5f * f - x) - 0.45f) + abs(y - o.y) - 0.24f }

    private fun plan(): Boolean {
        var n = 1; now[0].b.copy(run.body); now[0].cost = 0f
        for (deep in 1..DEEP) {
            var m = 0
            for (i in 0 until n) for (h in 0..1) {
                val from = now[i]; val to = next[m++]; to.b.copy(from.b); to.cost = from.cost; to.first = if (deep == 1) h == 1 else from.first
                for (k in 0 until MOMENT) { to.b.step(h == 1, STEP_S); if (k == MOMENT / 2 - 1) to.cost += danger(to.b, (deep - 0.5f) * MOMENT * STEP_S) }
                to.cost += danger(to.b, deep * MOMENT * STEP_S) + abs(to.b.y - 4f) * 0.15f
            }
            // The best of those that aren't all in the same spot.
            java.util.Arrays.sort(next, 0, m) { a, b -> a.cost.compareTo(b.cost) }
            n = 0
            for (i in 0 until m) { if (n == WIDE) break; val w = next[i]; var twin = false; for (j in 0 until n) if (abs(next[j].b.y - w.b.y) < 0.12f && abs(next[j].b.vy - w.b.vy) < 1f && next[j].b.up == w.b.up) { twin = true; break }; if (!twin) { next[i] = next[n]; next[n] = w; n++ } }
            val t = now; now = next; next = t
        }
        var best = now[0]; for (i in 1 until n) if (now[i].cost < best.cost) best = now[i]
        return best.first
    }
}
