package io.github.realmrlogan.sparklode.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import kotlin.random.Random

private const val GOES = 24
private const val CARELESS_GOES = 12

/** Plays every level many times, to show that each can be won, by careful players and careless ones, and that every star can be had. */
class LevelsTest {
    private fun careful(level: Level, seed: Int, tries: Int = 0): Run {
        val run = Run(level, seed, tries); val eye = Eye()
        while (!run.over) {
            if (run.awake) thumpWell(run)
            if (run.ready) { assertTrue("no move in ${level.number}", eye.look(run)); run.swap(eye.from, eye.to) }
            run.rush()
            if (run.won) break
        }
        return run
    }

    /** Where the mole does the most good, roughly. */
    private fun thumpWell(run: Run) {
        val b = run.board; var best = -1; var most = -1
        for (i in 0 until CELLS) { if (b.hole[i]) continue; var n = 0; for (j in 0 until CELLS) if (kotlin.math.abs(i % SIDE - j % SIDE) <= 1 && kotlin.math.abs(i / SIDE - j / SIDE) <= 1 && !b.hole[j]) n += 2 * b.earth[j] + 2 * b.ice[j] + 2 * minOf(1, b.hard[j]) + (if (b.what[j] == EMBER) 3 else 0) + (if (b.isGem(j)) run.level.goals.count { it.kind == Kind.GEM && it.gem.ordinal == b.what[j] && run.left(it) > 0 } else 0); if (n > most) { most = n; best = i } }
        run.thump(best); run.rush()
    }

    /** Makes the first move they see, as a small child would. */
    private fun careless(level: Level, random: Random, tries: Int): Run {
        val run = Run(level, random.nextInt(), tries)
        while (!run.over && !run.won) {
            if (run.awake) { run.thump(random.nextInt(CELLS)); run.rush(); if (!run.ready) continue }
            val able = (0 until CELLS).flatMap { i -> listOf(i + 1, i + SIDE, i - 1, i - SIDE).filter { it in 0 until CELLS && run.board.works(i, it) }.map { i to it } }
            // Of three moves they see, the one that helps with what's asked for.
            fun way(i: Int, j: Int) = when (j - i) { 1 -> Pull.RIGHT; -1 -> Pull.LEFT; SIDE -> Pull.DOWN; else -> Pull.UP }
            val pick = List(3) { able[random.nextInt(able.size)] }.maxBy { (i, j) -> (if (run.level.place.turns && run.level.goals.any { it.kind == Kind.GEODE } && way(i, j) == run.level.cart) 1 else 0) + listOf(i, j).count { c -> run.board.earth[c] > 0 || (0 until CELLS).any { run.board.what[it] == EMBER && run.board.adjacent(it, c) } || run.board.isGem(c) && run.level.goals.any { it.kind == Kind.GEM && it.gem.ordinal == run.board.what[c] && run.left(it) > 0 } } }
            run.swap(pick.first, pick.second); run.rush()
        }
        return run
    }

    @Test fun `every level can be won, with every star`() {
        val wrong = Collections.synchronizedList(ArrayList<String>())
        Level.ALL.parallelStream().forEach { l ->
            val runs = List(GOES) { careful(l, 100 + it) }
            val won = runs.filter { it.won }; var bits = 0; for (r in won) bits = bits or r.stars
            val left = won.map { it.spared }.sorted()
            val random = Random(l.index)
            val needed = List(CARELESS_GOES) { var t = 0; while (t < 30 && !careless(l, random, t).won) t++; t + 1 }.sorted()
            val spare = won.count { it.stars and 2 != 0 }; val sparks = won.count { it.stars and 4 != 0 }
            println("level ${l.number}: won ${won.size}/$GOES, moves left ${left.firstOrNull()}..${left.getOrNull(left.size / 2)}..${left.lastOrNull()} of ${l.moves}, spare $spare, sparks $sparks (${won.map { it.sparks }.sorted().let { it.getOrNull(it.size / 2) }}), careless tries ${needed[needed.size / 2]}, worst ${needed.last()}")
            if (won.size < GOES * 0.7) wrong += "${l.number} is won ${won.size} times of $GOES"
            if (bits != 7) wrong += "${l.number} never gave every star, only $bits"
            if (needed[needed.size / 2] > 6 || needed.last() > 20) wrong += "${l.number} takes a careless player $needed tries"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun `the Deep goes on a good while, and ends`() {
        val depths = List(10) { careful(Level.DEEP, it).depth }.sorted(); println("the Deep: $depths")
        assertTrue("$depths", depths[5] in 12..160)
    }

    @Test fun `treasures lie under earth, inside the wall`() {
        assertEquals(6 * PER_PLACE, Level.ALL.size)
        assertEquals(Treasure.entries.toList(), Level.ALL.mapNotNull { it.treasure })
        for (l in Level.ALL) {
            val run = Run(l, 1); val t = l.treasure
            assertEquals("level ${l.number}", t != null, l.goals.any { it.kind == Kind.TREASURE })
            for (g in l.goals) assertTrue("level ${l.number} has nothing to do for ${g.kind}", run.left(g) > 0)
            if (t != null) for (y in 0 until t.tall) for (x in 0 until t.wide) (l.wall.split('/')[l.ty + y][l.tx + x]).let { assertTrue("level ${l.number}: $it over ${t.title}", it in "eEx") }
        }
    }
}
