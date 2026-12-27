package io.github.realmrlogan.warblewall.play

import com.sun.management.ThreadMXBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory

class RunTest {
    private fun run(song: Int = 0, tries: Int = 0) = Song.ALL[song].let { Run(it, false, Charts.of(it), tries) }
    private fun Run.wait(until: (Run) -> Boolean) { var n = 0; while (!until(this)) { step(FRAME); check(n++ < 20_000) } }
    private fun Run.next() = chart.rows[next]
    private fun Run.whats() = (0 until pending()).map { event(it).what }.also { clear() }

    @Test fun `nothing moves before the first tile is tapped`() {
        val r = run(); val at = r.at; repeat(200) { r.step(FRAME) }; assertEquals(at, r.at); assertEquals(State.WAITING, r.state)
        r.touch((r.next().lane + 2) % 4 + .5f); assertEquals("no slip while waiting", 0, r.slips)
        r.touch(r.next().lane + .5f); assertEquals(State.PLAYING, r.state); assertEquals(1, r.played); assertTrue(r.nextSound() != null)
    }

    @Test fun `a missed tile costs a heart and comes back`() {
        val r = run(); r.touch(r.next().lane + .5f); val n = r.next; r.wait { it.state == State.BACK }
        assertEquals(HEARTS - 1, r.hearts); assertEquals(n, r.next); r.wait { it.state == State.WAITING }
        assertTrue(r.down(r.next()) in .5f..0.9f); r.touch(r.next().lane + .5f); assertEquals(n + 1, r.next)
    }

    @Test fun `a wrong lane is a slip, a wobble is not`() {
        val r = run(); val first = r.next().lane; r.touch(first + .5f); r.touch(first + .5f); assertEquals("wobble", 0, r.slips)
        r.wait { it.at > it.next().at }; val bad = (0..3).first { it != r.next().lane && it != first }; r.touch(bad + .5f); assertEquals(1, r.slips)
        r.touch(bad + .5f); assertEquals("safe for a moment", 1, r.slips)
        assertTrue(What.WRONG in r.whats())
    }

    @Test fun `a tap just beside its lane still counts`() { val r = run(); val l = r.next().lane; r.touch(if (l == 0) 1.1f else l - .1f); assertEquals(1, r.played) }

    @Test fun `three slips end it, and help comes after lost tries`() {
        val r = run(); r.touch(r.next().lane + .5f)
        while (!r.over) { r.step(FRAME); if (r.state == State.WAITING) r.touch(r.next().lane + .5f) }
        assertEquals(State.LOST, r.state); assertEquals(0, r.stars)
        assertTrue(run(tries = 3).most > r.most && run(tries = 2).ease < r.ease)
    }

    private fun upTo(kind: Kind): Run { for (s in Song.ALL) { val c = Charts.of(s); val k = c.rows.indexOfFirst { it.kind == kind }; if (k < 1) continue; val r = Run(s, false, c); val b = Bot(); while (r.next < k) { b.step(r); r.step(FRAME) }; r.clear(); return r }; error("none") }

    @Test fun `a pair needs both`() { val r = upTo(Kind.PAIR); val p = r.next(); val n = r.next; r.touch(p.other + .5f); assertEquals(n, r.next); r.touch(p.lane + .5f); assertEquals(n + 1, r.next) }

    @Test fun `a bell needs all its taps`() { val r = upTo(Kind.RING); val p = r.next(); val n = r.next; repeat(p.taps) { assertEquals(n, r.next); r.touch(p.lane + .5f); r.lift(p.lane + .5f) }; assertEquals(n + 1, r.next) }

    @Test fun `letting go early costs nothing`() {
        val r = upTo(Kind.HOLD); val p = r.next(); r.wait { it.at > p.at }; r.touch(p.lane + .5f); assertTrue(r.holding >= 0); r.lift(p.lane + .5f); assertEquals(-1, r.holding); assertEquals(0, r.slips)
        val k = upTo(Kind.HOLD); val q = k.next(); k.wait { it.at > q.at }; k.touch(q.lane + .5f); k.clear(); k.wait { it.holding < 0 || it.state != State.PLAYING }; assertTrue(What.HELD in k.whats())
    }

    @Test fun `one finger slides along a ribbon`() {
        val r = upTo(Kind.GLIDE); var x = r.next().lane + .5f; r.wait { it.at > it.next().at }; r.touch(x); val from = r.next
        while (r.next().kind == Kind.GLIDE) { val to = r.next().lane + .5f; if (r.at > r.next().at - .05f) { r.move(x, to); x = to }; r.step(FRAME); assertEquals(0, r.slips) }
        assertTrue(r.next >= from + 2)
    }

    @Test fun `playing makes no garbage`() {
        val s = Song.ALL.last(); val runs = List(3) { Run(s, false, Charts.of(s)) }; val bots = List(3) { Bot() }
        val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean; val me = Thread.currentThread().threadId()
        fun go(i: Int) { var n = 0; while (!runs[i].over && n++ < 20_000) { bots[i].step(runs[i]); runs[i].step(FRAME); while (runs[i].nextSound() != null) Unit; runs[i].clear() } }
        go(0); val before = threads.getThreadAllocatedBytes(me); go(1); val used = threads.getThreadAllocatedBytes(me) - before
        assertTrue("$used bytes", used < 60_000) // the bot's own
    }
}
