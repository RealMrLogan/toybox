package io.github.realmrlogan.hopstitch.play

import kotlin.math.abs
import kotlin.math.roundToInt

private const val TICK = 0.185f     // a hop, and the frame it ends in
private const val AHEAD = 34        // ticks looked ahead
private const val WIDE = 2 * EDGE + 1

/** Plays by looking a few seconds ahead for a safe way. It sees only what a player could work out by watching. */
class Autopilot(private val run: Run, private val margin: Float = 0.12f) {
    private class Node(val row: Int, val raft: Int, val at: Float, val tick: Int, val before: Node?, val way: Way?)

    /** Steps the run until it ends or [seconds] have gone by, hopping where it needs to. True if it got home. */
    fun play(seconds: Float, until: () -> Boolean = { false }): Boolean {
        var t = 0f
        var wait = 0f
        while (t < seconds && !until()) {
            if (run.phase == Phase.HOME) return true
            if (run.phase == Phase.OUT) return false
            if (run.phase == Phase.PLAYING && run.purl.resting && wait <= 0f) {
                val way = decide()
                if (way != null) run.hop(way) else wait = TICK
            }
            run.step(1 / 60f)
            wait -= 1 / 60f
            t += 1 / 60f
        }
        return run.phase == Phase.HOME
    }

    private fun target(): Pair<Int, Int> {
        val lost = run.knits.filter { (it.fate == Fate.WAITING || it.fate == Fate.BOUNCING) && (run.journey != null || it.spot.row >= run.purl.spot.row && it.spot.row < run.purl.spot.row + 8) }.minByOrNull { it.spot.row }
        return lost?.let { it.spot.row to it.spot.at.roundToInt() } ?: (minOf(run.lastRow, run.purl.spot.row + 9) to NOBODY)
    }

    private fun decide(): Way? {
        val (row, col) = target()
        val start = Node(run.purl.spot.row, run.purl.spot.raft, run.purl.spot.at, 0, null, null)
        fun far(n: Node, x: Float): Float = abs(n.row - row) + if (col == NOBODY) 0f else abs(x - col) * 0.7f
        var best = start
        var bestCost = Float.MAX_VALUE
        val seen = HashSet<Int>()
        var edge = listOf(start)
        for (tick in 1..AHEAD) {
            val next = ArrayList<Node>()
            for (n in edge) for (way in listOf(null) + Way.entries) {
                val m = move(n, way, tick) ?: continue
                if (!seen.add(((m.row * 40 + m.raft + 1) * 64 + (m.at * 2).roundToInt() + 32) * 64 + tick)) continue
                next += m
                val at = run.time + tick * pace
                val x = if (m.raft < 0) m.at else run.rows[m.row].place(m.raft, at) + m.at
                // Getting nearer is worth waiting for, but a quiet row is a better place to stop than a busy one.
                val cost = far(m, x) + tick * 0.05f + if (run.rows[m.row].safe) 0f else 2.5f
                if (cost < bestCost) { best = m; bestCost = cost }
            }
            edge = next
        }
        var n = best
        while (n.before != null && n.before !== start) n = n.before
        return n.way
    }

    private val pace get() = TICK * if (run.kind) 0.72f else 1f

    /** Where [way] leads from [n], if it can be done and is safe until the next tick. */
    private fun move(n: Node, way: Way?, tick: Int): Node? {
        val leaves = run.time + (tick - 1) * pace
        val lands = leaves + pace
        val from = run.rows[n.row]
        if (way == null) return if (from.ground == Ground.LOOSE || !fine(n.row, n.raft, n.at, leaves, lands)) null else Node(n.row, n.raft, n.at, tick, n, null)
        val to = n.row + way.dz
        if (to < 0 || to > run.lastRow || to >= run.rows.size) return null
        val row = run.rows[to]
        val x = if (n.raft < 0) n.at else from.place(n.raft, leaves) + n.at
        val m = when {
            way.dz == 0 && n.raft >= 0 -> if (abs(n.at + way.dx) > from.longs[n.raft] / 2) return null else Node(to, n.raft, n.at + way.dx, tick, n, way)
            row.ground == Ground.STREAM -> {
                val raft = row.over(x, lands, 0.2f)
                if (raft < 0) return null
                val half = (row.longs[raft] - 1) / 2
                Node(to, raft, (x - row.place(raft, lands) + half).roundToInt().coerceIn(0, (2 * half).roundToInt()) - half, tick, n, way)
            }
            else -> {
                val c = (x + way.dx).roundToInt()
                if (abs(c) > EDGE || row.blocked(c)) return null
                Node(to, -1, c.toFloat(), tick, n, way)
            }
        }
        if (!fine(n.row, n.raft, n.at, leaves, leaves + pace / 2)) return null
        return m.takeIf { fine(m.row, m.raft, m.at, leaves + pace / 2, lands) }
    }

    private fun fine(row: Int, raft: Int, at: Float, from: Float, to: Float): Boolean {
        val r = run.rows[row]
        for (k in 0..2) {
            val t = from + (to - from) * k / 2
            val ok = when (r.ground) {
                Ground.ROAD -> r.over(at, t, BODY + margin) < 0
                Ground.ZIP -> abs(r.slider(t) - at) > SLIDER_LONG / 2 + BODY + 1.5f
                Ground.NEEDLES -> r.needle(at.roundToInt(), t) < 0.3f && r.needle(at.roundToInt(), t + 0.08f) < 0.3f
                Ground.CUSHION -> !(r.pawDown(t) || r.pawDown(t + 0.1f)) || abs(at - r.pawAt(t)) > PAW_REACH + 0.2f
                Ground.LOOSE -> !run.dropped(r, at.roundToInt()) && r.stepped[at.roundToInt() + EDGE].let { it < 0f || t - it < LOOSE_S - 0.25f }
                Ground.STREAM -> abs(r.place(raft, t) + at) < EDGE + 0.6f
                else -> true
            }
            if (!ok) return false
        }
        return true
    }
}
