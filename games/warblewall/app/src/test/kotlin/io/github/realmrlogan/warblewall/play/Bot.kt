package io.github.realmrlogan.warblewall.play

import kotlin.math.max
import kotlin.random.Random

const val FRAME = 1f / 60

/**
 * A scripted player. It means to tap a tile on the gold line, but is off by up to about [shaky] seconds, needs at least [rest] seconds
 * between taps, and once in a while ([wrong]) touches the wrong lane.
 */
class Bot(private val shaky: Float = 0f, private val rest: Float = 0f, private val wrong: Float = 0f, seed: Int = 1) {
    private val r = Random(seed); private var row = -1; private var off = 0f; private var astray = false; private var idle = 9f; private var lifted = -1f; private var down = -1f

    fun step(run: Run) {
        idle += FRAME
        if (down >= 0f && run.holding < 0) { run.lift(down); down = -1f }
        val at = run.next; if (run.over || at >= run.chart.rows.size) return
        if (at != row) { row = at; off = (r.nextFloat() + r.nextFloat() - 1f) * shaky; astray = r.nextFloat() < wrong }
        val t = run.chart.rows[at]
        val due = run.state == State.WAITING || run.at >= t.at + run.chart.tall / 2 + off * run.speed
        if (!due || idle < rest) return
        if (astray && run.state == State.PLAYING) { astray = false; idle = 0f; val l = (0 until LANES).first { it != t.lane && it != t.other }; run.touch(l + .5f); run.lift(l + .5f); return }
        val lane = if (t.kind == Kind.PAIR) (if (run.part and 1 == 0) t.lane else t.other) else if (t.floats && run.across(t) > .5f) t.other else t.lane
        idle = if (t.kind == Kind.PAIR && run.part == 0) max(rest, .03f) else 0f
        run.touch(lane + .5f)
        if (run.holding >= 0) down = lane + .5f else run.lift(lane + .5f)
    }
}

fun finish(run: Run, bot: Bot, seconds: Int = 400): Run {
    var n = 0; while (!run.over && n++ < seconds * 60) { bot.step(run); run.step(FRAME); run.eachSound { }; run.clear() }; return run
}
