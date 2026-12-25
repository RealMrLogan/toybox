package io.github.realmrlogan.scamper.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class Memory : ProgressStore {
        val kept = HashMap<String, Int>()
        override fun get(name: String) = kept[name] ?: 0
        override fun set(name: String, value: Int) { kept[name] = value }
    }

    private val progress = Progress(Memory())

    @Test fun `finishing a trail opens the next`() {
        assertEquals(Trail.ALL[0], progress.furthest)
        progress.award(Trail.ALL[0], Star.FLAG)
        assertEquals(Trail.ALL[1], progress.furthest)
        assertFalse(progress.open(Trail.ALL[2]))
    }

    @Test fun `a new zone needs stars too`() {
        for (i in 0..3) progress.award(Trail.ALL[i], Star.FLAG)
        assertFalse(progress.open(Trail(Zone.RIVER, 0)))
        progress.award(Trail.ALL[0], Star.CLEAN)
        progress.award(Trail.ALL[1], Star.COINS)
        assertTrue(progress.open(Trail(Zone.RIVER, 0)))
    }

    @Test fun `no zone asks for more stars than there are before it`() {
        for (z in Zone.entries) assertTrue(z.needs <= z.ordinal * TRAILS_PER_ZONE * 3)
        for (r in Runner.entries) assertTrue(r.stars <= Trail.ALL.size * 3)
        for (h in Hat.entries) assertTrue(h.stars <= Trail.ALL.size * 3)
    }

    @Test fun `stars add up and are never lost`() {
        progress.award(Trail.ALL[0], Star.FLAG or Star.CLEAN)
        progress.award(Trail.ALL[0], Star.FLAG or Star.COINS)
        assertEquals(3, progress.allStars)
    }

    @Test fun `an animal is paid for once`() {
        assertFalse(progress.pick(Runner.MONKEY))
        progress.earn(350)
        assertTrue(progress.pick(Runner.MONKEY))
        assertEquals(50, progress.coins)
        assertTrue(progress.pick(Runner.FOX))
        assertTrue(progress.pick(Runner.MONKEY))
        assertEquals(50, progress.coins)
        assertEquals(Runner.MONKEY, progress.runner)
    }

    @Test fun `the frog comes with the first zone and the jaguar with stars`() {
        progress.earn(9999)
        assertFalse(progress.pick(Runner.FROG))
        assertFalse(progress.pick(Runner.JAGUAR))
        for (i in 0..3) progress.award(Trail.ALL[i], 7)
        assertTrue(progress.pick(Runner.FROG))
        for (i in 4..14) progress.award(Trail.ALL[i], 7)
        assertTrue(progress.pick(Runner.JAGUAR))
    }

    @Test fun `two falls on a trail bring help, until it is finished`() {
        val t = Trail.ALL[0]
        progress.fell(t)
        assertFalse(progress.helps(t))
        progress.fell(t)
        assertTrue(progress.helps(t))
        assertFalse(progress.helps(Trail.ALL[1]))
        progress.award(t, 0)
        assertTrue(progress.helps(t))
        progress.award(t, Star.FLAG)
        assertFalse(progress.helps(t))
    }

    @Test fun `a hat is paid for once, and can come off`() {
        assertFalse(progress.wear(Hat.PARTY))
        progress.earn(150)
        assertTrue(progress.wear(Hat.PARTY))
        assertEquals(Hat.PARTY, progress.hat)
        assertTrue(progress.wear(null))
        assertEquals(null, progress.hat)
        assertTrue(progress.wear(Hat.PARTY))
        assertEquals(50, progress.coins)
        assertFalse(progress.wear(Hat.CROWN))
        for (t in Trail.ALL.take(20)) progress.award(t, 7)
        assertTrue(progress.wear(Hat.CROWN))
    }

    @Test fun `only a longer Wild Run is a new best`() {
        assertTrue(progress.ran(400))
        assertFalse(progress.ran(300))
        assertEquals(400, progress.best)
    }
}
