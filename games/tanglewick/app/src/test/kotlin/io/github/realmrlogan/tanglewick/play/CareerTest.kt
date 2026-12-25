package io.github.realmrlogan.tanglewick.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapStore : Store { val m = HashMap<String, String>(); override fun get(key: String) = m[key]; override fun put(key: String, value: String) { m[key] = value } }

/** Two scripted players finish the whole game: a sharp one, who shouldn't find it a pushover, and a child, who shouldn't get stuck. */
class CareerTest {
    private class World8 { val runs = IntArray(8); val lost = IntArray(8); var hours = 0f; var streak = 0; var coins = 0 }

    private fun career(child: Boolean): World8 {
        val out = World8(); val p = Progress(MapStore())
        for (w in World.entries) {
            assertTrue(p.open(w)); val k = w.ordinal
            while (p.percent(w) < 100) {
                val seed = out.runs[k] * 31 + 1
                val r = (if (child) Bot.child(seed) else Bot.sharp(seed)).play(Run(p.next(w), p.satchel, heartsAfter(p.losses(w))))
                out.runs[k]++; if (!r.cleared) out.lost[k]++; out.hours += (r.time + 8) / 3600; out.coins += r.coins; p.finish(r); out.streak = maxOf(out.streak, p.losses(w))
                assertTrue("${w.title} is a grind", out.runs[k] < 200)
            }
            println("${if (child) "child" else "sharp"}: ${w.title} took ${out.runs[k]} runs, ${out.lost[k]} lost")
        }
        println("${out.hours} hours at a bot's pace, never more than ${out.streak} losses in a row")
        assertEquals(100, p.total); assertTrue(p.wildOpen); assertTrue(World.entries.all { p.owns(Wardrobe.prize(it)!!) })
        return out
    }

    @Test fun `a sharp player is stretched by the end`() {
        val c = career(child = false)
        assertTrue("the first world welcomes", c.lost[0] <= 3); assertTrue("the last one fights back", c.lost[7] >= 25)
        assertTrue("it lasts", c.hours > 3); assertTrue("nothing needs luck", c.streak <= 12)
        assertTrue("there is still plenty to save for", c.coins < Wardrobe.all.sumOf { maxOf(0, it.price) })
    }

    @Test fun `a child gets through all of it`() { val c = career(child = true); assertTrue("the first world is kind", c.lost[0] <= 8); assertTrue("never stuck for long", c.streak <= 20) }
}

class ProgressTest {
    private val store = MapStore(); private val p get() = Progress(store)
    private fun win(w: World, chest: Boolean = false) = Run(p.next(w)).also { r ->
        if (chest) { r.wick.put(r.maze.chest - r.maze.step[way(r, r.maze.chest)]); step(r, way(r, r.maze.chest, from = r.wick.tile)) }
        r.maze.runes.indices.forEach { reach(r, r.maze.runes[it]) }; reach(r, r.maze.gate); assertTrue(r.cleared)
    }
    private fun way(r: Run, to: Int, from: Int = -1) = (0..3).first { val n = to - r.maze.step[it]; r.maze.open[n] && r.canStand(n) && (from < 0 || n == from) }
    private fun step(r: Run, d: Int) { r.orcs.clear(); r.steer(d); repeat(40) { if (!r.over) r.step(1f / 60) } }
    private fun reach(r: Run, i: Int) { val d = way(r, i); r.steer(-1); r.wick.put(i - r.maze.step[d]); step(r, d) }

    @Test fun `each maze adds a little and the warden finishes the world`() {
        val w = World.GREENHOLLOW; val a = p.finish(win(w)); assertEquals(0, a.before); assertEquals(STEP_CLEAR, a.after); assertEquals(STEP_CLEAR, p.percent(w))
        assertEquals(STEP_CLEAR + STEP_CLEAR + STEP_CHEST, p.finish(win(w, chest = true)).after)
        assertFalse(p.open(World.AMBER_DUNES)); store.put("percent_GREENHOLLOW", "${OPENS_AT - 1}"); assertEquals(World.AMBER_DUNES, p.finish(win(w)).opened)
        store.put("percent_GREENHOLLOW", "94"); assertEquals(WARDEN_AT, p.finish(win(w)).after); assertTrue(p.next(w).warden)
        val end = p.finish(win(w)); assertEquals(100, end.after); assertNotNull(end.prize); assertTrue(end.wildOpened); assertTrue(p.owns(end.prize!!)); assertEquals(World.AMBER_DUNES, p.world)
        assertNull(p.finish(win(w)).prize); assertEquals(100, p.percent(w))
    }

    @Test fun `losing keeps the coins, gives the same maze again and helps in time`() {
        val w = World.GREENHOLLOW; val first = p.next(w); val r = Run(first); r.satchel[0] = 3; r.steer(0); val coins = r.coins
        p.finish(r); assertEquals(coins, p.coins); assertEquals(0, p.percent(w)); assertEquals("nothing gained by losing", 0, p.satchel[0]); assertEquals(first.seed, p.next(w).seed)
        repeat(3) { p.finish(Run(p.next(w))) }; assertTrue(p.next(w).help > 0); assertTrue(heartsAfter(p.losses(w)) > HEARTS); repeat(2) { p.finish(Run(p.next(w))) }; assertTrue(first.seed != p.next(w).seed)
    }

    @Test fun `things to wear are bought once, and prizes can't be`() {
        val hat = Wardrobe.of(Slot.HAT)[1]; assertFalse(p.buy(hat)); assertFalse(p.wear(hat)); store.put("coins", "${hat.price + 5}")
        assertTrue(p.buy(hat)); assertEquals(5, p.coins); assertTrue(p.wears(hat)); assertFalse(p.buy(hat)); assertTrue(p.wear(Wardrobe.of(Slot.HAT)[0]))
        store.put("coins", "99999"); assertFalse(p.buy(Wardrobe.prize(World.GREENHOLLOW)!!))
    }

    @Test fun `nonsense in the save counts as nothing`() {
        for (k in listOf("coins", "world", "percent_GREENHOLLOW", "special_PIE", "worn_HAT", "owned")) store.put(k, "??"); val q = p
        assertEquals(0, q.coins); assertEquals(World.GREENHOLLOW, q.world); assertEquals(0, q.satchel.sum()); assertEquals("none", q.worn(Slot.HAT).id)
    }

    @Test fun `the wardrobe is in order`() {
        assertEquals(Wardrobe.all.size, Wardrobe.all.map { it.key }.toSet().size); assertTrue(Wardrobe.all.size >= 120); assertTrue(World.entries.all { Wardrobe.prize(it) != null })
        for (s in Slot.entries) { val prices = Wardrobe.of(s).map { it.price }.filter { it >= 0 }; assertEquals(0, prices[0]); assertEquals(prices.sorted(), prices) }
    }

    @Test fun `the Everwild only gets harder`() { for (d in 2..40) assertTrue(wildLevel(9, d, 8).hard > wildLevel(9, d - 1, 8).hard); assertTrue(makeMaze(wildLevel(9, 200, 8)).size < 1200) }
}
