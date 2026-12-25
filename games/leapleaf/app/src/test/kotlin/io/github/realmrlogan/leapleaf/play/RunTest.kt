package io.github.realmrlogan.leapleaf.play

import java.lang.management.ManagementFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun Run.go(s: Float, each: () -> Unit = {}) = repeat((s / STEP_S).toInt()) { each(); step() }
    /** Lets Tuck bounce on one ledge that's put right under him. */
    private fun on(side: Side, kind: LedgeKind = LedgeKind.PLAIN) = Run(Page.ALL[0]).bare().also { r -> r.ledges[0] = Ledge(5f, 0.5f, 3f, side, kind); repeat(2) { r.step() } }
    /** Takes everything off the page. */
    private fun Run.bare() = apply { for (l in ledges) l.gone = 1e9f; for (f in foes) f.beaten = true; for (i in items) { i.taken = true; i.back = 1e9f } }
    private fun Run.whats(): List<What> = buildList { eachEvent { add(it.what) } }

    @Test fun `the same page is always the same`() {
        val a = Run(Page.ALL[17]); val b = Run(Page.ALL[17], seed = 9)
        assertEquals(a.ledges.map { listOf(it.baseX, it.baseY, it.side, it.kind) }, b.ledges.map { listOf(it.baseX, it.baseY, it.side, it.kind) })
        assertNotEquals(a.ledges.map { it.baseX }, Run(Page.ALL[18]).ledges.map { it.baseX })
    }

    @Test fun `a night ledge holds only by night`() {
        val a = on(Side.NIGHT); a.go(2f); assertEquals(1, a.whats().count { it == What.FALL }); assertFalse(a.unhurt)
        val b = on(Side.NIGHT); b.flip(); b.go(1.4f); assertTrue(What.BOUNCE in b.whats()); assertTrue(b.unhurt)
    }

    @Test fun `turning just in time is crisp, and higher`() {
        fun top(early: Float): Float { val r = on(Side.NIGHT); var flipped = false; while (r.sinceLand > 1f && r.time < 3f) { if (!flipped && r.vy < 0 && r.y - 0.5f < early) { r.flip(); flipped = true }; r.step() }; return r.vy }
        assertTrue(top(1.5f) > top(4f) + 1f)
    }

    @Test fun `a torn ledge is pasted back`() {
        val r = on(Side.BOTH, LedgeKind.TEAR); val l = r.ledges[0]; while (l.gone <= 0f) r.step(); assertFalse(r.holds(l)); r.go(3.7f); assertTrue(l.gone <= 0f)
    }

    @Test fun `going out on one side comes in on the other`() {
        val r = on(Side.BOTH); r.steer(-6f); r.go(1f); assertTrue(r.x > 8.5f); r.steer(3f); r.go(0.6f); assertTrue(r.x < 3f)
    }

    @Test fun `three knocks end it, and a crane takes one`() {
        val r = Run(Page.ALL[0], tries = 3).bare(); assertTrue(r.crane); r.go(30f)
        val w = r.whats(); assertEquals(1, w.count { it == What.SAVED }); assertEquals(HEARTS + 1, w.count { it == What.FALL }); assertTrue(r.over); assertFalse(r.won); assertEquals(0, r.stars)
    }

    @Test fun `a page that turns by itself says so first`() {
        val r = Run(Page.ALL[50]); val was = r.side; var warned = -1f; while (r.side == was) { r.step(); if (warned < 0f && r.turnIn < Run.TURN_WARN_S) warned = r.time }
        assertEquals(Run.TURN_WARN_S, r.time - warned, 0.05f)
    }

    @Test fun `a boss is only hit by its own side, and beating it wins`() {
        val runs = (1..8).map { Bot(Run(Page.ALL[9], 0, it), it).play() }; val r = runs.first { it.won }; assertEquals(0, r.boss!!.hits); assertEquals(3, r.stars and 3)
    }

    /** Garbage makes frames late. */
    @Test fun `a climb allocates nothing`() {
        val r = Run(Page.ALL[59], tries = 8); val see: (Event) -> Unit = {}
        val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean; val me = Thread.currentThread().threadId()
        fun go() = repeat(3000) { if (it % 60 == 0) { r.steer(1f); r.flip() }; r.step(); r.eachEvent(see) }
        go(); val before = threads.getThreadAllocatedBytes(me); go(); val made = threads.getThreadAllocatedBytes(me) - before
        assertTrue("$made bytes", made < 4000)
    }
}
