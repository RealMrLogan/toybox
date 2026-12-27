package io.github.realmrlogan.warblewall.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scripted players on every song, so that each can be done, and gets harder at a steady pace. */
class PlayTest {
    @Test fun `a perfect player gets every star`() {
        for (s in Song.ALL) for (encore in listOf(false, true)) { val r = finish(Run(s, encore, Charts.of(s, encore)), Bot()); assertEquals("${s.title} $encore: ${r.state} at ${r.next}/${r.chart.rows.size}, slips ${r.slips}, gold ${r.share}", 7, r.stars) }
    }

    @Test fun `a clumsy player gets through everything in a few tries`() {
        for (s in Song.ALL) {
            var tries = 0; var sum = 0
            for (seed in 0 until 8) { var t = 0; while (!finish(Run(s, false, Charts.of(s), t), Bot(.34f, .2f, .012f, seed * 100 + t)).won) { t++; assertTrue("${s.title} is too hard", t < 9) }; sum += t; tries = maxOf(tries, t) }
            val c = Charts.of(s); val long = finish(Run(s, false, c), Bot()).clock
            println("%2d %-24s %3.0f s %3d tiles %.1f a second, tall %.2f, lost %.1f (%d)".format(s.index + 1, s.title, long, c.rows.size, c.rows.size / long, c.tall, sum / 8f, tries))
            assertTrue("${s.title} lasts $long s", long in 35f..115f)
        }
    }

    @Test fun `a middling player often gets the gold star but not always`() {
        var gold = 0; var clean = 0; for (s in Song.ALL) { val r = finish(Run(s, false, Charts.of(s)), Bot(.30f, .12f, .003f, s.index)); if (r.stars and 4 != 0) gold++; if (r.stars and 2 != 0) clean++ }
        println("gold $gold, clean $clean of ${Song.ALL.size}"); assertTrue(gold in 10..30)
    }

    @Test fun `the Long Song beats everybody in the end`() {
        for ((name, bot) in listOf("clumsy" to Bot(.3f, .2f, .01f), "good" to Bot(.16f, .16f, .002f))) { val r = finish(Run(null, false, Charts.long(Song.ALL, 3)), bot, 1500); println("long $name: ${r.played} tiles in ${r.clock} s"); assertTrue(r.over) }
    }
}
