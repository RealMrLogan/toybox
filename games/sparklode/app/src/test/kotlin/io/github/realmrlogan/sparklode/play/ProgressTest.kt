package io.github.realmrlogan.sparklode.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } })
    private val eye = Eye()
    private fun win(l: Level): Run { var seed = 1; while (true) { val r = Run(l, seed++); while (!r.over && !r.won) { eye.look(r); r.swap(eye.from, eye.to); while (!r.ready && !r.won && !r.over) r.step(0.02f) }; if (r.won) return r } }

    @Test fun `a win is paid once, opens the next level and keeps the treasure`() {
        assertFalse(progress.open(Level.ALL[1]))
        progress.keep(win(Level.ALL[0])); assertTrue(progress.open(Level.ALL[1])); assertEquals(Level.ALL[1], progress.furthest)
        val r = win(Level.ALL[1]); progress.keep(r); val was = HashMap(kept); progress.keep(r); r.rush(); progress.keep(r); assertEquals(was, kept)
        assertTrue(progress.has(Treasure.LANTERN)); assertEquals(1, progress.treasures)
    }

    @Test fun `leaving half way isn't a lost try`() { val r = Run(Level.ALL[3], 1); progress.keep(r); assertEquals(0, progress.tries(Level.ALL[3])); assertFalse(r.paid) }

    @Test fun `stars win cuts, and only those can be chosen`() {
        for (i in 0 until 8) kept["stars$i"] = 7
        kept.remove("stars7"); progress.cut = Cut.SEAGLASS; assertEquals(Cut.BRILLIANT, progress.cut)
        val r = win(Level.ALL[7]); val won = progress.keep(r); if (r.stars == 7) assertEquals(listOf(Cut.SEAGLASS), won)
        kept["stars7"] = 7; progress.cut = Cut.SEAGLASS; assertEquals(Cut.SEAGLASS, progress.cut); assertTrue(progress.open(Level.DEEP))
    }

    @Test fun `every cut can be won`() = assertTrue(Cut.entries.all { it.stars <= Level.ALL.size * 3 })

    @Test fun `what can't be read is not earned yet`() { kept["cut"] = 99; kept["stars0"] = -1; assertEquals(Cut.BRILLIANT, progress.cut); assertEquals(7, progress.stars(Level.ALL[0])) }
}
