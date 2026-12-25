package io.github.realmrlogan.tanglewick.play

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Plays a maze with a finger that thinks every [react] seconds and looks [ahead] tiles down each way for orcs.
 * [slips] is how often it does something silly. [Bot.SHARP] is a good player and [Bot.CHILD] one of about seven.
 */
class Bot(private val react: Float, private val ahead: Int, private val slips: Float, seed: Int = 1) {
    companion object {
        fun sharp(seed: Int = 1) = Bot(0.08f, 9, 0f, seed)
        fun child(seed: Int = 1) = Bot(0.32f, 5, 0.09f, seed)
    }
    private val rng = Random(seed)

    fun play(run: Run, limit: Float = 240f): Run {
        val m = run.maze; val orcs = Field(m.size); val mine = Field(m.size); val first = IntArray(m.size); var think = 0f; var slip = -1
        var wantChest = rng.nextFloat() < 0.75f
        while (!run.over && run.time < limit) {
            think -= 1f / 60
            if (think <= 0) {
                think = react * (0.7f + 0.6f * rng.nextFloat())
                run.events.clear()
                val i = run.wick.on
                val near = run.orcs.filter { it.mood != Mood.SLEEP && it.mood != Mood.EAT }.minOfOrNull { hypot(it.px - run.x, it.py - run.y) } ?: 99f
                if (near < 2.4f && run.safe <= 0 && rng.nextFloat() < 0.5f - slips * 3) for (s in listOf(Special.CLOAK, Special.BOOTS, Special.BELL, Special.PIE)) if (run.use(s)) break
                orcs.clear(); for (o in run.orcs) if (o.mood != Mood.SLEEP) orcs.from(m.at(Math.round(o.px), Math.round(o.py))); orcs.spread(m) { true }
                fun ok(t: Int, steps: Int) = run.canStand(t) && (steps > ahead || run.safe > steps / WICK || run.cloak > steps / WICK || orcs.dist[t] > steps * 0.95f + 1.2f) && !(m.ground[t] == Ground.VENT && steps < 3 && run.vent(t) > 0)
                mine.clear(); mine.from(i); first.fill(-1)
                val start = i; var head = 0; var go = -1; var best = -1; var bestAt = -1
                while (head < mine.count()) {
                    val a = mine.at(head++)
                    if (a != start && go < 0 && (if (run.gateOpen && !(wantChest && !run.chest)) a == m.gate else m.runes.indices.any { m.runes[it] == a && !run.got[it] } || (wantChest && !run.chest && a == m.chest))) { go = first[a]; break }
                    if (a != start && mine.dist[a] <= ahead && orcs.dist[a] - mine.dist[a] > bestAt) { bestAt = orcs.dist[a] - mine.dist[a]; best = first[a] }
                    for (d in 0..3) {
                        var n = a + m.step[d]; var far = mine.dist[a] + 1
                        if (!m.open[n] || !ok(n, far)) continue
                        while (m.ground[n] == Ground.ICE && m.open[n + m.step[d]] && run.canStand(n + m.step[d])) { n += m.step[d]; far++ } // it knows it will slide
                        if (m.twin[n] >= 0) n = m.twin[n]
                        if (mine.dist[n] == FAR && ok(n, far)) { mine.from(n, far); first[n] = if (a == start) d else first[a] }
                    }
                }
                slip = if (rng.nextFloat() < slips) rng.nextInt(4) else -1
                run.steer(if (slip >= 0) slip else if (go >= 0) go else best)
                if (run.time > limit * 0.6f) wantChest = false
            }
            run.step(1f / 60)
        }
        return run
    }
}

/** The nearest way to the next goal, and away from any orc that comes close: for tests that play through the real screens. */
class Steersman(private val run: Run) {
    private val field = Field(run.maze.size); private val orcs = Field(run.maze.size)
    fun way(): Int {
        val m = run.maze; val i = run.wick.on
        orcs.clear(); for (o in run.orcs) if (o.mood != Mood.SLEEP) orcs.from(m.at(Math.round(o.px), Math.round(o.py))); orcs.spread(m) { true }
        for (far in 7 downTo 2) {
            field.clear(); field.from(run.nextGoal()); field.spread(m) { it == i || orcs.dist[it] > far }
            val d = (0..3).filter { m.open[i + m.step[it]] }.minByOrNull { field.dist[i + m.step[it]] } ?: return -1
            if (field.dist[i + m.step[d]] < FAR) return d
        }
        return (0..3).filter { m.open[i + m.step[it]] }.maxByOrNull { orcs.dist[i + m.step[it]] * 10 + m.ways(i + m.step[it]) } ?: -1
    }
}
