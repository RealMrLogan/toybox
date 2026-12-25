package io.github.realmrlogan.pinchpot.play

import kotlin.math.abs

/** A scripted player. [every] is how long it takes to think, and [mixes] says whether it presses clays together. Unless it [listens], what happens is left for a screen to see. */
class Bot(private val run: Run, private val every: Float = 0.6f, private val mixes: Boolean = true, private val listens: Boolean = true) {
    private var wait = 0f

    fun play(limit: Float = 1500f): Run { while (!run.over && run.time < limit) step(); return run }

    fun step() { run.step(); if (listens) run.eachEvent { }; wait -= STEP_S; if (wait <= 0f) { wait = every; think() } }

    private fun count(row: Int, vararg k: Kind) = (0 until COLS).count { run.at(row, it)?.kind in k }
    private fun danger(row: Int) = run.foes.filter { it.live && it.row == row }.sumOf { (it.health * (1.4 - it.x / 10)) } + (run.boss?.takeIf { it.covers(row) }?.let { 45.0 } ?: 0.0)
    private fun power(row: Int) = (0 until COLS).sumOf { c -> when (run.at(row, c)?.kind) { Kind.FLICK -> 1.0; Kind.TRIPLET -> 3.0; Kind.POPPER -> 2.4; Kind.THUMPER -> 2.6; Kind.GLOOP -> 1.5; else -> 0.0 } }

    private fun press(c: Clay, row: Int, col: Int) = run.ready(c) && run.would(c, row, col) != null && run.press(c, row, col)

    private fun think() {
        if (mixes) for (l in run.lumps) if (l.live && l.age > 0.7f) run.pick(l.x, l.y)
        for (p in run.cells) if (p != null && p.asleep > 0f) { run.wakeUp(p.row, p.col); break }
        val live = run.foes.filter { it.live }
        if (run.mallet >= 1f) {
            val best = live.maxByOrNull { f -> live.filter { abs(it.row - f.row) <= 1 && abs(it.x - f.x) <= MALLET_WIDE }.sumOf { minOf(26f, it.health).toDouble() } + if (f.x < 2f) 40 else 0 }
            val worth = best?.let { f -> live.filter { abs(it.row - f.row) <= 1 && abs(it.x - f.x) <= MALLET_WIDE }.sumOf { minOf(26f, it.health).toDouble() } } ?: 0.0
            if (best != null && (worth > 55 || best.x < 1.5f)) run.squash(best.row, best.x) else run.boss?.let { if (it.x < COLS) run.squash(it.row, it.x) }
        }
        val rows = (0 until ROWS).sortedByDescending { danger(it) - 14 * power(it) }
        // Something is close: get in its way.
        for (r in rows) {
            val f = live.filter { it.row == r && !it.flies }.minByOrNull { it.x } ?: continue
            if (f.x > 5.2f || f.health > 0 && f.health < 6 * power(r) && f.x > 3f) continue
            val c = (f.x - 0.75f).toInt().coerceIn(0, COLS - 1)
            if ((0..c).any { run.at(r, it)?.kind in WALLS && it >= c - 1 }) continue
            if (run.at(r, c) == null && press(Clay.WHITE, r, (c - 1).coerceAtLeast(0))) return
            if (run.at(r, c) == null && press(Clay.BLUE, r, c)) return
        }
        val makers = run.cells.count { it?.kind == Kind.DOLLOP } + 2.5 * run.cells.count { it?.kind == Kind.HONEYPOT }
        val worst = rows[0]; val calm = danger(worst) < 10 + 16 * power(worst)
        val want = if (mixes) minOf(12.0, 4.0 + run.wave * 0.9) else 6.0
        if (makers < want && (calm || makers < 2)) {
            for (c in 0..1) for (r in ROWS - 1 downTo 0) if (run.at(r, c) == null && press(Clay.YELLOW, r, c)) return
            if (mixes) for (c in 0..1) for (r in 0 until ROWS) if (run.at(r, c)?.kind == Kind.DOLLOP && press(Clay.YELLOW, r, c)) return
        }
        for (r in rows) {
            val cols = if (run.place == Place.WHEEL) listOf(2, 3, 4, 5, 6) else listOf(2, 3, 4, 5)
            if (mixes) {
                // The same in every row: Triplets, a Popper, something sticky in front and a wall.
                if (count(r, *WALLS) == 0 && power(r) >= 2 && press(Clay.BLUE, r, 6)) return
                if (run.at(r, 2)?.kind == Kind.FLICK && press(Clay.RED, r, 2)) return
                if (run.at(r, 3)?.kind == Kind.FLICK && press(Clay.YELLOW, r, 3)) return
                if (run.at(r, 4)?.kind == Kind.FLICK && press(if (r % 2 == 0) Clay.RED else Clay.YELLOW, r, 4)) return
                if (run.at(r, 5)?.kind == Kind.FLICK && press(Clay.RED, r, 5)) return
                if (power(r) > 5 && run.clay > 12) for (c in 4..7) if (run.at(r, c)?.kind == Kind.SLAB && press(if (count(r, Kind.GLOOP) == 0) Clay.YELLOW else Clay.BLUE, r, c)) return
            } else if (count(r, *WALLS) == 0 && power(r) >= 2 && press(Clay.BLUE, r, 6)) return
            for (c in cols) if (run.at(r, c) == null) { if (press(Clay.RED, r, c)) return; break }
            if (danger(r) > 40 && run.clay < 5) return
        }
    }

    private companion object { val WALLS = arrayOf(Kind.SLAB, Kind.CASTLE, Kind.THUMPER, Kind.GLOOP) }
}
