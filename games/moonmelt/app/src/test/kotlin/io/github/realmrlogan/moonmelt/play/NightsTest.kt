package io.github.realmrlogan.moonmelt.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bots play every night many times over. If a change makes a night unfair, or a star out of reach, this says which. */
class NightsTest {
    @Test fun `every night can be won, with every star`() {
        assertEquals(Place.entries.size * PER_PLACE, Night.ALL.size)
        val wrong = Night.ALL.parallelStream().map { n ->
            val runs = (1..12).map { Bot(Run(n, it * 131), it).play() }
            println("%-9s won %2d of 12, stars %s, drops %s for %d".format(n.title, runs.count { it.won }, (0..2).map { b -> runs.count { it.stars shr b and 1 == 1 } }, runs.filter { it.won }.map { it.drops }.sorted(), n.par))
            buildList {
                if (runs.count { it.won } < (if (n.place == Place.HARBOUR) 5 else 8)) add("${n.title} is won only ${runs.count { it.won }} times of 12")
                for (b in 1..2) if (runs.none { it.stars shr b and 1 == 1 }) add("${n.title}: nobody won star ${b + 1}")
            }
        }.toList().flatten()
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** A child who drops half of it just anywhere, and keeps trying. */
    @Test fun `a careless player gets through in the end`() {
        val stuck = Night.ALL.parallelStream().filter { n -> (0..7).none { t -> Bot(Run(n, 7 + t * 31, t), t, slips = 0.5f).play().won } }.toList()
        assertTrue("stuck on ${stuck.map { it.title }}", stuck.isEmpty())
    }

    @Test fun `the Long Night is long, but ends`() {
        val runs = (1..6).toList().parallelStream().map { Bot(Run(Night.LONG, it * 17), it).play(1500f) }.toList()
        println("Long Night: ${runs.map { "${it.score} in ${it.drops} drops, ${it.biggest}" }}")
        assertTrue(runs.all { it.over && !it.won }); assertTrue(runs.map { it.drops }.average() > 70)
    }
}
