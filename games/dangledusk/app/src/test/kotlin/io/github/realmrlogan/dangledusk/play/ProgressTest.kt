package io.github.realmrlogan.dangledusk.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class Memory : ProgressStore { val kept = HashMap<String, Int>(); override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } }
    private fun won(i: Int, helped: Boolean = false) = Level.ALL[i].let { l -> Stage(l).also { s -> s.helped = helped; var k = 0; while (!s.over) { while (k < l.how.size && l.how[k].at <= s.time) s.touch(l.how[k++]); s.step() } } }
    private fun lost(i: Int) = Stage(Level.ALL[i]).also { s -> while (!s.over) { for (t in s.threads.indices) s.cut(t); s.step() } }

    @Test fun `a scene opens the next, and pays once`() {
        val p = Progress(Memory()); assertFalse(p.open(Level.ALL[1])); val s = won(0); p.keep(s); assertTrue(p.open(Level.ALL[1])); assertEquals(1, p.furthest.index); assertEquals(5, p.stars(Level.ALL[0]) and 5); val n = p.allStars; p.keep(s); assertEquals(n, p.allStars)
    }
    @Test fun `one hard scene can be left for later, but not a boss`() { val m = Memory(); val p = Progress(m); m.set("stars0", 1); assertTrue(p.open(Level.ALL[1])); assertTrue(p.open(Level.ALL[2])); assertFalse(p.open(Level.ALL[3])); m.set("stars10", 0); m.set("stars9", 1); assertFalse(p.open(Level.ALL[11])); m.set("stars10", 1); assertFalse(p.open(Level.ALL[12])) }
    @Test fun `being shown how is worth one star`() { val p = Progress(Memory()); p.keep(won(0, helped = true)); assertEquals(1, p.stars(Level.ALL[0])); p.keep(won(0)); assertTrue(p.stars(Level.ALL[0]) and 4 != 0) }
    @Test fun `lost tries count until it's done`() { val p = Progress(Memory()); repeat(3) { p.keep(lost(10)) }; assertEquals(3, p.tries(Level.ALL[10])); p.keep(won(10)); assertEquals(0, p.tries(Level.ALL[10])) }
    @Test fun `stars win friends`() { val m = Memory(); val p = Progress(m); for (i in 1..3) m.set("stars$i", 7); assertEquals(9, p.allStars); assertFalse(p.owns(Friend.FOX)); p.friend = Friend.FOX; assertEquals(Friend.DRAGON, p.friend); assertEquals(listOf(Friend.FOX), p.keep(won(0))); p.friend = Friend.FOX; assertEquals(Friend.FOX, p.friend); assertTrue(Friend.entries.all { it.stars <= 3 * Level.ALL.size }) }
    @Test fun `nonsense in the store is not a crash`() { val m = Memory(); m.kept["friend"] = 99; m.kept["stars0"] = -1; m.kept["tries0"] = -5; val p = Progress(m); assertEquals(Friend.DRAGON, p.friend); assertEquals(3, p.allStars); Stage(Level.ALL[11], easier = p.tries(Level.ALL[0])) }
}
