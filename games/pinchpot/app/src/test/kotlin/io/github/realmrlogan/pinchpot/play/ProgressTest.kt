package io.github.realmrlogan.pinchpot.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class Memory : ProgressStore { val kept = HashMap<String, Int>(); override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } }
    private val memory = Memory(); private val progress = Progress(memory)
    private fun won(level: Int, hard: Boolean = false) = Bot(Run(Level.ALL[level], 5, hard = hard)).play().also { assertTrue(it.won) }

    @Test fun `a win opens the next level and is paid once`() {
        assertTrue(progress.open(Level.ALL[0])); assertFalse(progress.open(Level.ALL[1]))
        val r = won(0); progress.keep(r); assertTrue(progress.open(Level.ALL[1])); assertEquals(1, progress.furthest().index)
        val beaten = progress.beaten(FoeKind.CRUMB); assertTrue(beaten > 0); progress.keep(r); assertEquals(beaten, progress.beaten(FoeKind.CRUMB)); assertTrue(progress.made(Kind.DOLLOP))
    }

    @Test fun `stars add up over tries, and win tools`() {
        memory.set("stars0", 3); memory.set("stars1", 7); assertEquals(5, progress.allStars); assertFalse(progress.owns(Tool.WARM))
        progress.tool = Tool.WARM; assertEquals(Tool.HANDS, progress.tool)
        val r = won(0); assertEquals(listOf(Tool.WARM), progress.keep(r)); progress.tool = Tool.WARM; assertEquals(Tool.WARM, progress.tool)
        assertTrue("every tool can be won in the first firing", Tool.entries.last().stars < Level.ALL.size * 3)
    }

    @Test fun `losing makes the next try kinder, until it's won`() {
        val l = Level.ALL[20]; val r = Run(l, 1); r.lose(); progress.keep(r); progress.keep(r); assertEquals(1, progress.tries(l)); assertTrue(Run(l, 1, tries = 1).clay > Run(l, 1).clay)
        progress.keep(won(0)); assertEquals(0, progress.tries(Level.ALL[0]))
    }

    @Test fun `twice fired opens at the end and keeps its own stars`() {
        assertFalse(progress.hardOpen); for (i in 0..39) memory.set("stars$i", 1); assertTrue(progress.hardOpen)
        assertTrue(progress.open(Level.ALL[0], true)); assertFalse(progress.open(Level.ALL[1], true)); progress.keep(won(0, hard = true)); assertTrue(progress.open(Level.ALL[1], true)); assertEquals(1, progress.starCount(Level.ALL[0]))
    }

    /** Older versions saved by these names and places in the list: only ever add at the end. */
    @Test fun `what is saved keeps its place`() {
        assertEquals("FLICK DOLLOP SLAB MARBLE TRIPLET HONEYPOT CASTLE BOULDER POPPER THUMPER GLOOP CUDDLE LANTERN PUFF", Kind.entries.take(14).joinToString(" "))
        assertEquals("CRUMB THIMBLE SCUTTLE BUTTON SPRING BRICK TWOLUMP FLUTTER DRUMMER", FoeKind.entries.take(9).joinToString(" "))
        assertEquals("HANDS WARM SPONGE GLAZE MALLET PADDLE PINS", Tool.entries.take(7).joinToString(" "))
    }
}
