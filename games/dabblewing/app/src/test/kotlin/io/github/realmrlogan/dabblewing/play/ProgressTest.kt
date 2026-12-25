package io.github.realmrlogan.dabblewing.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } })
    private fun won(l: Level) = (1..20).asSequence().map { Bot(Run(l), it).play() }.first { it.won }

    @Test fun `a new player has one hill and one coat`() {
        assertTrue(progress.open(Level.ALL[0])); assertFalse(progress.open(Level.ALL[1])); assertFalse(progress.open(Level.MOON[0])); assertFalse(progress.open(Level.ENDLESS))
        assertEquals(Level.ALL[0], progress.furthest); assertEquals(listOf(Coat.ACORN), Coat.entries.filter(progress::owns))
    }

    @Test fun `a win opens the next hill, and is paid once`() {
        val run = won(Level.ALL[0]); run.popped[0] = 2
        progress.keep(run); progress.keep(run)
        assertTrue(progress.open(Level.ALL[1])); assertEquals(Level.ALL[1], progress.furthest); assertEquals(2, progress.met(FoeKind.BLOT)); assertEquals(run.percent, progress.painted(Level.ALL[0]))
    }

    @Test fun `suns add up over several runs`() {
        val run = won(Level.ALL[0]); kept["suns0"] = 7 and run.suns.inv(); assertEquals(0, progress.stars(Level.ALL[0]))
        progress.keep(run); assertEquals(3, progress.stars(Level.ALL[0]) and 3)
    }

    @Test fun `a run left half way keeps only the Smudges and the furthest on the Long Way`() {
        val run = Bot(Run(Level.ENDLESS, 0, 3), 1).play(20f); progress.keep(run); assertEquals(run.far.toInt(), progress.best); assertTrue(progress.best > 100)
        progress.keep(Bot(Run(Level.ALL[5]), 1).play(5f)); assertEquals(0, progress.tries(Level.ALL[5])); assertEquals(0, progress.stars(Level.ALL[5]))
    }

    @Test fun `lost tries slow the rain till the hill is won`() {
        val l = Level.ALL[40]; fun idle(tries: Int) = Run(l, tries).also { while (!it.over) it.step() }
        repeat(2) { val r = idle(progress.tries(l)); assertFalse(r.won); progress.keep(r) }
        assertEquals(2, progress.tries(l)); assertTrue(idle(6).time > idle(0).time); progress.keep(won(l)); assertEquals(0, progress.tries(l))
    }

    @Test fun `the moonlit hills open at the end, and keep their own stars`() {
        kept["stars53"] = 1; assertTrue(progress.open(Level.MOON[0])); assertFalse(progress.open(Level.MOON[1])); for (i in 0..53) kept["stars$i"] = 7; assertEquals(Level.MOON[0], progress.furthest)
        kept["moonstars0"] = 1; assertTrue(progress.open(Level.MOON[1])); assertEquals(163, progress.allStars)
    }

    @Test fun `stars win coats, and something unreadable is not earned yet`() {
        for (i in 0..2) kept["stars$i"] = 7
        progress.coat = Coat.MOSS; progress.coat = Coat.RAINBOW; assertEquals(Coat.MOSS, progress.coat)
        kept["coat"] = 99; assertEquals(Coat.ACORN, progress.coat); kept["stars3"] = -8; assertEquals(0, progress.stars(Level.ALL[3]))
        assertTrue(Coat.entries.all { it.stars <= 6 * Level.ALL.size })
    }
}
