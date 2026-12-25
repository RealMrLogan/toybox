package io.github.realmrlogan.waddlemore.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun Run.till(most: Int = 60 * 60, ok: (Run) -> Boolean) { var i = 0; while (!ok(this) && i++ < most) step(); assertTrue("never happened", ok(this)) }

    @Test fun `a gate does what it says`() {
        val r = Run(Road.ALL[0], Learner(Stage.COUNT, 0)); r.till { it.gate != null }
        val g = r.gate!!; val lane = g.best; val want = g.signs[lane].of(r.n); r.aim = g.middle(lane); r.till { g.went >= 0 }
        assertEquals(lane, g.went); assertEquals(want, r.n); assertTrue(r.out < r.n); r.till { it.out == it.n }; assertEquals(1, r.smart)
    }

    @Test fun `choosing makes the flock go faster, and so does a tap`() {
        fun took(act: (Run) -> Unit): Float { val r = Run(Road.ALL[0], Learner(Stage.COUNT, 0)); r.till { it.gate != null }; val g = r.gate!!; act(r); r.till { g.went >= 0 }; return r.time }
        val slow = took {}; assertTrue(took { it.aim = 1.5f } < slow - 1f); assertTrue(took { it.go() } < slow - 1f)
    }

    @Test fun `three good choices in a row bring a rush`() {
        val r = Run(Road.ALL[5], Learner(Stage.ADD, 0), 0, 4); val b = Bot(r, 1, good = 1f); var most = 0f; while (!r.over && most == 0f) { b.step(); most = r.rush }; assertTrue(most > 4f)
    }

    @Test fun `the ducks on the road are the ducks that are counted`() {
        for (i in Road.ALL.indices step 5) for (s in Stage.entries) { val r = Run(Road.ALL[i], Learner(s, 30), 0, i); val b = Bot(r, i, 0.7f); while (!r.over) { b.step(); assertTrue("${r.out} of ${r.n}", r.out <= r.n && r.n in 0..Sums.HARD_MOST); for (k in 0 until r.out) assertTrue("a duck is off the road at ${r.y + r.dy[k]}", r.y + r.dy[k] in -ROAD - 0.6f..ROAD + 0.6f) }; assertEquals(r.n, r.out) }
    }

    @Test fun `snappers take one duck each`() {
        val r = Run(Road.ALL[5], Learner(Stage.ADD, 0), 0, 2); val b = Bot(r, 1, good = 0f)
        var band: Band? = null; var before = 0
        while (!r.over) { val m = r.bands.firstOrNull { it.met }; if (band == null && m != null) { band = m; before = r.n + (m.all - m.left) }; b.step(); if (band != null && band.left == 0) { assertEquals(before - band.all, r.n); return } }
    }

    @Test fun `the sums climb with the player and slip back again`() {
        val l = Learner(Stage.ADD, 0); assertEquals(6, l.rung); repeat(20) { l.note(Skill.ADD, true) }; assertTrue(l.rung > 8); val top = l.rung; repeat(8) { l.note(Skill.ADD, false) }; assertTrue(l.rung < top)
        repeat(99) { l.note(Skill.ADD, true) }; assertEquals(11, l.rung); assertTrue(l.ready); repeat(99) { l.note(Skill.ADD, false) }; assertEquals(6, l.rung); assertFalse(l.ready)
    }
}
