package io.github.realmrlogan.wigglewatt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class ArenaTest {
    private fun arena(round: Int, seed: Int = 1) = Arena(Level.ALL[round - 1], seed)
    private fun Arena.run(n: Int, how: () -> Unit = {}) = repeat(n) { how(); step(); events.clear() }
    /** Grows long enough to go round something, and makes sure nobody gets in the way. */
    private fun Arena.long(watts: Float = 45f) { player.watts = watts; run(200) { player.insulated = 5f } }
    private fun Arena.turn(n: Int) { val was = rings; repeat(n) { if (rings > was) return; player.insulated = 5f; steer(wrap(player.heading + 0.4f)); step(); events.clear() } }

    @Test fun `going round in a circle closes one ring`() {
        val a = arena(1); a.long(); a.turn(400)
        assertEquals(1, a.rings); assertTrue(a.ringArea > 1.8f); assertTrue(a.ringCount > 13)
        a.run(20) { a.player.insulated = 5f; a.steer(wrap(a.player.heading + 0.4f)) }; assertEquals("still the same one", 1, a.rings)
    }

    @Test fun `a rival inside a ring is caught`() {
        val a = arena(5); a.long(); val o = a.wigglers[1]; var n = 0
        while (a.rings == 0 && n++ < 400) { // the middle of a left turn stays where it is
            val r = 1.5f; val t = a.player.heading; if (o.alive) { o.insulated = 0f; o.x = a.player.x - kotlin.math.sin(t) * r; o.y = a.player.y + kotlin.math.cos(t) * r }
            a.player.insulated = 5f; a.steer(wrap(t + 0.4f)); a.step(); a.events.clear()
        }
        assertEquals(1, a.rings); assertFalse(o.alive); assertEquals(1, a.caught)
        var back = false; a.run(420) { a.player.insulated = 5f; back = back || o.alive }; assertTrue("it comes back", back)
    }

    @Test fun `running into a rival costs a fuse, and three fifths of the light come back`() {
        val a = arena(5); a.long(30f); val o = a.wigglers[1]; o.watts = 30f; a.run(120) { a.player.insulated = 5f; o.insulated = 5f }
        val p = a.player; p.watts = 30f; p.insulated = 0f; val s = o.slot(10); p.x = o.nx[s]; p.y = o.ny[s]; a.step()
        assertFalse(p.alive); assertEquals(1, a.lost); assertEquals(o.id, a.lostTo); assertEquals(Phase.PLAYING, a.phase)
        a.run(110); assertTrue(p.alive); assertTrue("${p.watts}", p.watts in 17f..20f); assertTrue("nothing hurts at first", p.insulated > 0f)
    }

    @Test fun `out of fuses, out of luck`() {
        val a = arena(5); var n = 0
        while (a.phase == Phase.PLAYING && n++ < 9000) { val o = a.wigglers[1]; if (a.player.alive && o.alive && o.points > 12) { a.player.insulated = 0f; val s = o.slot(10); a.player.x = o.nx[s]; a.player.y = o.ny[s] }; a.step(); a.events.clear() }
        assertEquals(Phase.LOST, a.phase); assertEquals(a.fuses, a.lost)
        assertTrue("lost goes bring help", Arena(a.level, 1, easier = 4).let { it.fuses > a.fuses && it.wit < a.wit })
    }

    @Test fun `hurrying is quicker, and burns light`() {
        val a = arena(1); a.long(30f); val p = a.player; val slow = hypotOver(a, false); val was = p.watts; val fast = hypotOver(a, true)
        assertTrue("$slow $fast", fast > slow * 1.4f); assertTrue(p.watts < was - 0.8f)
        p.watts = 8f; a.hurry(true); a.run(120) { p.insulated = 5f }; assertTrue("never below what it starts with", p.watts >= 7.9f)
    }
    private fun hypotOver(a: Arena, on: Boolean): Float { a.hurry(on); a.player.x = 0f; a.player.y = 0f; a.run(40) { a.player.insulated = 5f; a.steer(a.player.heading) }; return hypot(a.player.x, a.player.y) }

    @Test fun `nobody leaves the arena, however long the night`() {
        val a = Arena(Level.endless(District.TOWER), 5); a.run(6000) { if (a.phase == Phase.PLAYING) a.player.insulated = 5f; for (w in a.wigglers) if (w.alive) assertTrue(hypot(w.x, w.y) <= a.level.size && w.x == w.x && w.watts > 0f && w.points <= CAP) }
        assertTrue(a.wit > 0.2f)
    }

    /** The collector stopping play is what makes a cheap tablet stutter. */
    @Test fun `playing leaves next to nothing for the garbage collector`() {
        val bean = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean; val me = Thread.currentThread().id
        for (n in listOf(33, 53)) { val a = Arena(Level.ALL[n], 2, show = true); repeat(3000) { a.step(); a.events.clear() }; val was = bean.getThreadAllocatedBytes(me); val t = System.nanoTime(); repeat(3000) { a.step(); a.events.clear() }
            val each = (bean.getThreadAllocatedBytes(me) - was) / 3000; println("Round ${n + 1}: $each bytes and ${(System.nanoTime() - t) / 3_000_000} us a step"); assertTrue("$each bytes a step", each < 400) }
    }
}
