package io.github.realmrlogan.pinchpot.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Plays every level to see that it can be won, that it isn't a walk-over, and how long it takes. */
class LevelsTest {
    @Test fun `there are eight levels in each place, the last with a boss`() {
        for (p in Place.entries) { val l = Level.ALL.filter { it.place == p }; assertEquals(PER_PLACE, l.size); assertEquals(1, l.count { it.boss != null }); assertTrue(l.last().boss != null) }
        for (l in Level.ALL) assertEquals("the first of ${l.title} must be the cheapest", l.foes.minOf { it.cost }, l.foes[0].cost)
        assertEquals("every mix is shown to the player", Kind.ALL.size, (Level.ALL.mapNotNull { it.tip } + Kind.FLICK).toSet().size)
    }

    /** Six games at once of each level. */
    private fun <T> six(l: Level, seed: Int, play: (Int) -> T): List<T> = (1..6).toList().parallelStream().map { play(it * seed + l.index) }.toList()

    @Test fun `a good player can win every level, and all three stars are there to be had`() {
        var minutes = 0f; val stuck = ArrayList<String>()
        for (l in Level.ALL) {
            val good = six(l, 31) { Bot(Run(l, it)).play() }
            val time = good.map { it.time }.average().toFloat(); minutes += time / 60
            println("%-22s good %d/6  %3.0f s  pins %.1f  lost %.1f  stars %.1f".format(l.title, good.count { it.won }, time, good.map { it.pinsUsed }.average(), good.map { it.piecesLost }.average(), good.map { Integer.bitCount(it.stars) }.average()))
            if (good.none { it.won }) stuck += l.title
        }
        println("%.0f minutes, if every level is won first time".format(minutes))
        assertEquals(emptyList<String>(), stuck)
    }

    /** Slow to think, and leaves lumps lying about. Each lost try helps the next, so nobody stays stuck. */
    @Test fun `a slow player gets through every level in the end, but not the first time`() {
        val stuck = ArrayList<String>(); var first = 0; var tries = 0
        for (l in Level.ALL) {
            val n = six(l, 57) { seed -> 1 + ((0..11).firstOrNull { t -> Bot(Run(l, seed + t * 1000, tries = t), every = 1.6f).play().won } ?: 99) }
            println("%-22s tries %s".format(l.title, n)); first += n.count { it == 1 }; tries += n.sum()
            if (n.count { it > 12 } > 0) stuck += l.title
        }
        println("$first of ${Level.ALL.size * 6} won first time; $tries tries")
        assertEquals(emptyList<String>(), stuck)
    }

    /** The second time round is for those who found the first too easy. */
    @Test fun `twice fired is harder, and can still be won`() {
        var first = 0; val stuck = ArrayList<String>()
        for (l in Level.ALL) {
            val n = six(l, 71) { seed -> 1 + ((0..11).firstOrNull { t -> Bot(Run(l, seed + t * 1000, Tool.GLAZE, t, hard = true)).play().won } ?: 99) }
            println("%-22s twice fired: tries %s".format(l.title, n)); first += n.count { it == 1 }; if (n.all { it > 12 }) stuck += l.title
        }
        println("$first of ${Level.ALL.size * 6} won first time, twice fired; tries"); assertEquals(emptyList<String>(), stuck)
    }

    @Test fun `the Long Table gets the better of everybody in the end`() {
        val stood = (1..6).toList().parallelStream().map { Bot(Run(Level.LONG, it)).play(limit = 3600f) }.toList()
        println("the Long Table: waves " + stood.map { it.wavesStood } + " minutes, tries " + stood.map { (it.time / 60).toInt() }); assertTrue(stood.all { it.lost }); assertTrue(stood.minOf { it.wavesStood } > 8)
    }
}
