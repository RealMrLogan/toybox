package io.github.realmrlogan.skiddlefrost.play

import java.util.Random
import kotlin.math.abs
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
