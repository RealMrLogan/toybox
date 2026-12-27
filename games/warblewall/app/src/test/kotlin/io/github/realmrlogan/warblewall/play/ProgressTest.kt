package io.github.realmrlogan.warblewall.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapStore(val map: HashMap<String, Int> = HashMap()) : ProgressStore { override fun get(name: String) = map[name] ?: 0; override fun set(name: String, value: Int) { map[name] = value } }

class ProgressTest {
    private val store = MapStore(); private val p = Progress(store)
    private fun win(i: Int, encore: Boolean = false) = finish(Run(Song.ALL[i], encore, Charts.of(Song.ALL[i], encore)), Bot())

    @Test fun `a song wakes its bird and opens the next ones`() {
        assertTrue(p.open(Song.ALL[0])); assertFalse(p.open(Song.ALL[1])); assertFalse(p.awake(Bird.WREN))
        val r = win(0); assertTrue(p.keep(r).isEmpty()); assertTrue(p.awake(Bird.WREN)); assertEquals(3, p.allStars)
        assertTrue(p.open(Song.ALL[1]) && p.open(Song.ALL[2])); assertFalse(p.open(Song.ALL[3])); assertEquals(Song.ALL[1], p.furthest)
        p.keep(r); assertEquals("paid once", 3, p.allStars)
        assertEquals(listOf(Glaze.LEMON), p.keep(win(1)))
    }

    @Test fun `a worse go takes no stars away, and a lost one makes the next easier`() {
        store.set("stars0", 7); val r = Run(Song.ALL[0], false, Charts.of(Song.ALL[0])); r.touch(r.chart.rows[0].lane + .5f)
        while (!r.over) { r.step(FRAME); if (r.state == State.WAITING) r.touch(r.chart.rows[r.next].lane + .5f) }
        p.keep(r); assertEquals(7, p.stars(Song.ALL[0])); assertEquals(1, p.tries(Song.ALL[0]))
    }

    @Test fun `later things open when they should`() {
        for (i in 0..3) store.set("stars$i", 1); assertFalse(p.longOpen); store.set("stars4", 1); assertTrue(p.longOpen); assertFalse(p.encoreOpen)
        for (s in Song.ALL) store.set("stars${s.index}", 7); assertTrue(p.encoreOpen); p.keep(win(0, true)); assertEquals(93, p.allStars)
        assertTrue(Glaze.entries.last().stars <= 180)
    }

    @Test fun `nonsense in the store does no harm`() { store.set("glaze", 99); assertEquals(Glaze.COBALT, p.glaze); store.set("glaze", 9); assertEquals("not won yet", Glaze.COBALT, p.glaze); store.set("stars3", 255); assertEquals(3, p.starCount(Song.ALL[3])) }

    @Test fun `the names of what is saved stay the same`() {
        p.keep(win(0)); p.glaze = Glaze.COBALT; p.muted = true; p.noMusic = true; p.show(Hall.MARKET); p.keep(win(0, true))
        assertEquals(setOf("stars0", "triesstars0", "glaze", "muted", "noMusic", "shown", "encore0", "triesencore0"), store.map.keys.toSet())
    }
}
