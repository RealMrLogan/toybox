package io.github.realmrlogan.moonmelt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } })

    @Test fun `a new player has one night, one jar and a new Moon`() {
        assertTrue(progress.open(Night.ALL[0])); assertFalse(progress.open(Night.ALL[1])); assertFalse(progress.open(Night.LONG))
        assertEquals(Night.ALL[0], progress.furthest); assertEquals(0, progress.won); assertEquals(listOf(Tint.CLEAR), Tint.entries.filter(progress::owns))
    }

    @Test fun `winning opens the next night, once`() {
        val run = Bot(Run(Night.ALL[0], 3), 1).play(); assertTrue(run.won)
        progress.keep(run); val met = progress.met(Glim.SNAIL); progress.keep(run)
        assertTrue(progress.open(Night.ALL[1])); assertEquals(1, progress.won); assertEquals(1, met); assertEquals(met, progress.met(Glim.SNAIL))
    }

    @Test fun `a run left half way keeps the animals and the long best`() {
        val run = Bot(Run(Night.LONG, 3), 1).play(20f); progress.keep(run)
        assertEquals(run.score, progress.best); assertTrue(progress.met(Glim.SPARK) > 0)
        val night = Bot(Run(Night.ALL[5], 3), 1).play(3f); progress.keep(night)
        assertEquals(0, progress.tries(Night.ALL[5])); assertEquals(0, progress.stars(Night.ALL[5]))
    }

    @Test fun `losing brings luck until the night is won`() {
        val n = Night.ALL[0]
        repeat(2) { val r = Run(n, 1); while (!r.over) { r.pile.add(Stuff.SOOT, Glim.SPARK, (it % 5) - 2f, HELD_Y); repeat(20) { r.step() } }; progress.keep(r) }
        assertEquals(2, progress.tries(n)); assertEquals(2, Run(n, 1, 2).breaths)
        progress.keep(Bot(Run(n, 3, 2), 1).play()); assertEquals(0, progress.tries(n))
    }

    @Test fun `stars win jars, and something unreadable is not earned yet`() {
        kept["stars0"] = 7; kept["stars1"] = 7; assertTrue(progress.owns(Tint.ROSE)); progress.tint = Tint.ROSE; progress.tint = Tint.GOLD
        assertEquals(Tint.ROSE, progress.tint)
        kept["tint"] = 99; assertEquals(Tint.CLEAR, progress.tint); kept["stars2"] = -8; assertEquals(0, progress.stars(Night.ALL[2]))
    }

    @Test fun `every jar can be won`() = assertTrue(Tint.entries.all { it.stars <= Night.ALL.size * 3 })
}
