package io.github.realmrlogan.swishtail.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory
import kotlin.math.cos
import kotlin.math.sin

class RunTest {
    private val run = Run(Picture.ALL[0], 8f)

    /** Puts something in the middle of the air, out of the picture's own way. */
    private fun Run.put(kind: Kind, x: Float = 0f, y: Float = 5f) = air.first { !it.live }.also {
        it.kind = kind; it.live = true; it.age = 1f; it.cuts = kind.cuts; it.x = x; it.y = y; it.vx = 0f; it.vy = 0f; it.pull = 9f; it.turn = 0f; it.cool = 0f; it.around = null; it.motion = Motion.LEAP
    }

    private var clock = 0.0
    private fun Run.swipe(x0: Float, y0: Float, x1: Float, y1: Float, seconds: Float = 0.15f) {
        touch(0, x0, y0, clock)
        for (i in 1..10) { clock += seconds / 10; move(0, x0 + (x1 - x0) * i / 10, y0 + (y1 - y0) * i / 10, clock) }
        lift(0)
    }

    private fun Run.happened() = ArrayList<What>().also { l -> eachEvent { l += it.what } }

    @Test fun `a swipe cuts fruit and paints`() {
        val f = run.put(Kind.APPLE)
        run.swipe(-3f, 5f, 3f, 5f)
        assertFalse(f.live)
        assertTrue(run.colour > 0f)
        assertEquals(listOf(What.CUT), run.happened())
    }

    @Test fun `resting or creeping a finger cuts nothing`() {
        val f = run.put(Kind.APPLE)
        run.swipe(-3f, 5f, 3f, 5f, seconds = 4f)
        assertTrue(f.live)
    }

    @Test fun `three in one stroke is a flourish, three strokes are not`() {
        for (x in listOf(-2f, 0f, 2f)) run.put(Kind.APPLE, x)
        run.swipe(-4f, 5f, 4f, 5f)
        assertEquals(3, run.bestFlourish)
        val other = Run(Picture.ALL[0], 8f)
        repeat(3) { other.put(Kind.APPLE); other.swipe(-2f, 5f, 2f, 5f) }
        assertEquals(0, other.bestFlourish)
        assertTrue(run.colour > other.colour)
    }

    @Test fun `a stroke runs dry`() {
        run.touch(0, -7f, 3f, 0.0)
        for (i in 1..40) run.move(0, if (i % 2 == 0) -7f else 7f, 3f, i * 0.1)
        assertFalse(run.strokes[0].down)
        val f = run.put(Kind.APPLE)
        run.move(0, 0f, 5f, 5.0)
        assertTrue(f.live)
        assertTrue(What.DRY in run.happened())
    }

    @Test fun `a blot washes colour off and ends the stroke`() {
        repeat(4) { run.put(Kind.APPLE); run.swipe(-2f, 5f, 2f, 5f) }
        val before = run.colour
        run.put(Kind.BLOT, -1f); val behind = run.put(Kind.APPLE, 2f)
        run.swipe(-4f, 5f, 4f, 5f)
        assertTrue(run.colour < before)
        assertTrue(behind.live)
    }

    @Test fun `brushing the edge of a blot is forgiven`() {
        val b = run.put(Kind.BLOT)
        run.swipe(-3f, 5.6f, 3f, 5.6f)
        assertTrue(b.live)
    }

    @Test fun `bamboo is only cut across`() {
        val f = run.put(Kind.BAMBOO)
        run.swipe(0f, 2f, 0f, 8f)
        assertTrue(f.live)
        assertEquals(listOf(What.SKID), run.happened())
        f.cool = 0f; f.x = 0f; f.y = 5f; f.turn = 0f
        run.swipe(-3f, 4f, 3f, 6f)
        assertFalse(f.live)
    }

    @Test fun `a melon takes three cuts and hops`() {
        val f = run.put(Kind.MELON)
        repeat(3) { i ->
            assertTrue("cut $i", f.live)
            f.cool = 0f; f.y = 5f; f.x = 0f
            run.swipe(-3f, 5f, 3f, 5f)
            if (i < 2) assertTrue(f.vy < 0)
        }
        assertFalse(f.live)
    }

    @Test fun `a pod throws out peas and a lantern slows time`() {
        run.put(Kind.PEAPOD)
        run.swipe(-3f, 5f, 3f, 5f)
        assertEquals(PEAS, run.air.count { it.live && it.kind == Kind.PEA })
        run.put(Kind.LANTERN, 0f, 2f)
        run.swipe(-3f, 2f, 3f, 2f)
        assertTrue(run.slow > 3f)
        val t = run.time; repeat(120) { run.step(DT) }
        assertTrue(run.time - t < 0.6f)
    }

    @Test fun `the Big Blot gives way only to strokes along its line`() {
        val p = Picture.ALL[5]
        val run = Run(p, 8f)
        while (run.big!!.age < 2f) run.step(DT)
        val b = run.big!!
        fun along(a: Float) { run.air.forEach { it.live = false }; run.swipe(b.x - cos(a) * 4, b.y - sin(a) * 4, b.x + cos(a) * 4, b.y + sin(a) * 4) }
        along(b.line + 1.5f)
        assertEquals(0, b.done)
        val before = run.colour
        repeat(p.strokes.size) { along(b.line) }
        assertTrue(b.beaten)
        assertTrue(run.colour > before + 0.1f)
    }

    @Test fun `colour covers exactly what was earned, and comes off again`() {
        val c = Cover()
        c.paint(0.5f, 0f, 5f, 8f); assertEquals(64, c.painted.count { it })
        c.paint(0.25f, -8f, 0f, 8f); assertEquals(32, c.painted.count { it })
        c.paint(1f, 8f, 9f, 8f); assertTrue(c.painted.all { it })
        var n = 0; while (c.nextChange() >= 0) n++
        assertEquals(128, n)
    }

    @Test fun `the Long Scroll ends after three slips and gets a good player far`() {
        val idle = Run(null, 8f, openScrolls = 5, seed = 3)
        var s = 0f; while (!idle.over && s < 60) { idle.step(DT); s += DT }
        assertTrue(idle.over)
        val scores = (1..6).map { Hand(Run(null, 8f, openScrolls = 5, seed = it), 0.4f, careful = true, seed = it).play(400f).score }.sorted()
        println("Long Scroll: $scores")
        assertTrue("$scores", scores[2] > 40)
    }

    @Test fun `playing creates no garbage`() {
        val bean = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        fun play(): Long {
            val run = Run(Picture.ALL[29], 8f)
            val sink: (Event) -> Unit = { clock += it.x * 1e-9 }
            val from = bean.getThreadAllocatedBytes(Thread.currentThread().threadId())
            repeat(120 * 40) { i ->
                run.step(DT)
                if (i % 60 == 0) run.touch(0, -7f, 5f, i / 120.0)
                run.move(0, -7f + (i % 60) * 0.23f, 5f, i / 120.0)
                run.eachEvent(sink); while (run.cover.nextChange() >= 0) Unit
            }
            return bean.getThreadAllocatedBytes(Thread.currentThread().threadId()) - from
        }
        play(); play()
        val bytes = play()
        assertTrue("$bytes bytes in 40 seconds", bytes < 20_000)
    }
}
