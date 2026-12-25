package io.github.realmrlogan.waddlemore.play

import org.junit.Assert.assertTrue
import org.junit.Test

/** Scripted players walk every road at every stage. If a change makes a road unfair, or a star out of reach, this says which. */
class RoadsTest {
    @Test fun `every road can be walked at every stage, and every star won`() {
        val wrong = Stage.entries.flatMap { stage ->
            Road.ALL.parallelStream().map { r ->
                val runs = (1..12).map { Bot(Run(r, Learner(stage, (it * 9) % Learner.FULL), 0, it * 7), it, if (it % 2 == 0) 1f else 0.85f).play() }
                println("%-6s %-8s won %d of 12, stars %s, %.0f s, home %s, lost %s%s".format(stage, r.title, runs.count { it.won }, (0..2).map { b -> runs.count { it.stars shr b and 1 == 1 } }, runs.map { it.time }.average(), runs.map { it.n }, runs.map { it.lost }, if (r.boss != null) ", boss ${runs.map { it.boss?.let { b -> "${b.whole}/${b.charges}" } }}" else ""))
                buildList {
                    if (runs.count { it.won } < 8) add("$stage ${r.title} is won only ${runs.count { it.won }} times of 12: ${runs.map { it.time.toInt() }}")
                    val eggs = runs.fold(0) { a, it -> a or it.eggs }; if (eggs != (1 shl r.nests) - 1 || runs.none { it.stars and 4 != 0 }) add("$stage ${r.title}: a star is out of reach, eggs $eggs")
                    if (runs.any { it.time > 200f }) add("$stage ${r.title} takes too long")
                }
            }.toList().flatten()
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    /** A child who guesses, steers late and never taps to go on. */
    @Test fun `a child who only guesses gets there in the end`() {
        for (stage in Stage.entries) {
            val took = Road.ALL.parallelStream().map { r -> r to (0..11).firstOrNull { t -> Bot(Run(r, Learner(stage, 0), t, t * 31 + 3), t, 0.5f, 0.6f, eager = false).play().won } }.toList()
            println("$stage tries: ${took.map { it.second?.plus(1) }}")
            assertTrue("stuck on ${took.filter { it.second == null }.map { it.first.title }}", took.none { it.second == null })
        }
    }

    /** Sums matter: whoever always picks the worst sign beats a boss far less often at the first go than whoever is mostly right. */
    @Test fun `a boss wants good sums`() {
        val wrong = ArrayList<String>()
        for (stage in Stage.entries) {
            val bosses = Road.ALL.filter { it.boss != null }
            fun wins(good: Float) = bosses.parallelStream().mapToInt { r -> (1..16).count { Bot(Run(r, Learner(stage, 20), 0, it * 13), it, good).play().won } }.sum() / (bosses.size * 16f)
            val bad = wins(0f); val fair = wins(0.5f); val good = wins(0.9f)
            println("$stage bosses beaten: always wrong $bad, half right $fair, mostly right $good")
            if (bad > good - 0.25f) wrong += "$stage: always wrong still wins $bad"; if (good < 0.8f) wrong += "$stage: mostly right wins only $good"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun `the Long Parade is long, but ends`() {
        for (stage in Stage.entries) {
            val runs = (1..8).toList().parallelStream().map { Bot(Run(Road.endless(Place.POND), Learner(stage, 20), 0, it * 17), it, 0.93f).play(2400f) }.toList()
            println("$stage Long Parade: ${runs.map { "${it.far} in ${it.time.toInt()} s" }}")
            assertTrue(runs.count { it.over } >= 7); assertTrue(runs.map { it.far }.average() > 180)
        }
    }
}
