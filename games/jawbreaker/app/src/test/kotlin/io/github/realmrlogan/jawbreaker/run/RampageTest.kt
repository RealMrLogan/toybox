package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RampageTest {
    private fun Run.playUntil(done: Run.() -> Boolean) {
        start()
        while (!done() && !over) { goodDriver(); step(1 / 120f); player.armour = player.spec.armour }
    }
    private fun strong() = specOf(Kind.BREAKER).copy(bite = 200f)

    @Test fun `three meals start a rampage, and it runs out`() {
        val run = Run(Worlds.track(2), strong())
        run.playUntil { rampaging }
        assertTrue(run.rampaging)
        assertEquals(3, run.eaten)
        assertEquals(1f, run.boost, 0.02f)
        val from = run.time
        run.playUntil { !rampaging }
        assertEquals(6f, run.time - from, 0.1f)
        assertTrue(run.rage < 0.01f)
    }

    @Test fun `rivals come late, from the second world on, and never next to a boss or a prize`() {
        for (i in 0 until Worlds.TRACKS) assertEquals(Float.MAX_VALUE, Run(Worlds.track(i), strong()).rivalX, 0f)
        for (i in Worlds.TRACKS until Worlds.front) {
            val run = Run(Worlds.track(i), strong()); val aim = run.track.aim.goal
            assertEquals("track $i", run.track.boss == null && !aim.roams && !aim.hasPrize, run.rivalX < Float.MAX_VALUE)
        }
    }

    @Test fun `eating the rival pays well and starts a rampage`() {
        val run = Run(Worlds.track(11), strong())
        run.playUntil { rival != null }
        val rival = run.rival!!
        assertFalse(run.over)
        assertTrue(rival.spec.armour > specOf(rival.kind).armour * run.track.toughness * 2)
        run.playUntil { !rival.alive }
        assertTrue(!rival.alive && run.rampaging)
    }
}
