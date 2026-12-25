package io.github.realmrlogan.dabblewing.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bots run over every hill many times. If a change makes a level unfair, or a star out of reach, this says which. */
class LevelsTest {
    private fun tour(levels: List<Level>, least: Int, boss: Int, tries: Int = 0): List<String> = levels.parallelStream().map { l ->
        val runs = (1..8).map { Bot(Run(l, if (l === Level.ALL.last()) 3 else tries), it).play() } // the last boss is meant to take a few tries
        val s = "%-8s%s won %d of 8, stars %s, %.0f s, %s".format(l.title, if (l.moon) " moon" else "", runs.count { it.won }, (0..2).map { b -> runs.count { it.stars shr b and 1 == 1 } }, runs.map { it.time }.average(), if (l.boss != null) "boss hits left ${runs.map { it.boss?.hits }}" else "painted ${runs.map { it.percent }}, suns ${(0..2).map { b -> runs.count { it.suns shr b and 1 == 1 } }}, lost at ${runs.filter { !it.won }.map { it.x.toInt() }}")
        s to buildList {
            if (runs.count { it.won } < (if (l === Level.ALL.last()) 1 else if (l.boss != null) boss else least)) add("${l.title} is won only ${runs.count { it.won }} times of 8")
            if (l.boss == null) {
                val all = runs.fold(0) { a, it -> a or it.suns }; val more = if (all == 7 && runs.any { it.percent >= l.paint && it.won }) emptyList() else (9..70).map { Bot(Run(l, 8), it, lag = it % 10 * 0.03f, slips = it % 4 * 0.05f, seeks = true).play() }
                if (more.fold(all) { a, it -> a or it.suns } != 7) add("${l.title}: a sun is out of reach, got ${more.fold(all) { a, it -> a or it.suns }}")
                if ((runs + more).none { it.won && it.percent >= l.paint }) add("${l.title}: never painted enough")
            }
        }
    }.toList().also { l -> l.forEach { println(it.first) } }.flatMap { it.second }

    @Test fun `every hill can be won`() { assertEquals(Place.entries.size * PER_PLACE, Level.ALL.size); val wrong = tour(Level.ALL, 3, 2); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }
    /** By moonlight a few lost tries are part of it. */
    @Test fun `and by moonlight`() { val wrong = tour(Level.MOON, 2, 1, tries = 4); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }

    /** A child who is late and often does nothing, and keeps trying. */
    @Test fun `a slow player gets through in the end`() {
        for ((lag, slips) in listOf(0.2f to 0.1f, 0.4f to 0.25f)) {
            val took = Level.ALL.parallelStream().map { l -> l to (0..11).firstOrNull { t -> Bot(Run(l, t), 7 + t * 31, lag, slips).play().won } }.toList()
            println("Tries at $lag s late: ${took.map { it.second?.plus(1) }}")
            assertTrue("stuck on ${took.filter { it.second == null }.map { it.first.title }}", took.none { it.second == null })
        }
    }

    @Test fun `the Long Way is long, but ends`() {
        val runs = (1..8).toList().parallelStream().map { Bot(Run(Level.ENDLESS, 0, it * 17), it).play(3000f) }.toList()
        println("Long Way: ${runs.map { "${it.x.toInt()} in ${it.time.toInt()} s" }}")
        assertTrue(runs.all { it.over }); assertTrue(runs.map { it.x }.average() > 900)
    }
}
