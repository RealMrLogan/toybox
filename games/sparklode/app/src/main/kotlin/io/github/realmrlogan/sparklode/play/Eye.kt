package io.github.realmrlogan.sparklode.play

/** Looks for good moves, by trying each on a copy of the wall. Gives the hints, and plays in the tests. */
class Eye {
    private val copy = Board(1, refill = false)
    /** The best swap found by [look], as the stone to move and where. */
    var from = -1; private set
    var to = -1; private set

    /** Finds the best move in [run]. False if there's none. */
    fun look(run: Run): Boolean {
        from = -1; var best = Float.NEGATIVE_INFINITY; val b = run.board
        for (i in 0 until CELLS) for (d in 0 until 4) {
            val x = i % SIDE + DX[d]; val y = i / SIDE + DY[d]
            if (x >= SIDE || y >= SIDE || x < 0 || y < 0 || d >= 2 && !run.level.place.turns) continue // both ways only where it matters
            val j = y * SIDE + x; if (!b.works(i, j)) continue
            copy.copyFrom(b)
            if (run.level.place.turns) copy.pull = PULLS[d]
            copy.swap(i, j)
            val v = worth(run)
            if (v > best) { best = v; from = i; to = j }
        }
        return from >= 0
    }

    /** How much better [copy] is, once everything has come to rest, than the wall was. */
    private fun worth(run: Run): Float {
        val b = run.board; var chain = 0
        do {
            var n = 0; while (copy.burn(1f) && n++ < 99) Unit
            copy.fall(); for (i in 0 until CELLS) copy.away[i] = 0f
            if (b.geodes < copy.geodes || run.level.cart != Pull.DOWN || b.count(GEODE) > 0) if (copy.deliver(run.level.cart)) continue
        } while (copy.matches() > 0 && chain++ < 6)
        var v = 0.2f * (copy.popped - b.popped) + 0.6f * chain
        for (g in run.level.goals) {
            val was = run.left(g); if (was == 0) continue
            v += when (g.kind) {
                Kind.GEM -> 1.2f * (was - run.left(g, copy)); Kind.GEODE -> 12f * (was - run.left(g, copy)) + 2.5f * (way(b, run.level.cart) - way(copy, run.level.cart)).coerceAtLeast(-2)
                Kind.TREASURE -> 3f * (run.covered() - run.covered(copy)); else -> 2.5f * (was - run.left(g, copy))
            }
        }
        if (run.deep) v += 3f * (b.total(b.hard) - copy.total(copy.hard)) + 2f * (copy.gold - b.gold)
        for (i in 0 until CELLS) v += rank(copy, i) - rank(b, i)
        if (copy.doused == 0 && b.count(EMBER) > 0) v -= 2f
        return v
    }

    private fun rank(b: Board, i: Int) = if (b.hole[i]) 0f else if (b.what[i] == PRISM) 7f else when (b.power[i]) { Power.NONE -> 0f; Power.BURST -> 3.2f; else -> 2.6f }

    /** How far all the geodes still have to go. */
    private fun way(b: Board, cart: Pull): Int {
        var n = 0
        for (i in 0 until CELLS) if (b.what[i] == GEODE) n += when (cart) { Pull.DOWN -> SIDE - 1 - i / SIDE; Pull.UP -> i / SIDE; Pull.LEFT -> i % SIDE; Pull.RIGHT -> SIDE - 1 - i % SIDE }
        return n
    }

    private companion object { val DX = intArrayOf(1, 0, -1, 0); val DY = intArrayOf(0, 1, 0, -1); val PULLS = arrayOf(Pull.RIGHT, Pull.DOWN, Pull.LEFT, Pull.UP) }
}
