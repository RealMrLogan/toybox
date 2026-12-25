package io.github.realmrlogan.wigglewatt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundsTest {
    @Test fun `the table makes sense`() {
        assertEquals(54, Level.ALL.size); assertEquals(54, Level.RUSH.size); assertEquals((0 until 108).toList(), (Level.ALL + Level.RUSH).map { it.index })
        for (l in Level.ALL + Level.RUSH) { assertEquals(l.title, l.number % PER_DISTRICT == 0, l.boss != null); assertTrue(l.title, l.boss != null || l.target > 0); assertTrue(l.title, l.par in 20..400 && l.size in 15f..60f) }
        for (d in District.entries) assertEquals("rounds in $d ask for different things", true, Level.ALL.filter { it.district == d }.map { it.goal }.toSet().size >= 4)
        for (l in Level.ALL) for (s in Arena(l, 1).signs) assertTrue("${l.title}: a sign is inside", kotlin.math.hypot(s.x, s.y) + s.r + 2f < l.size)
    }

    /** With the help that losing brings, as a player would get it. */
    @Test fun `a good player gets through every round`() {
        val stuck = Level.ALL.parallelStream().filter { l -> (0 until 14).none { n -> val a = Arena(l, 40 + n, easier = n); Autopilot(a, 0.95f, n).play(300f); a.phase == Phase.WON } }.map { it.title }.toList()
        assertEquals(emptyList<String>(), stuck)
    }
}
