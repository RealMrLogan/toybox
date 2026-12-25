package io.github.realmrlogan.dangledusk.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every scene can be won, and every star in it. */
class ScenesTest {
    private val puzzles = Level.ALL.filter { it.boss == null }

    @Test fun `there are six acts of twelve, each with a boss at the end`() {
        assertEquals(72, Level.ALL.size)
        for (l in Level.ALL) assertEquals(l.title, l.index % PER_ACT == PER_ACT - 1, l.boss != null)
        assertEquals(BossKind.entries, Level.ALL.mapNotNull { it.boss })
    }

    @Test fun `the hint feeds the friend in as few touches as the star asks for`() {
        for (l in puzzles) { val s = Solver.play(l, l.how); assertTrue(l.title, s.fed); assertTrue("${l.title}: ${s.touches} of ${l.par}", s.touches in 1..l.par) }
    }

    @Test fun `all three fireflies can be had in one go`() { for (l in puzzles) { assertEquals(l.title, 6, l.flies.size); val s = Solver.play(l, l.all); assertTrue(l.title, s.fed); assertEquals(l.title, 7, s.flies) } }

    @Test fun `nothing needs a perfect moment`() { for (l in puzzles) { val sure = Solver.sure(l, l.how, late = 0.07f, n = 40); assertTrue("${l.title}: $sure", sure >= 0.4f) } }

    /** A scene that a random player gets nearly every time is no puzzle, apart from the very first ones. */
    @Test fun `luck doesn't get far`() { val dice = kotlin.random.Random(3); for (l in puzzles.filter { it.index > 5 && it.index % PER_ACT > 0 }) { val won = (1..300).count { Solver.wander(l, dice).fed }; assertTrue("${l.title}: $won of 300", won <= 90) } }

    @Test fun `the spark hangs still until somebody touches something`() { for (l in puzzles) { val s = Stage(l); val x = s.bodies[0].x; val y = s.bodies[0].y; if (l.parts.any { it is Draught || it is Moth }) continue; repeat(600) { s.step() }; assertTrue(l.title, !s.over); assertEquals(l.title, x, s.bodies[0].x, 0.15f); assertEquals(l.title, y, s.bodies[0].y, 0.15f) } }

    private fun bosses() = Level.ALL.filter { it.boss != null }
    private fun won(l: Level, late: Float, wild: Float, easier: Int = 0) = (1..30).count { Bots.boss(l, late, wild, easier, it).fed } / 30f

    @Test fun `someone who aims beats every boss, with all three stars`() {
        for (l in bosses()) { val s = (1..30).map { Bots.boss(l, 0.1f, 0f, 0, it) }; assertTrue("${l.boss}", s.count { it.fed } >= 27); assertTrue("${l.boss} stars", s.any { Progress.earned(it) == 7 }) }
    }
    @Test fun `nobody beats a boss without looking, and lost tries make it easier`() {
        for (l in bosses()) { assertTrue("${l.boss} blind", (1..30).count { Bots.blind(l, 0, it).fed } <= 3); assertTrue("${l.boss} later", won(l, 0.6f, 0.3f, 8) >= 0.75f) }
    }
    @Test fun `the bosses get harder, and the last is the hardest`() { val w = bosses().map { won(it, 0.5f, 0.3f) }; assertTrue("$w", w.first() >= 0.8f && w.last() <= 0.6f && w.last() == w.min()) }

    @Test fun `the Long Swing goes on for as long as someone is good at it`() {
        val good = (1..12).map { Bots.swing(it, 0.05f, 120f) }; val poor = (1..12).map { Bots.swing(it, 0.25f, 120f) }
        assertTrue(good.map { it.score }.average() > 200); assertTrue(poor.map { it.score }.average() < good.map { it.score }.average() / 2); assertTrue(poor.all { it.over })
    }
}
