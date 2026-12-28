package io.github.realmrlogan.sparklode.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private val eye = Eye()
    private fun Run.play() { eye.look(this); swap(eye.from, eye.to); rush() }

    @Test fun `a swap that does nothing costs nothing`() {
        val r = Run(Level.ALL[0], 1); val was = r.moves; val before = r.board.what.copyOf()
        val (a, b) = (0 until CELLS - 1).first { it % SIDE < SIDE - 1 && !r.board.works(it, it + 1) }.let { it to it + 1 }
        r.swap(a, b); assertFalse(r.ready); r.rush(); assertEquals(was, r.moves); assertTrue(before.contentEquals(r.board.what))
    }

    @Test fun `the same seed plays out the same`() {
        fun end(): List<Int> { val r = Run(Level.ALL[20], 9); repeat(8) { if (r.ready) r.play() }; return r.board.what.toList() + r.score }
        assertEquals(end(), end())
    }

    @Test fun `moves that are left become points and powers`() {
        val r = Run(Level.ALL[1], 4); while (!r.won) { eye.look(r); r.swap(eye.from, eye.to); while (!r.ready && !r.won) r.step(0.02f) }
        val score = r.score; val sparks = r.sparks; val spared = r.spared
        r.rush(); assertTrue(r.over); assertTrue(r.score >= score + 50 * minOf(14, spared)); assertEquals("the finale's powers don't count for a star", sparks, r.sparks); assertTrue(r.found)
    }

    @Test fun `running out ends it, and the next try gets more moves`() {
        val l = Level.ALL[20]; val r = Run(l, 2)
        while (!r.over) { val b = r.board; val i = (0 until CELLS).first { it % SIDE < 7 && b.works(it, it + 1) || it < 56 && b.works(it, it + SIDE) }; if (i % SIDE < 7 && b.works(i, i + 1)) r.swap(i, i + 1) else r.swap(i, i + SIDE); r.rush() }
        assertFalse(r.won); assertEquals(0, r.moves); assertTrue(Run(l, 2, tries = 1).moves > l.moves)
    }

    @Test fun `the mole wakes up, knocks out a square and goes back to sleep`() {
        val r = Run(Level.QUIET, 5); assertFalse(r.thump(20)); while (!r.awake) r.play()
        val moves = r.made; val popped = r.board.popped; assertTrue(r.thump(27)); r.rush(); assertTrue(r.board.popped >= popped + 9); assertEquals(moves, r.made)
    }

    @Test fun `embers creep only when none was put out`() {
        val r = Run(Level.ALL[32], 3); val was = r.board.count(EMBER); var crept = false
        repeat(8) { if (r.ready) { val before = r.board.count(EMBER); r.play(); if (r.board.doused == 0 && r.ready) { assertEquals(before + 1, r.board.count(EMBER)); crept = true } else assertTrue(r.board.count(EMBER) < before) } }
        assertTrue(was > 0); if (!crept) println("no ember crept with this seed")
    }

    @Test fun `in Lodestone Hall stones fall the way the last one was moved`() {
        val r = Run(Level.ALL[24], 6); repeat(5) { if (r.ready) { eye.look(r); val d = eye.to - eye.from; r.swap(eye.from, eye.to); r.rush(); assertEquals(when (d) { 1 -> Pull.RIGHT; -1 -> Pull.LEFT; SIDE -> Pull.DOWN; else -> Pull.UP }, r.board.pull) } }
    }

    @Test fun `every kind of wall is always full when it's the player's turn`() {
        for (l in Level.ALL + Level.DEEP + Level.QUIET) { val r = Run(l, l.index + 50); repeat(12) { if (r.ready) { r.play(); if (r.ready) for (i in 0 until CELLS) assertTrue("level ${l.number}", r.board.hole[i] || r.board.what[i] != NOTHING) } } }
    }
}
