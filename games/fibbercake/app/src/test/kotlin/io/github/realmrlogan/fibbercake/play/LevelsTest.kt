package io.github.realmrlogan.fibbercake.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelsTest {
    @Test fun `every level can be won with every star`() {
        assertEquals(World.entries.size * PER_WORLD, Level.ALL.size)
        for (l in Level.ALL) if (!l.isSpot) { val s = Chef().play(Stage(l.fresh(), OUTLINES[l.cake])); assertEquals("level ${l.index + 1}: $l", 7, s.stars) }
    }

    @Test fun `a child's hand is steady enough`() {
        for (l in Level.ALL) if (!l.isSpot) { val won = (0 until 20).count { Chef(26f, Random(it)).play(Stage(l.fresh(), OUTLINES[l.cake])).won }; assertTrue("level ${l.index + 1}: $won of 20", won >= 14) }
    }

    @Test fun `a level reads as it was written`() { for (l in Level.ALL) assertEquals(l.toString(), Level.read(l.index, l.toString()).toString()) }

    @Test fun `each world has its own cakes and brings something new`() {
        for (w in World.entries) for (l in w.levels) assertTrue(l.cake in w.cakes)
        assertTrue(World.SHED.levels.any { it.pebbles.isNotEmpty() } && World.CAFE.levels.none { it.pebbles.isNotEmpty() }); assertTrue(World.BEACH.levels.all { it.shy || it.isSpot }); assertTrue(World.ATTIC.levels.all { it.spin != 0f || it.isSpot })
        assertTrue(World.entries.all { it.levels.last().big })
    }

    @Test fun `the Late Rush always finds something to cut`() {
        val r = Rush(OUTLINES, 3); val times = ArrayList<Long>()
        repeat(40) { val t = System.nanoTime(); val l = r.next(); times += System.nanoTime() - t; assertTrue("$l", Chef().play(Stage(l, OUTLINES[l.cake])).won); r.fed() }
        println("Rush: ${times.average() / 1e6} ms a cake"); assertEquals(40, r.served)
        repeat(3) { r.next(); do { val on = r.step(.05f) } while (on) }; assertTrue(r.over)
    }
}
