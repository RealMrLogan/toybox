package io.github.realmrlogan.skiddlefrost.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val kept = HashMap<String, Int>(); private val words = HashMap<String, String>()
    private val progress = Progress(object : ProgressStore { override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value }; override fun text(name: String) = words[name].orEmpty(); override fun text(name: String, value: String) { words[name] = value } })
    private fun won(l: Level) = Run(l).also { lay(it, l.way); ridden(it) }

    @Test fun `a new player has three windows, one hat and one sled`() {
        assertEquals(listOf(0, 1, 2), Level.ALL.filter(progress::open).map { it.index }); assertEquals(Level.ALL[0], progress.furthest); assertFalse(progress.endlessOpen)
        assertEquals(listOf(Hat.BERRY), Hat.entries.filter(progress::owns)); assertEquals(listOf(Ride.SPOON), Ride.entries.filter(progress::owns))
    }

    @Test fun `a win opens more and gives a hat, once`() {
        val run = won(Level.ALL[0]); assertEquals(listOf(Hat.FIR), progress.keep(run).hats); assertTrue(progress.keep(run).hats.isEmpty()); assertTrue(progress.open(Level.ALL[3])); assertFalse(progress.open(Level.ALL[4])); assertEquals(Level.ALL[1], progress.furthest); assertEquals(3, progress.allStars)
    }

    @Test fun `stars add up over rides, and are never lost`() { kept["stars0"] = 4; progress.keep(Run(Level.ALL[0]).also(::ridden)); assertEquals(4, progress.stars(Level.ALL[0])); progress.keep(won(Level.ALL[0])); assertEquals(7, progress.stars(Level.ALL[0])) }

    @Test fun `a window that's too hard can be skipped`() { val l = Level.ALL[20]; repeat(SKIP_AFTER) { assertFalse(progress.open(Level.ALL[21])); progress.missed(l) }; assertTrue(progress.open(Level.ALL[21])) }

    @Test fun `misses are counted till a window is won`() { val l = Level.ALL[1]; progress.missed(l); progress.missed(l); assertEquals(2, progress.misses(l)); progress.keep(won(l)); assertEquals(0, progress.misses(l)) }

    @Test fun `a player's own windows win nothing, and are kept`() { val r = Run(Level.FREE); r.things += Thing(ThingKind.MUG, r.startX + 1, r.startY); ridden(r); assertTrue(r.won); progress.keep(r); assertEquals(0, progress.allStars); progress.own(3, "x"); progress.ownPlace(3, Place.DOME); assertEquals("x", progress.own(3)); assertEquals(Place.DOME, progress.ownPlace(3)); assertEquals("", progress.own(2)) }

    @Test fun `only the last window's lines are kept`() { progress.lines(Level.ALL[4], "a"); assertEquals("a", progress.lines(Level.ALL[4])); assertEquals("", progress.lines(Level.ALL[0])); progress.lines(Level.ALL[0], "b"); assertEquals("", progress.lines(Level.ALL[4])) }

    @Test fun `everything can be won, and something unreadable is not earned yet`() {
        assertTrue(Hat.entries.all { it.stars <= 3 * Level.ALL.size }); assertTrue(Ride.entries.all { it.stars <= 3 * Level.ALL.size })
        progress.hat = Hat.GOLD; assertEquals(Hat.BERRY, progress.hat); for (l in Level.ALL) kept["stars${l.index}"] = 7; progress.hat = Hat.GOLD; progress.ride = Ride.CROWN; assertEquals(Hat.GOLD, progress.hat); assertEquals(Ride.CROWN, progress.ride)
        kept["hat"] = 99; kept["ride"] = -4; assertEquals(Hat.BERRY, progress.hat); assertEquals(Ride.SPOON, progress.ride); kept["stars3"] = -8; assertEquals(0, progress.stars(Level.ALL[3])); assertEquals(Level.ALL.last().index, Level.ALL.last().let { kept["stars3"] = 7; progress.furthest.index })
        assertTrue(progress.far(12)); assertFalse(progress.far(12)); assertEquals(12, progress.best)
    }
}
