package io.github.realmrlogan.moonmelt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private val empty = Night(Make(Glim.MOON), Jar.TUB, 1, par = 10)
    private fun Run.wait(seconds: Float, see: (Event) -> Unit = {}) = repeat((seconds / STEP_S).toInt()) { step(); eachEvent(see) }
    private fun Run.live(stuff: Stuff = Stuff.GLASS) = pile.pieces.filter { it.live && it.stuff == stuff }
    private fun Run.dropAt(x: Float) { aim(x); drop(); wait(1.4f) }

    @Test fun `two the same melt into the next`() {
        val r = Run(empty, 1); r.dropAt(0f); r.dropAt(0f)
        assertEquals(listOf(Glim.FIREFLY), r.live().map { it.glim }); assertEquals(1, r.score); assertEquals(1, r.best)
    }

    @Test fun `different ones lie side by side`() {
        val r = Run(empty, 1); r.pile.add(Stuff.GLASS, Glim.FROG, 0f, 2f); r.pile.add(Stuff.GLASS, Glim.BAT, 1f, 5f); r.wait(3f)
        assertEquals(2, r.live().size); assertEquals(0, r.score)
    }

    @Test fun `melting while hot makes a streak, and counts for more`() {
        val r = Run(empty, 1)
        for ((g, x) in listOf(Glim.BAT to -1f, Glim.SNAIL to 0.4f)) r.pile.add(Stuff.GLASS, g, x, 1.2f)
        r.wait(0.8f); r.pile.add(Stuff.GLASS, Glim.SNAIL, 0.4f, 5f); r.wait(3f)
        assertEquals(listOf(Glim.FROG), r.live().map { it.glim }); assertEquals(2, r.best); assertEquals(Glim.BAT.points + 2 * Glim.FROG.points, r.score)
    }

    @Test fun `only hot glass thaws frost and burns soot`() {
        val r = Run(Night(Make(Glim.MOON), Jar.VASE, 1, par = 10), 1) // narrow at the foot, so everything touches
        val ice = r.pile.add(Stuff.GLASS, Glim.BAT, -1.6f, 1.5f)!!; ice.frosted = true
        r.pile.add(Stuff.SOOT, Glim.SPARK, 2f, 1f); r.pile.add(Stuff.GLASS, Glim.SNAIL, 0.4f, 3f)
        r.wait(2f); assertTrue(ice.frosted); assertEquals(1, r.live(Stuff.SOOT).size)
        var thawed = 0; var burnt = 0
        r.pile.add(Stuff.GLASS, Glim.SNAIL, 0.4f, 5f); r.wait(3f) { if (it.what == What.THAW) thawed++; if (it.what == What.BURN) burnt++ }
        assertEquals(1, thawed); assertEquals(1, burnt); assertEquals(0, r.live(Stuff.SOOT).size)
    }

    @Test fun `a prism melts with whatever it touches first`() {
        val r = Run(empty, 1); r.pile.add(Stuff.GLASS, Glim.OWL, 0f, 2.2f); r.wait(1f); r.pile.add(Stuff.PRISM, Glim.SPARK, 0f, 7f); r.wait(3f)
        assertEquals(listOf(Glim.CAT), r.live().map { it.glim })
    }

    @Test fun `two Moons go up in light`() {
        val r = Run(Night.LONG, 1); r.pile.add(Stuff.GLASS, Glim.MOON, -1f, 3f); r.pile.add(Stuff.GLASS, Glim.MOON, 1f, 9f)
        var seen = false; r.wait(4f) { if (it.what == What.MOONBURST) seen = true }
        assertTrue(seen); assertEquals(0, r.live().size); assertTrue(r.score >= 200)
    }

    @Test fun `a full jar ends the night, and a breath puts it off`() {
        val r = Run(Night(Make(Glim.MOON), Jar.TUB, 1, par = 10), 1)
        repeat(9) { r.pile.add(Stuff.GLASS, if (it % 2 == 0) Glim.CAT else Glim.OWL, if (it % 2 == 0) -2.6f else 2.4f, 2.5f + it * 2.4f)!!.frosted = true }
        r.wait(3.5f); assertTrue("${r.danger}", r.danger > 0f && !r.over)
        assertTrue(r.blow()); assertFalse(r.blow()); r.step(); assertEquals(0f, r.danger, 0f)
        r.wait(8f); assertTrue(r.over); assertFalse(r.won); assertEquals(0, r.stars); assertFalse(r.blow())
    }

    @Test fun `melting fills a breath`() {
        val r = Run(empty, 1); assertEquals(1, r.breaths)
        repeat(12) { r.pile.add(Stuff.GLASS, Glim.SPARK, -4f, 1f); r.pile.add(Stuff.GLASS, Glim.SPARK, -4f, 2f); r.wait(1f); r.pile.pieces.forEach { it.live = false } }
        assertEquals(2, r.breaths)
    }

    @Test fun `the goal ends the night with its stars`() {
        val r = Run(Night(Make(Glim.FIREFLY), Jar.TUB, 1, par = 2, streak = 2), 1); r.dropAt(0f); assertFalse(r.over); r.dropAt(0f)
        assertTrue(r.won); assertEquals(3, r.stars)
    }

    @Test fun `the same seed plays the same night`() {
        val a = Bot(Run(Night.ALL[11], 5), 1).play(40f); val b = Bot(Run(Night.ALL[11], 5), 1).play(40f)
        assertEquals(a.score, b.score); assertEquals(a.drops, b.drops)
    }
}
