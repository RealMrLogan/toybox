package io.github.realmrlogan.skiddlefrost.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rides every window by the way it was made with. */
class LevelsTest {
    @Test fun `every window can be won with three stars`() {
        assertEquals(PER_PLACE * Place.entries.size, Level.ALL.size)
        for (l in Level.ALL) {
            val run = Run(l); lay(run, l.way); assertFalse("window ${l.index + 1} runs out of warmth", run.pen.cold); ridden(run)
            assertTrue("window ${l.index + 1} is lost", run.won); assertFalse("Teasel tumbles in window ${l.index + 1}", run.tumbled); assertEquals("window ${l.index + 1}", 7, run.stars)
        }
    }

    /** A child doesn't draw as exactly as a test does. */
    @Test fun `a shaky finger gets home most of the time`() {
        for (l in Level.ALL) { val won = (1..10L).count { val run = Run(l); lay(run, l.way, 0.3f, it); ridden(run).won }; assertTrue("window ${l.index + 1}: only $won of 10", won >= 5) }
    }

    @Test fun `nothing is won without a line`() { for (l in Level.ALL) assertFalse("window ${l.index + 1}", ridden(Run(l)).won) }

    @Test fun `every window is in order, and inside its frame`() {
        for ((i, l) in Level.ALL.withIndex()) {
            assertEquals(i, l.index); assertEquals(Place.entries[i / PER_PLACE], l.place); assertEquals(3, l.make().count { it.kind == ThingKind.MALLOW }); assertEquals(1, l.make().count { it.kind == ThingKind.MUG })
            for (t in l.make()) assertTrue("window ${i + 1}: ${t.kind}", t.x in -1f..l.w + 1 && t.y in -1f..l.h + 1)
            assertTrue(l.way.all { it.ink in l.inks }); assertTrue(l.make().any { it.kind == ThingKind.BELL } == l.make().any { it.kind == ThingKind.BAR })
        }
    }

    @Test fun `what is new is told once`() { val tips = Level.ALL.mapNotNull(Level::tip); assertEquals(tips.toSet().size, tips.size); assertTrue(tips.size >= 9); assertNotNull(Level.tip(Level.ALL[0])) }

    @Test fun `the ride behind the first screen goes well`() {
        for (upright in listOf(false, true)) { val run = Run(Level.show(Place.COTTAGE, upright)); for (g in run.level.way) for (i in 0 until g.points.size - 2 step 2) run.pane.add(g.points[i], g.points[i + 1], g.points[i + 2], g.points[i + 3], g.ink, 1); ridden(run); assertFalse(run.tumbled); assertTrue("stops at ${run.x}", run.x > run.level.w + 4) }
    }

    @Test fun `the thaw always wins, but not at once`() {
        val far = (1..8).map { seed -> val run = Run(Level.ENDLESS, seed); val bot = Dasher(run); run.ride(); var k = 0; while (!run.over && run.time < 900f) { if (k++ % 4 == 0) bot.step(); run.step() }; assertTrue("run $seed never ends", run.over); run.far }
        assertTrue("$far", far.min() > 90f && far.average() > 250)
        val idle = Run(Level.ENDLESS, 3).also(::ridden); assertTrue(idle.far < 90f)
    }
}
