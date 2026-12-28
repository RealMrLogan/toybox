package io.github.realmrlogan.jitterbox.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun course(vararg parts: Pair<Mode, String>) = ChartMaker().also { m -> for ((mode, riffs) in parts) m.section(mode, "test", listOf("C6"), riffs) }.done()

class RunTest {
    private fun Run.to(beat: Float) = apply { while (this.beat < beat && state == State.PLAYING) step(1 / 240f) }
    private fun run(vararg parts: Pair<Mode, String>) = Run(course(*parts), 120f)

    @Test fun `a hop takes one beat, and holding hops on every one`() {
        val r = run(Mode.HOP to "........"); r.to(1f); r.press(); r.lift(); r.to(1.5f); assertEquals(2.1f, r.p, .05f); assertFalse(r.grounded); r.to(2.05f); assertTrue(r.grounded)
        r.press(); var hops = 0; r.each {}; while (r.beat < 6f) { r.step(1 / 240f); r.each { if (it == What.HOP) hops++ } }; assertEquals(3, hops)
    }

    @Test fun `the same however many pictures there are a second`() {
        fun at(fps: Int): Float { val r = Run(song(0).chart, 120f); while (r.beat < 3f) r.step(1f / fps); r.press(); r.lift(); while (r.beat < 3.5f) r.step(1f / fps); return r.p }
        assertEquals(at(60), at(120), .12f); assertEquals(at(60), at(30), .25f)
    }

    @Test fun `a tap a little too early still counts`() { val r = run(Mode.HOP to "........"); r.to(1f); r.press(); r.lift(); r.to(1.8f); r.press(); r.lift(); r.to(2.5f); assertTrue(r.p > 1.5f) }

    @Test fun `a crash goes back to the last flag, and only that`() {
        val r = run(Mode.HOP to "....", Mode.HOP to ".^.."); r.to(9f); assertEquals(State.CRASHED, r.state); assertEquals(1, r.section); assertEquals(1, r.stuck); r.each {}
        repeat(120) { r.step(1 / 120f) }; assertEquals(State.PLAYING, r.state); assertEquals(2, r.take); assertFalse(r.oneTake); assertTrue(r.beat in 4f..5f)
    }

    @Test fun `a note is only safe at the next flag`() {
        val r = run(Mode.HOP to "..n...^", Mode.HOP to "...."); r.to(2.5f); r.press(); r.lift(); r.to(3.6f); assertEquals(1, r.notes); assertEquals(0, r.kept); r.to(9f); assertEquals(State.CRASHED, r.state); assertEquals(0, r.notes)
        repeat(100) { r.step(1 / 120f) }; r.to(2.5f); r.press(); r.lift(); r.to(7f); r.press(); r.lift(); r.to(8.5f); assertEquals(1, r.kept)
    }

    @Test fun `skipping ahead is possible, but it isn't one take`() { val r = run(Mode.HOP to "^^^^", Mode.HOP to "...."); r.skip(); assertEquals(1, r.section); assertFalse(r.oneTake); assertTrue(r.helped); r.skip(); assertEquals(State.WON, r.state) }

    @Test fun `a spike hurts in the air too`() { val r = run(Mode.HOP to "..^."); r.to(1.6f); r.press(); r.lift(); while (r.state == State.PLAYING) r.step(1 / 240f); assertFalse("came down on it", r.grounded); assertEquals(State.CRASHED, r.state) }

    @Test fun `takes can run out`() { val r = Run(course(Mode.HOP to "^..."), 120f, takes = 2); while (!r.lost) r.step(FRAME); repeat(200) { r.step(FRAME) }; assertEquals(2, r.take); assertEquals(State.CRASHED, r.state) }

    @Test fun `a record goes from the floor to the ceiling and back`() { val r = run(Mode.SPIN to "........"); r.to(1f); r.press(); r.lift(); r.to(2f); assertTrue(r.over && r.grounded); assertEquals(Mode.SPIN.roof - 1, r.y, .01f); r.press(); r.lift(); r.to(3f); assertFalse(r.over); assertEquals(0f, r.y, .01f) }

    @Test fun `each ride goes up its own way`() {
        for (m in listOf(Mode.FLY, Mode.ZIG)) { val r = run(m to "~~~~~~~~"); r.press(); val from = r.p; r.to(.5f); assertTrue("$m", r.p > from + .5f); r.lift(); val top = r.p; r.to(1.6f); assertTrue("$m", r.p < top) }
        val r = run(Mode.FLAP to "~~~~"); r.press(); r.lift(); assertTrue(r.v > 0); r.to(1f); assertTrue(r.v < 0)
    }

    @Test fun `every course ends on its feet and says how far it is`() { val r = finish(Run(song(17).chart, 150f)); assertEquals(Mode.HOP, r.mode); assertEquals(1f, r.through, 0f) }
}
