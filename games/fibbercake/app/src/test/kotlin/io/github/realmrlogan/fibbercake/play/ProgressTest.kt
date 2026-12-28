package io.github.realmrlogan.fibbercake.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } })
    private fun win(l: Level) = Chef().play(Stage(l.fresh(), OUTLINES[l.cake]))

    @Test fun `stars are paid once and never lost`() {
        val l = Level.ALL[0]; val s = win(l); progress.keep(s); assertEquals(3, progress.allStars); progress.keep(s); assertEquals(3, progress.allStars)
        progress.keep(Stage(l.fresh(), OUTLINES[l.cake]).apply { helped = true }.let(Chef()::play)); assertEquals(7, progress.stars(l))
    }

    @Test fun `one level that is too hard can wait`() {
        assertTrue(progress.open(Level.ALL[0])); assertFalse(progress.open(Level.ALL[1])); progress.keep(win(Level.ALL[0]))
        assertTrue(progress.open(Level.ALL[1]) && progress.open(Level.ALL[2])); assertFalse(progress.open(Level.ALL[3])); assertEquals(1, progress.furthest.index)
    }

    @Test fun `stars win fillings and knives`() {
        assertEquals(Filling.VICTORIA, progress.filling); progress.filling = Filling.GALAXY; assertEquals(Filling.VICTORIA, progress.filling)
        val won = progress.keep(win(Level.ALL[0])) + progress.keep(win(Level.ALL[1])); assertEquals(listOf(Filling.CHOCOLATE), won); progress.filling = Filling.CHOCOLATE; assertEquals(Filling.CHOCOLATE, progress.filling)
        val most = World.entries.size * PER_WORLD * 3; assertTrue((Filling.entries.map { it.stars } + Knife.entries.map { it.stars }).all { it <= most * 3 / 4 })
    }

    @Test fun `what is saved can be anything`() { kept["filling"] = 99; kept["knife"] = -3; assertEquals(Filling.VICTORIA, progress.filling); assertEquals(Knife.CAKE, progress.knife) }
}
