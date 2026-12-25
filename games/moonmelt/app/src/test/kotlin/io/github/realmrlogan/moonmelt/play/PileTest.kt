package io.github.realmrlogan.moonmelt.play

import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PileTest {
    private fun Pile.run(seconds: Float) = repeat((seconds / STEP_S).toInt()) { step(STEP_S) }
    private val Pile.live get() = pieces.filter { it.live }

    @Test fun `a heap comes to rest inside every jar, with nothing inside anything else`() {
        for (jar in Jar.entries) {
            val pile = Pile(jar, emptyList(), 30f, 0.15f)
            repeat(26) { i -> pile.add(Stuff.GLASS, Glim.ALL[i % 6], -2f + i * 1.7f % 4f, HELD_Y); pile.run(0.35f) }
            pile.run(5f)
            val all = pile.live
            assertEquals("$jar lost some", 26, all.size)
            for (p in all) {
                assertTrue("$jar: ${p.glim} left at ${p.x}, ${p.y}", abs(p.x) < jar.widest && p.y > p.r - 0.1f)
                assertTrue("$jar: ${p.glim} still moves at ${hypot(p.vx, p.vy)}", hypot(p.vx, p.vy) < 0.6f)
                for (q in all) if (q !== p) assertTrue("$jar: ${p.glim} is in ${q.glim}", hypot(p.x - q.x, p.y - q.y) > (p.r + q.r) * 0.95f)
            }
        }
    }

    @Test fun `a leaning jar sends glass to its low side`() {
        val pile = Pile(Jar.TUB, emptyList(), 30f, 0.15f); val p = pile.add(Stuff.GLASS, Glim.BAT, 0f, 3f)!!
        pile.lean = 0.17f; pile.run(3f)
        assertTrue("${p.x}", p.x > 2f)
    }

    @Test fun `a turning gear carries glass off to one side`() {
        for (spin in listOf(0.25f, -0.25f)) {
            val pile = Pile(Jar.TUB, listOf(Peg(0f, 2f, 1.5f, spin)), 30f, 0.15f); val p = pile.add(Stuff.GLASS, Glim.SNAIL, 0f, 6f)!!
            pile.run(3f)
            assertTrue("spin $spin put it at ${p.x}", if (spin > 0) p.x < -1f else p.x > 1f)
        }
    }

    @Test fun `there is always a place for one more, or a plain no`() {
        val pile = Pile(Jar.TUB, emptyList(), 30f, 0.15f)
        repeat(Pile.MOST) { assertTrue(pile.add(Stuff.GLASS, Glim.SPARK, 0f, it * 1f) != null) }
        assertEquals(null, pile.add(Stuff.GLASS, Glim.SPARK, 0f, 0f))
    }
}
