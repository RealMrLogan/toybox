package io.github.realmrlogan.skiddlefrost.play

import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** A finger that follows the way, [shake] units off it here and there. */
fun lay(run: Run, way: List<Guide>, shake: Float = 0f, seed: Long = 1) {
    val r = Random(seed)
    for (g in way) {
        run.pen.ink = g.ink; val p = g.points; val a = r.nextFloat() * 6; val b = r.nextFloat() * 6
        for (i in 0 until p.size / 2) { val x = p[i * 2] + shake * sin(a + i * 0.385f); val y = p[i * 2 + 1] + shake * sin(b + i * 0.315f); if (i == 0) run.pen.start(x, y) else run.pen.move(x, y) }
        run.pen.lift()
    }
}

/** Somebody who sees where to go, but draws it roughly: only a few turning points, each up to twice [off] away. */
fun rough(run: Run, way: List<Guide>, off: Float, seed: Long) {
    val r = Random(seed * 7919)
    for (g in way) {
        val p = g.points; val keys = arrayListOf(p[0], p[1]); var far = 0f; var next = 4 + r.nextFloat() * 3
        for (i in 2 until p.size - 1 step 2) { far += hypot(p[i] - p[i - 2], p[i + 1] - p[i - 1]); if (far >= next && i < p.size - 6) { keys += p[i]; keys += p[i + 1]; next = far + 4 + r.nextFloat() * 3 } }
        keys += p[p.size - 2]; keys += p[p.size - 1]
        val c = curve(FloatArray(keys.size) { keys[it] + (r.nextGaussian() * off).toFloat().coerceIn(-2 * off, 2 * off) })
        run.pen.ink = g.ink; for (i in 0 until c.size - 1 step 2) if (i == 0) run.pen.start(c[0], c[1]) else run.pen.move(c[i], c[i + 1]); run.pen.lift()
    }
}

fun ridden(run: Run): Run { run.ride(); while (!run.over) run.step(); return run }

/** Plays the endless run: draws ahead of the sled, over the burrs and past the warm glass. */
class Dasher(private val run: Run) {
    private var px = 0f; private var on = false

    fun step() {
        val ahead = run.x + 11f
        if (!on) { if (run.x < 14f) return; px = 24f; run.pen.ink = Ink.SLIDE; run.pen.start(px, run.courseLine(px) + 0.7f); on = true }
        while (px < ahead) {
            px += 0.4f; var y = run.courseLine(px) + 0.75f
            for (t in run.things) if (t.kind == ThingKind.BURR && abs(t.x - px) < 5) { val up = t.y - run.courseLine(t.x); if (up > 0 && up < 3f) y -= 3f - up }
            for (q in run.holes!!) { val past = px - (q[0] - q[2]); if (past > 0 && past < 22f) y += 3.4f * min(1f, past / 2f) * min(1f, (22f - past) / 14f) }
            if (run.left < 3f) return
            run.pen.move(px, y); if (!run.pen.down) run.pen.start(px, y)
        }
    }
}
