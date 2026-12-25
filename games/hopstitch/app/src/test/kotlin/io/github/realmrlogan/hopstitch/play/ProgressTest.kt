package io.github.realmrlogan.hopstitch.play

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

    private val memory = Memory()
    private val progress = Progress(memory)

    private fun finish(j: Journey, knits: Int = 0) { memory.set("done_${j.index}", 1); memory.set("home_${j.index}", (1 shl knits) - 1) }

    @Test fun `finishing a journey opens the next`() {
        assertEquals(Journey.ALL[0], progress.furthest)
        finish(Journey.ALL[0])
        assertEquals(Journey.ALL[1], progress.furthest)
        assertFalse(progress.open(Journey.ALL[2]))
    }

    @Test fun `a new blanket waits for Knits too`() {
        for (i in 0 until STEPS) finish(Journey.ALL[i], knits = 1)
        assertEquals(Blanket.HARVEST.needs - STEPS, progress.short(Blanket.HARVEST))
        assertFalse(progress.open(Journey(Blanket.HARVEST, 0)))
        for (i in 0 until 2) finish(Journey.ALL[i], knits = 3)
        assertTrue(progress.open(Journey(Blanket.HARVEST, 0)))
    }

    @Test fun `no blanket asks for more than two Knits in three of those before it`() {
        for (b in Blanket.entries) assertTrue(b.title, b.needs <= b.ordinal * STEPS * KNITS * 0.81f)
    }

    @Test fun `a run pays for its buttons, its new Knits and its gold edge`() {
        val run = Run(Journey.ALL[0], Journey.ALL[0].seed)
        assertTrue(Autopilot(run).play(100f))
        val first = progress.keep(run)
        assertEquals(KNITS, first.newKnits)
        assertEquals(run.buttons + KNITS * KNIT_WORTH, first.buttons)
        assertTrue(progress.gold(Journey.ALL[0]) && progress.finished(Journey.ALL[0]))
        assertEquals("the same Knits only count once", run.buttons, progress.keep(run).buttons)
        assertEquals(KNITS, progress.allHome)
        assertEquals(listOf(0, 1, 2), progress.family())
    }

    @Test fun `leaving half way keeps the Knits already tucked in, but doesn't finish the journey`() {
        val j = Journey.ALL[8]
        val run = Run(j, j.seed)
        Autopilot(run).play(100f) { run.tucked > 0 }
        progress.keep(run)
        assertEquals(run.tucked, progress.allHome)
        assertFalse(progress.finished(j))
    }

    @Test fun `the Long Blanket keeps the best and opens after the third journey`() {
        assertFalse(progress.longOpen)
        for (i in 0..2) finish(Journey.ALL[i])
        assertTrue(progress.longOpen)
        val run = Run(null, 1)
        Autopilot(run).play(20f)
        assertTrue(progress.keep(run).best)
        assertEquals(run.score, progress.best)
        assertFalse(progress.keep(run).best)
    }

    @Test fun `a jumper is paid for part by part, once`() {
        assertEquals(Jumper(Pattern.STRIPES, Yarn.CHERRY, Yarn.CREAM), progress.jumper)
        val hearts = Jumper(Pattern.HEARTS, Yarn.TEAL, Yarn.CREAM)
        assertEquals(55, progress.price(hearts))
        assertFalse(progress.wear(hearts))
        memory.set("buttons", 60)
        assertTrue(progress.wear(hearts))
        assertEquals(5, progress.buttons)
        assertEquals(hearts, progress.jumper)
        assertTrue(progress.wear(Jumper(Pattern.HEARTS, Yarn.CREAM, Yarn.TEAL)))
        assertEquals(5, progress.buttons)
        assertEquals("one yarn twice is paid for once", Yarn.PLUM.price, progress.price(Jumper(Pattern.PLAIN, Yarn.PLUM, Yarn.PLUM)))
    }

    @Test fun `a careful player can buy everything without playing the same journey again and again`() {
        val everything = Pattern.entries.sumOf { it.price } + Yarn.entries.sumOf { it.price }
        val lying = Journey.ALL.sumOf { j -> Run(j, j.seed).rows.count { it.button != NOBODY } }
        val fromKnits = Journey.ALL.size * KNITS * KNIT_WORTH
        println("Everything costs $everything; the journeys hold $lying, and the Knits bring $fromKnits")
        assertTrue("$everything", everything < fromKnits + lying)
    }

    @Test fun `something unreadable means not earned yet`() {
        memory.set("pattern", 99); memory.set("main_yarn", -4)
        assertEquals(Jumper(Pattern.STRIPES, Yarn.CHERRY, Yarn.CREAM), progress.jumper)
    }

    @Test fun `every chart goes round the jumper without a seam`() {
        for (p in Pattern.entries) for (y in 0 until CHART_HIGH) for (x in 0 until CHART_WIDE) assertEquals(p.title, p.second(x, y), p.second(x + CHART_WIDE, y))
    }
}
