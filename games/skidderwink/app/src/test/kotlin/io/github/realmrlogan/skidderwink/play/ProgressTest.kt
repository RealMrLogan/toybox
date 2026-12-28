package io.github.realmrlogan.skidderwink.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val saved = HashMap<String, Int>()
    private val p = Progress(object : ProgressStore {
        override fun get(name: String) = saved[name] ?: 0
        override fun set(name: String, value: Int) { saved[name] = value }
    })

    @Test fun `stars, crowns and best times only ever get better`() {
        val e = Event.ALL[0]
        p.keep(e, 3, 2, 40f).run { assertEquals(1, stars); assertEquals(1, more); assertTrue(best); assertFalse(crown) }
        p.keep(e, 1, 0, 30.5f).run { assertEquals(3, stars); assertEquals(2, more); assertTrue(best); assertTrue(crown) }
        p.keep(e, 4, 1, 50f).run { assertEquals(1, stars); assertEquals(0, more); assertFalse(best) }
        assertEquals(3, p.stars(e)); assertTrue(p.crown(e)); assertEquals(3050, p.best(e))
    }

    @Test fun `the next race opens after any finish`() {
        assertEquals(0, p.furthest.index)
        for (i in 0 until 5) { assertFalse(p.open(Event.ALL[i + 1])); p.keep(Event.ALL[i], 4, 9, 60f); assertTrue(p.open(Event.ALL[i + 1])) }
        assertEquals("coming last five times is enough for breakfast", Place.BREAKFAST, p.furthest.place)
    }

    @Test fun `a new place waits for its stars, and there are always enough to be had`() {
        for (i in 0 until 10) p.keep(Event.ALL[i], 4, 0, 60f)
        assertEquals(4, p.short(Place.RAILWAY)); assertFalse(p.open(Event.ALL[10]))
        assertNull(p.keep(Event.ALL[0], 1, 0, 60f).opened)
        assertEquals(Place.RAILWAY, p.keep(Event.ALL[1], 1, 0, 60f).opened)
        assertTrue(p.open(Event.ALL[10]))
        for (q in Place.entries) assertTrue("second place in every race opens ${q.title}", q.needs <= 2 * q.first)
        for (b in Body.entries) assertTrue(b.stars <= MOST_STARS * Event.ALL.size)
    }

    @Test fun `cars open with stars, and a locked one can't be driven`() {
        assertEquals(Ride(Body.BEAN, Coat.CHERRY), p.ride(0)); assertEquals(Ride(Body.BUG, Coat.SKY), p.ride(1))
        p.choose(0, Ride(Body.TRUCK, Coat.MINT)); assertEquals(Ride(Body.BEAN, Coat.MINT), p.ride(0))
        p.keep(Event.ALL[0], 1, 0, 60f); assertEquals(Body.TRUCK, p.keep(Event.ALL[1], 1, 0, 60f).car)
        assertEquals(Ride(Body.TRUCK, Coat.MINT), p.ride(0))
    }

    @Test fun `no two cars in a race look the same`() {
        for (c in Coat.entries) {
            p.choose(0, Ride(Body.BEAN, c)); p.choose(1, Ride(Body.BEAN, c))
            for (people in 1..2) for (seed in 0 until 40) {
                val mine = p.rides(people); val all = mine + rivals(mine, seed)
                assertEquals(all.size, all.map { it.coat }.toSet().size)
                assertEquals(3, all.drop(people).map { it.body }.toSet().size)
            }
            assertNotEquals(p.rides(2)[0].coat, p.rides(2)[1].coat)
        }
    }

    @Test fun `what is saved keeps its place`() {
        assertEquals("BEAN BUG TRUCK DUCK SHOE BANANA CHEESE BUS TUB ROCKET", Body.entries.joinToString(" "))
        assertEquals("CHERRY SKY LIME SUNNY GRAPE MINT BUBBLEGUM MIDNIGHT", Coat.entries.joinToString(" "))
        assertEquals("RUG BREAKFAST RAILWAY GARDEN BEDTIME BASKET", Place.entries.joinToString(" "))
        assertEquals(30, Event.ALL.size)
    }
}
