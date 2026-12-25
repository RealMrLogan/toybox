package io.github.realmrlogan.swishtail.play

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

const val DT = 1f / 120

/**
 * A scripted player. Every [pause] seconds it swipes once, taking [swipe] seconds.
 * A careful one looks for the line through the most fruit and stays off blots. A careless one swipes at the nearest thing, any way.
 */
class Hand(private val run: Run, private val pause: Float, private val careful: Boolean, seed: Int = 1, private val swipe: Float = 0.16f) {
    private val r = Random(seed)
    private val goal = if (seed % 2 == 0) run.picture?.flourish ?: 0 else 0 // every other one waits for a full row
    private var wait = pause
    private var t = 0.0
    private var going = -1f
    private var fx = 0f; private var fy = 0f; private var tx = 0f; private var ty = 0f

    fun play(limit: Float = 200f): Run {
        var s = 0f
        while (!run.over && s < limit) { step(); s += DT }
        return run
    }

    fun step() {
        run.step(DT); t += DT
        if (going >= 0f) {
            going += DT
            val k = (going / swipe).coerceAtMost(1f)
            run.move(0, fx + (tx - fx) * k, fy + (ty - fy) * k, t)
            if (k == 1f) { run.lift(0); going = -1f; wait = pause }
            return
        }
        wait -= DT
        if (wait <= 0f && aim()) { run.touch(0, fx, fy, t); going = 0f }
    }

    /** Where a flyer will be when the swipe gets to it. */
    private fun Flyer.soonX() = x + (if (motion == Motion.HANG || motion == Motion.FALL) 0f else vx) * swipe / 2
    private fun Flyer.soonY() = y + (if (motion == Motion.HANG) 0f else vy) * swipe / 2

    private fun aim(): Boolean {
        val b = run.big
        if (careful && b != null && b.here && b.age > 1.5f && r.nextFloat() < 0.6f) return line(b.x, b.y, b.line, b.radius * 1.5f)
        val seen = run.air.filter { it.live && it.age > 0.35f && it.y in 0.6f..9.6f && kotlin.math.abs(it.x) < run.halfWidth && it.cool < 0.1f }
        val fruit = seen.filter { it.kind != Kind.BLOT }
        if (fruit.isEmpty()) return false
        if (!careful) { val f = fruit.random(r); return line(f.soonX(), f.soonY(), if (f.kind == Kind.BAMBOO && r.nextFloat() < 0.6f) f.turn else r.nextFloat() * PI.toFloat(), 2.2f) }
        var best = 0; var bestF = fruit[0]; var bestA = 0f
        for (f in fruit) for (i in 0 until 24) {
            val a = (i * PI / 24).toFloat()
            var n = 0
            for (o in seen) {
                val dx = o.soonX() - f.soonX(); val dy = o.soonY() - f.soonY()
                if (hypot(dx, dy) > 7f) continue
                val off = kotlin.math.abs(dx * sin(a) - dy * cos(a))
                if (o.kind == Kind.BLOT) { if (off < 1.1f) n -= 20 } else if (off < o.kind.radius && (o.kind != Kind.BAMBOO || lineAngle(a, o.turn) < 0.7f)) n++
            }
            if (n > best) { best = n; bestF = f; bestA = a }
        }
        if (best < goal && run.air.any { it.live && it.kind != Kind.BLOT && it !in seen }) return false // the rest of the row is on its way
        return best > 0 && line(bestF.soonX(), bestF.soonY(), bestA, 7.4f)
    }

    private fun line(x: Float, y: Float, a: Float, l: Float): Boolean {
        fx = x - cos(a) * l; fy = y - sin(a) * l; tx = x + cos(a) * l; ty = y + sin(a) * l
        return true
    }
}
