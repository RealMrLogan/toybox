package io.github.realmrlogan.dabblewing.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun Run.seen(): List<What> = buildList { eachEvent { add(it.what) } }
    /** Goes on until [until], and says what happened on the way. */
    private fun Run.go(most: Float = 60f, tuck: (Run) -> Boolean = { false }, until: (Run) -> Boolean = { false }): List<What> = buildList { while (!over && time < most && !until(this@go)) { tucked = tuck(this@go); step(); addAll(seen()) } }
    private val down = { r: Run -> r.hills.slope(r.x) < -0.12f }

    @Test fun `curling up on the way down is faster than not`() {
        val idle = Run(Level.ALL[0]); idle.go(20f); val good = Run(Level.ALL[0]); good.go(20f, down)
        assertTrue("${good.x} and ${idle.x}", good.x > idle.x * 1.4f)
    }

    @Test fun `the hills are painted where Dab touches them, and only there`() {
        val r = Run(Level.ALL[0]); r.go(12f, down)
        assertTrue(r.percent in 3..60); assertTrue((0 until r.x.toInt()).any { r.paint[it] < 0f }); assertTrue((r.x.toInt() + 12 until r.paint.size).all { r.paint[it] < 0f })
    }

    @Test fun `three good landings in a row make a flow, and a bad one ends it`() {
        val r = Run(Level.ALL[1]); val bot = Bot(r, 2); var flow = false; while (!r.over && !flow) { bot.step(); flow = What.FLOW in r.seen() }
        assertTrue(flow); assertTrue(r.flow); assertEquals(3, r.swoops)
        val v = r.go(120f, { !down(it) }, { !it.flow }); assertTrue("$v", What.FLOW_ENDS in v || What.SPLASH in v || What.BUMP in v)
    }

    @Test fun `standing about in the rain ends it, but not at once`() {
        val r = Run(Level.ALL[30]); val v = r.go(200f); assertFalse(r.won); assertTrue(r.over); assertTrue(What.RAIN_NEAR in v); assertEquals(What.LOST, v.last()); assertTrue(r.soaked > 0.5f); assertEquals(0, r.stars)
    }

    @Test fun `a gap costs time, never the run`() {
        val l = Level.ALL[46]; val r = Run(l, 10); val gap = r.hills.gaps.first(); val v = r.go(200f, { true }) { it.x > gap.to + 3f && it.rescue <= 0f }
        assertTrue(r.x > gap.to); assertFalse(r.over); if (What.WHOOPS in v) assertTrue(r.time > 0f)
        for (q in r.hills.gaps) { assertEquals(NOWHERE, r.hills.ground((q.from + q.to) / 2), 0f); assertTrue(r.hills.ground(q.to + 0.1f) > -100f) }
    }

    @Test fun `water is skimmed with open wings`() {
        val r = Run(Level.ALL[9]); val v = r.go(60f); assertTrue(What.SKIM in v || What.SPLASH in v)
        val p = r.hills.ponds.first(); val x = (p.from + p.to) / 2; assertTrue(r.hills.water(x)); assertEquals(p.top, r.hills.ground(x), 0f); assertTrue(r.hills.bed(x) < p.top)
    }

    @Test fun `every boss runs from Dab, throws things, and gets tired`() {
        for (k in BossKind.entries) {
            val r = Run(Level.ALL[k.ordinal * PER_PLACE + PER_PLACE - 1], 2); val b = r.boss; assertNotNull(b); assertEquals(k, b!!.kind); val from = b.x; var tired = false; val bot = Bot(r, 5, lag = 0.3f)
            while (!r.over && r.time < 40f) { bot.step(); tired = tired || b.tired }
            assertTrue(b.x > from + 100f); assertTrue(k.title, tired || r.won); assertTrue(k.title, r.hills.foes.isNotEmpty())
        }
    }

    @Test fun `the same hill is always the same`() {
        val a = Hills(Level.ALL[40], 9); val b = Hills(Level.ALL[40], 9); for (x in 0..900 step 7) assertEquals(a.bed(x.toFloat()), b.bed(x.toFloat()), 0f); assertEquals(a.items.size, b.items.size)
        assertEquals(3, a.items.count { it.kind == ItemKind.SUN })
    }

    @Test fun `behind the first screen nothing ever ends`() {
        val r = Run(Level(Place.CANYON, 50, calm = true)); r.go(300f, down); assertFalse(r.over); assertTrue(r.hills.foes.isEmpty()); assertTrue(r.x > 2000f)
    }
}
