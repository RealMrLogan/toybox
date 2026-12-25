package io.github.realmrlogan.leapleaf.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } })
    private fun won(p: Page) = (1..20).asSequence().map { Bot(Run(p, 0, it), it).play() }.first { it.won }

    @Test fun `a new player has one page and one paper`() {
        assertTrue(progress.open(Page.ALL[0])); assertFalse(progress.open(Page.ALL[1])); assertFalse(progress.open(Page.BACK[0])); assertFalse(progress.open(Page.ENDLESS))
        assertEquals(Page.ALL[0], progress.furthest); assertEquals(listOf(Paper.LEAF), Paper.entries.filter(progress::owns))
    }

    @Test fun `a climb opens the next page, and is paid once`() {
        val run = won(Page.ALL[0]); run.stomped[0] = 2
        progress.keep(run); progress.keep(run)
        assertTrue(progress.open(Page.ALL[1])); assertEquals(Page.ALL[1], progress.furthest); assertEquals(2, progress.met(FoeKind.CLIP))
    }

    @Test fun `gold scraps add up over several climbs`() {
        kept["scraps0"] = 7 and won(Page.ALL[0]).scraps.inv(); assertEquals(0, progress.stars(Page.ALL[0]) and 2)
        progress.keep(won(Page.ALL[0])); assertEquals(3, progress.stars(Page.ALL[0]) and 3)
    }

    @Test fun `a climb left half way keeps only the gang and the endless best`() {
        val run = Bot(Run(Page.ENDLESS, 0, 3), 1).play(20f); progress.keep(run); assertEquals(run.high.toInt(), progress.best); assertTrue(progress.best > 10)
        progress.keep(Bot(Run(Page.ALL[5]), 1).play(5f)); assertEquals(0, progress.tries(Page.ALL[5])); assertEquals(0, progress.stars(Page.ALL[5]))
    }

    @Test fun `lost tries bring hearts until the page is won`() {
        val p = Page.ALL[0]
        repeat(2) { val r = Run(p, progress.tries(p)); while (!r.over) { r.aim(4f); r.step() }; assertFalse(r.won); progress.keep(r) }
        assertEquals(2, progress.tries(p)); assertEquals(HEARTS + 1, Run(p, 2).hearts); progress.keep(won(p)); assertEquals(0, progress.tries(p))
    }

    @Test fun `the back of the book opens at the end, and keeps its own stars`() {
        kept["stars59"] = 1; assertTrue(progress.open(Page.BACK[0])); assertFalse(progress.open(Page.BACK[1])); for (i in 0..59) kept["stars$i"] = 7; assertEquals(Page.BACK[0], progress.furthest)
        kept["backstars0"] = 1; assertTrue(progress.open(Page.BACK[1])); assertEquals(181, progress.allStars)
    }

    @Test fun `stars win papers, and something unreadable is not earned yet`() {
        for (i in 0..2) kept["stars$i"] = 7
        progress.paper = Paper.GINGHAM; progress.paper = Paper.GOLD; assertEquals(Paper.GINGHAM, progress.paper)
        kept["paper"] = 99; assertEquals(Paper.LEAF, progress.paper); kept["stars3"] = -8; assertEquals(0, progress.stars(Page.ALL[3]))
        assertTrue(Paper.entries.all { it.stars <= 360 })
    }
}
