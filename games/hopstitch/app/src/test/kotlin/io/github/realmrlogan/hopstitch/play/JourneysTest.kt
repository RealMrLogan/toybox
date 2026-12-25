package io.github.realmrlogan.hopstitch.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scripted player goes everywhere, so a change that makes a journey unfair fails here. */
class JourneysTest {
    @Test fun `every journey can be won with all its Knits and without a bump`() {
        val out = Journey.ALL.map { j ->
            val run = Run(j, j.seed)
            val home = Autopilot(run).play(240f)
            println("${j.title}: ${if (home) "home" else "stuck at ${run.purl.spot.row}"} in ${run.time.toInt()} s, ${run.lastRow} rows, ${run.tucked} Knits, ${run.bumps} bumps, ${run.buttons} buttons, ${run.rows.take(run.lastRow).groupingBy { it.ground }.eachCount()}")
            Triple(j.title, home && run.tucked == KNITS, run.bumps)
        }
        assertEquals(emptyList<Any>(), out.filter { !it.second || it.third > 0 })
    }

    @Test fun `each blanket shows what it brings before anything else`() {
        for (b in Blanket.entries.drop(1)) assertEquals(b.title, b.brings, Run(Journey(b, 0), Journey(b, 0).seed).rows[3].ground)
        for (j in Journey.ALL) {
            val known = Blanket.entries.take(j.blanket.ordinal + 1).map { it.brings } + listOf(Ground.GRASS, Ground.ROAD, Ground.NEST, Ground.HOME)
            assertTrue(j.title, Run(j, j.seed).rows.all { it.ground in known })
        }
    }

    @Test fun `the Long Blanket goes on and on for a careful player`() {
        val scores = (1..6).map { seed -> Run(null, seed).also { Autopilot(it).play(150f) { it.furthest > 150 } }.furthest }
        println("Long Blanket: $scores")
        assertTrue("$scores", scores.sorted()[2] > 60)
    }
}
