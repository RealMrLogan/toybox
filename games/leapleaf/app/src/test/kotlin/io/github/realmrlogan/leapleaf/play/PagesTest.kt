package io.github.realmrlogan.leapleaf.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bots climb every page many times over. If a change makes a page unfair, or a star out of reach, this says which. */
class PagesTest {
    private fun climb(pages: List<Page>, least: Int, boss: Int, tries: Int = 0): List<String> = pages.parallelStream().map { p ->
        val runs = (1..8).map { Bot(Run(p, if (p === Page.ALL.last()) 3 else tries, it * 131), it).play() } // the last boss is meant to take a few tries
        val s = "%-8s%s won %d of 8, stars %s, %.0f s, %s".format(p.title, if (p.back) " back" else "", runs.count { it.won }, (0..2).map { b -> runs.count { it.stars shr b and 1 == 1 } }, runs.map { it.time }.average(), if (p.boss != null) "boss hits left ${runs.map { it.boss?.hits }}" else "lost at ${runs.filter { !it.won }.map { "${it.high.toInt()}${if (it.over) "" else "!"}" }}")
        s to buildList {
            if (runs.count { it.won } < (if (p === Page.ALL.last()) 1 else if (p.boss != null) boss else least)) add("${p.title} is won only ${runs.count { it.won }} times of 8")
            // If they all missed one, some try that go after scraps above all else.
            if (p.boss == null && runs.none { it.stars and 2 != 0 } && runs.fold(0) { a, it -> a or it.scraps } != 7 && (9..40).fold(0) { a, it -> a or Bot(Run(p, 5, it * 131), it, scrap = 40f).play().scraps } != 7) add("${p.title}: a scrap is out of reach")
        }
    }.toList().also { l -> l.forEach { println(it.first) } }.flatMap { it.second }

    @Test fun `every page can be climbed`() { assertEquals(Chapter.entries.size * PER_CHAPTER, Page.ALL.size); val wrong = climb(Page.ALL, 2, 2); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }
    /** The back is for those who've read the front: a few lost tries are part of it. */
    @Test fun `and from behind`() { val wrong = climb(Page.BACK, 1, 1, tries = 5); assertTrue(wrong.joinToString("\n"), wrong.isEmpty()) }

    /** A child who is late, lands wide and often forgets to turn, and keeps trying. */
    @Test fun `a slow player gets through in the end`() {
        val took = Page.ALL.parallelStream().map { p -> p to (0..11).firstOrNull { t -> Bot(Run(p, t, 7 + t * 31), t, wobble = 0.55f, slips = 0.12f, thinks = 8, greedy = false).play().won } }.toList()
        println("Slow player's tries: ${took.map { it.second?.plus(1) }}")
        assertTrue("stuck on ${took.filter { it.second == null }.map { it.first.title }}", took.none { it.second == null })
    }

    @Test fun `the Endless Scroll is long, but ends`() {
        val runs = (1..8).toList().parallelStream().map { Bot(Run(Page.ENDLESS, 0, it * 17), it).play(3000f) }.toList()
        println("Endless: ${runs.map { "${it.high.toInt()} in ${it.time.toInt()} s" }}")
        assertTrue(runs.all { it.over }); assertTrue(runs.map { it.high }.average() > 150)
    }
}
