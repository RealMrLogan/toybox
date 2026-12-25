package io.github.realmrlogan.hopstitch.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

private const val DT = 1 / 60f

class RunTest {
    private fun run(i: Int = 0) = Run(Journey.ALL[i], Journey.ALL[i].seed)
    private fun Run.wait(s: Float) { var t = 0f; while (t < s) { step(DT); t += DT } }
    private fun Run.go(way: Way) { hop(way); wait(0.25f) }

    /** Plays until a row like [ground] is next, and she can step on it whenever she likes. */
    private fun before(ground: Ground, from: Int = 0): Run = Journey.ALL.drop(from).firstNotNullOf { j ->
        Run(j, j.seed).takeIf { r ->
            Autopilot(r).play(60f) { r.rows[r.purl.spot.row].safe && r.purl.resting && r.rows[r.purl.spot.row + 1].ground == ground }
            r.phase == Phase.PLAYING
        }
    }

    /** Steps on and stays there until something happens. */
    private fun stay(r: Run, vararg what: Event): Boolean {
        r.events.clear()
        repeat(4000) {
            r.step(DT)
            if (r.events.any { it in what }) return true
            if (r.phase == Phase.PLAYING && r.purl.resting && r.rows[r.purl.spot.row].safe) r.hop(Way.AHEAD)
        }
        return false
    }

    @Test fun `hops go where they're asked to, one square at a time`() {
        val r = run()
        assertEquals(START_ROW, r.purl.spot.row)
        r.go(Way.RIGHT); assertEquals(1f, r.purl.x, 0.01f)
        r.go(Way.LEFT); r.go(Way.LEFT); assertEquals(-1f, r.purl.x, 0.01f)
        r.go(Way.BACK); assertEquals(0, r.purl.spot.row)
        r.go(Way.BACK); assertEquals("not off the blanket", 0, r.purl.spot.row)
        assertTrue(Event.NUDGE in r.events)
        repeat(12) { r.go(Way.RIGHT) }; assertTrue(r.purl.x <= EDGE)
    }

    @Test fun `a hop asked for during another comes right after it`() {
        val r = run()
        r.hop(Way.LEFT); r.step(DT); r.hop(Way.RIGHT); r.wait(0.5f)
        assertEquals(0f, r.purl.x, 0.01f)
    }

    @Test fun `a car sends her back to where she last was safe, and nothing is lost`() {
        val r = before(Ground.ROAD)
        assertTrue(stay(r, Event.BUMP))
        assertEquals(Phase.ROLLING, r.phase)
        r.wait(1.3f)
        assertEquals(Phase.PLAYING, r.phase)
        assertEquals(1, r.bumps)
        assertTrue(r.rows[r.purl.spot.row].safe)
    }

    @Test fun `every kind of row can knock her over`() {
        assertTrue(stay(before(Ground.ZIP, 6), Event.BUMP))
        assertTrue(stay(before(Ground.NEEDLES, 12), Event.BUMP))
        assertTrue(stay(before(Ground.CUSHION, 18), Event.BUMP))
        assertTrue(stay(before(Ground.LOOSE, 24), Event.DROP))
        assertTrue(stay(before(Ground.STREAM), Event.SPLASH))
    }

    @Test fun `after three bumps on one stretch everything slows down`() {
        val r = before(Ground.ROAD)
        repeat(3) { assertFalse(r.kind); assertTrue(stay(r, Event.BUMP, Event.SPLASH)); r.wait(1.2f) }
        assertTrue(r.kind)
        val t = r.time; r.wait(1f)
        assertTrue(r.time - t < 0.8f)
    }

    @Test fun `Knits follow in her steps, gather when she rests, and are tucked in at a nest`() {
        val r = Run(Journey.ALL[5], Journey.ALL[5].seed)
        Autopilot(r).play(100f) { r.string.size > 0 }
        val k = r.string[0]
        assertEquals(Fate.FOLLOWING, k.fate)
        Autopilot(r).play(100f) { r.tucked > 0 }
        assertEquals(Fate.TUCKED, k.fate)
        assertTrue(r.home != 0)
        val safe = r.purl.spot.row
        r.events.clear()
        assertTrue(stay(r, Event.BUMP, Event.SPLASH, Event.DROP)); r.wait(1.2f)
        assertEquals("back to the nest, not the start", safe, r.purl.spot.row)
        assertEquals(Fate.TUCKED, k.fate)
    }

    @Test fun `a Knit that gets bumped can always be fetched again`() {
        var lost = 0
        for (j in Journey.ALL) {
            val r = Run(j, j.seed)
            Autopilot(r).play(60f) { r.string.size > 0 && r.string.last().behind > 0 && !r.rows[r.string.last().spot.row].safe }
            val k = r.string.lastOrNull() ?: continue
            r.events.clear()
            var t = 0
            while (Event.LOST_KNIT !in r.events && t++ < 900 && r.phase == Phase.PLAYING) r.step(DT)
            if (Event.LOST_KNIT !in r.events) continue
            lost++
            r.wait(1f)
            assertEquals(Fate.WAITING, k.fate)
            assertTrue(r.rows[k.spot.row].safe && !r.rows[k.spot.row].blocked(k.spot.at.toInt()) && abs(k.spot.at) <= EDGE)
        }
        println("$lost Knits were bumped and waited on a quiet row")
        assertTrue("$lost", lost > 0)
    }

    @Test fun `the Long Blanket takes the Knits first, and then the run`() {
        val r = Run(null, 1)
        Autopilot(r).play(60f) { r.string.size > 0 && r.rows[r.purl.spot.row].safe }
        assertTrue(r.string.size > 0)
        assertTrue(stay(r, Event.BUMP, Event.SPLASH, Event.DROP))
        assertEquals(Phase.ROLLING, r.phase)
        assertTrue(r.string.isEmpty())
        r.wait(1.3f)
        assertEquals(Phase.PLAYING, r.phase)
        assertTrue(r.safe > 0f)
        r.wait(1.5f)
        if (r.phase == Phase.PLAYING) assertTrue(stay(r, Event.OUT))
        assertEquals(Phase.OUT, r.phase)
    }

    @Test fun `the Long Blanket comes undone behind her, and not before she sets off`() {
        val r = Run(null, 3)
        r.wait(20f)
        assertEquals(Phase.PLAYING, r.phase)
        Autopilot(r).play(30f) { r.furthest > 8 }
        var t = 0
        while (r.phase != Phase.OUT && t++ < 60 * 60) r.step(DT)
        assertEquals("standing still ends it", Phase.OUT, r.phase)
        assertTrue(r.rows.size < 200)
    }

    /** Rows are never without a way through: a tree on every square of one would be a wall. */
    @Test fun `trees never make a wall`() {
        for (s in 1..40) for (r in Run(null, s).also { it.wait(0.1f) }.rows) assertTrue((-EDGE..EDGE).count { !r.blocked(it) } >= 4)
    }
}
