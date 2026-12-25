package io.github.realmrlogan.wigglewatt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>()
    private val store = object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } }
    private val p = Progress(store)
    private fun open() = Level.ALL.filter(p::open).map { it.number }

    @Test fun `one round can be left for later, but not a boss`() {
        assertEquals(listOf(1), open()); kept["stars0"] = 1; assertEquals(listOf(1, 2, 3), open()); kept["stars2"] = 1; assertEquals(listOf(1, 2, 3, 4, 5), open()); assertEquals(2, p.furthest.number)
        for (i in 0..7) kept["stars$i"] = 1; assertEquals(9, open().last()); assertFalse(p.endlessOpen)
        kept["stars8"] = 1; assertTrue(p.endlessOpen); assertEquals(11, open().last())
    }

    @Test fun `the rush hour opens after the last boss`() {
        for (i in 0..52) kept["stars$i"] = 7; assertFalse(p.open(Level.RUSH[0])); kept["stars53"] = 1; assertTrue(p.open(Level.RUSH[0])); assertFalse(p.open(Level.RUSH[1])); assertTrue(p.furthest.rush)
        for (i in 54..107) kept["stars$i"] = 1; assertEquals(54, p.furthest.number)
    }

    @Test fun `a round is paid once, and lost goes are counted`() {
        val a = Arena(Level.ALL[0], 3); Autopilot(a, 1f).play(); assertEquals(Phase.WON, a.phase); p.keep(a); val got = p.stars(a.level); assertTrue(got and 1 == 1)
        kept["stars0"] = 0; p.keep(a); assertEquals(0, p.stars(a.level))
        val b = Arena(Level.ALL[4], 3); b.player.insulated = 0f; var n = 0; while (b.phase == Phase.PLAYING && n++ < 20000) { val o = b.wigglers[1]; if (b.player.alive && o.alive && o.points > 12) { b.player.insulated = 0f; b.player.x = o.nx[o.slot(10)]; b.player.y = o.ny[o.slot(10)] }; b.step(); b.events.clear() }
        p.keep(b); assertEquals(1, p.tries(b.level)); assertEquals(0, p.stars(b.level))
    }

    @Test fun `every wiggler can be won`() {
        assertEquals(Skin.WATT, p.skin); p.skin = Skin.entries.last(); assertEquals("not before it's won", Skin.WATT, p.skin)
        assertEquals(Skin.entries.map { it.stars }.sorted(), Skin.entries.map { it.stars }); assertTrue(Skin.entries.last().stars <= (54 + 54) * 3)
        for (i in 0..107) kept["stars$i"] = 7; assertTrue(Skin.entries.all(p::owns)); p.skin = Skin.entries.last(); assertEquals(Skin.entries.last(), p.skin)
    }
}
