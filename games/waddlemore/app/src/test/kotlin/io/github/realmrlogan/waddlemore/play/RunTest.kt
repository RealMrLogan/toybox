package io.github.realmrlogan.waddlemore.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test as Check

class RunTest {
    private fun Run.till(most: Int = 60 * 60, ok: (Run) -> Boolean) { var i = 0; while (!ok(this) && i++ < most) step(); assertTrue("never happened", ok(this)) }

    @Check fun `a gate does what it says`() {
        val r = Run(Road.ALL[0], Learner(Stage.COUNT, 0)); r.till { it.gate != null }
        val g = r.gate!!; val lane = g.right(r.n); val want = g.signs[lane].of(r.n); r.aim = g.middle(lane); r.till { g.went >= 0 }
        assertEquals(lane, g.went); assertEquals(want, r.n); assertEquals(want, g.test.target); assertTrue(r.out < r.n); r.till { it.out == it.n }; r.till { g.test.result == 1 }; assertEquals(1, r.smart)
    }

    @Check fun `a wrong number is sent back, and that way stays shut`() {
        val r = Run(Road.ALL[0], Learner(Stage.ADD, 0)); r.till { it.gate != null }
        val g = r.gate!!; val had = r.n; val right = g.right(had); val wrong = (right + 1) % g.lanes; r.aim = g.middle(wrong); r.go(); r.till { it.back != null }
        assertTrue("nobody gets by", r.x < g.test.x); r.till { it.gate === g }; assertEquals(had, r.n); assertEquals(right, g.lane(g.middle(wrong))); assertEquals(0, r.smart); assertEquals(1, r.asked)
        r.go(); r.till { g.test.result == 1 }; assertEquals(g.test.target, r.n); assertEquals("only the first try counts", 1, r.asked); assertEquals(0, r.smart); r.till { it.x > g.test.x + 1f }
    }

    /** Every sum has a test, and nothing may come between the two. */
    @Check fun `every gate is followed by a test of its number`() {
        for (r in Road.ALL) for (s in Stage.entries) {
            val run = Run(r, Learner(s, 30), 0, r.index); val b = Bot(run, r.index, 0.8f); val seen = HashSet<Test>(); val met = HashSet<Test>()
            while (!run.over) { b.step(); for (g in run.gates) if (g.went >= 0) { seen += g.test; assertTrue(run.bars.none { it.x1 > g.x && it.x0 < g.test.x } && run.movers.none { it.x in g.x..g.test.x } && run.bands.none { it.x in g.x..g.test.x } && run.loose.none { it.x in g.x..g.test.x }) }; for (q in run.tests) if (q.result != 0) met += q }
            assertEquals("${r.title} at $s", seen, met); if (r.boss == null) assertEquals(r.pieces.count { it == Piece.GATE || it == Piece.NEST }, met.size)
        }
    }

    @Check fun `a flock that is still thinking slows down, but not for ever`() {
        val r = Run(Road.ALL[0], Learner(Stage.COUNT, 0)); r.till { it.gate != null }; val g = r.gate!!; var slow = 9f; while (g.went < 0) { r.step(); if (g.x - r.x in 0.5f..1.5f) slow = minOf(slow, r.speed) }; assertTrue(slow < 1f); assertTrue(r.time < 40f)
    }

    @Check fun `choosing makes the flock go faster, and so does a tap`() {
        fun took(act: (Run) -> Unit): Float { val r = Run(Road.ALL[0], Learner(Stage.COUNT, 0)); r.till { it.gate != null }; val g = r.gate!!; act(r); r.till { g.went >= 0 }; return r.time }
        val slow = took {}; assertTrue(took { it.aim = 1.5f } < slow - 1f); assertTrue(took { it.go() } < slow - 1f)
    }

    @Check fun `three good choices in a row bring a rush`() {
        val r = Run(Road.ALL[5], Learner(Stage.ADD, 0), 0, 4); val b = Bot(r, 1, good = 1f); var most = 0f; while (!r.over && most == 0f) { b.step(); most = r.rush }; assertTrue(most > 4f)
    }

    @Check fun `the ducks on the road are the ducks that are counted`() {
        for (i in Road.ALL.indices step 5) for (s in Stage.entries) { val r = Run(Road.ALL[i], Learner(s, 30), 0, i); val b = Bot(r, i, 0.7f); while (!r.over) { b.step(); assertTrue("${r.out} of ${r.n}", r.out <= r.n && r.n in 0..Sums.HARD_MOST); for (k in 0 until r.out) assertTrue("a duck is off the road at ${r.y + r.dy[k]}", r.y + r.dy[k] in -ROAD - 0.6f..ROAD + 0.6f) }; assertEquals(r.n, r.out) }
    }

    @Check fun `snappers take one duck each`() {
        val r = Run(Road.ALL[5], Learner(Stage.ADD, 0), 0, 2); val b = Bot(r, 1, good = 0f)
        var band: Band? = null; var before = 0
        while (!r.over) { val m = r.bands.firstOrNull { it.met }; if (band == null && m != null) { band = m; before = r.n + (m.all - m.left) }; b.step(); if (band != null && band.left == 0) { assertEquals(before - band.all, r.n); return } }
    }

    @Check fun `the sums climb with the player and slip back again`() {
        val l = Learner(Stage.ADD, 0); assertEquals(6, l.rung); repeat(20) { l.note(Skill.ADD, true) }; assertTrue(l.rung > 8); val top = l.rung; repeat(8) { l.note(Skill.ADD, false) }; assertTrue(l.rung < top)
        repeat(99) { l.note(Skill.ADD, true) }; assertEquals(11, l.rung); assertTrue(l.ready); repeat(99) { l.note(Skill.ADD, false) }; assertEquals(6, l.rung); assertFalse(l.ready)
    }
}
