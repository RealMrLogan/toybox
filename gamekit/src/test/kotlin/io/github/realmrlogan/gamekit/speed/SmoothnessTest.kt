package io.github.realmrlogan.gamekit.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PERIOD = 16_666_666L

class SmoothnessTest {
    private val s = Smoothness(PERIOD)
    private var due = 1000 * PERIOD

    /** A picture that takes [ms] when the screen asks again [turns] later. */
    private fun picture(ms: Int, turns: Int = 1) { s.picture(due, ms * 1_000_000L); due += turns * PERIOD }

    @Test fun `every picture on time is perfectly smooth, even if each is ready two turns late`() {
        repeat(601) { picture(30) }
        assertEquals(600, s.frames); assertEquals(600, s.turns)
        assertEquals(60, s.worstSecond); assertEquals(0, s.slow); assertEquals(16, s.longestMs)
    }

    @Test fun `one long picture is a pause, and shows in the worst second`() {
        repeat(300) { picture(10) }
        picture(95, turns = 6)
        repeat(300) { picture(10) }
        assertEquals(1, s.slow); assertEquals(99, s.longestMs)
        assertEquals(55, s.worstSecond)
        assertEquals(600, s.frames); assertEquals(605, s.turns)
    }

    @Test fun `says whether the game or the drawing made the longest pause, and when`() {
        repeat(300) { picture(10) }
        s.picture(due, 95_000_000L, 80_000_000L); due += 6 * PERIOD
        repeat(300) { picture(10) }
        assertEquals(80, s.longestWorkMs); assertEquals(5, s.longestAtS)
    }

    @Test fun `half the pictures is 30 a second`() {
        repeat(200) { picture(25, turns = 2) }
        assertEquals(2 * s.frames, s.turns); assertEquals(30, s.worstSecond)
    }

    @Test fun `a menu that stands still is no stutter`() {
        repeat(100) { picture(10) }
        due += 500 * PERIOD
        repeat(100) { picture(10) }
        assertEquals(s.frames, s.turns); assertEquals(1, s.longest)
    }

    @Test fun `3D pictures are timed from one to the next, with some jitter`() {
        var now = 5_000_000_000L
        repeat(300) { s.turn(now + it % 3 * 2_000_000L); now += PERIOD }
        assertEquals(s.frames, s.turns)
        now += 3 * PERIOD; s.turn(now) // three turns missed
        assertEquals(s.frames + 3, s.turns)
        now += 5_000_000_000L; s.turn(now) // the tablet was put down
        assertEquals(s.frames + 3, s.turns)
        assertTrue(s.seconds in 5.0..5.1)
    }

    @Test fun `reports what Toybox reads`() {
        repeat(61) { picture(10) }
        assertEquals("version=1.3\nhz=60\nframes=60\nturns=60\nslow=0\nworstSecond=60\nlongestMs=16\nlongestWorkMs=0\nlongestAtS=0", s.report(mapOf("version" to "1.3")))
    }
}
