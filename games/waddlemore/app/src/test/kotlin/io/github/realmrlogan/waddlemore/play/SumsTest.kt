package io.github.realmrlogan.waddlemore.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SumsTest {
    /** Works out what is written on a sign, to check it against what the sign does. */
    private fun read(s: String): Int {
        val m = Regex("""(\d+)(?:([+−×÷])(\d+))?(?:\+(\d+))?""").matchEntire(s)!!.groupValues; val a = m[1].toInt(); if (m[2].isEmpty()) return a
        val b = m[3].toInt(); return when (m[2]) { "+" -> a + b; "−" -> a - b; "×" -> a * b; else -> { assertEquals("$s has a rest", 0, a % b); a / b } } + (m[4].toIntOrNull() ?: 0)
    }

    @Test fun `every gate is fair at every step`() {
        for (rung in 0..Sums.TOP) for (n in 1..Sums.HARD_MOST) repeat(6) { go ->
            val sums = Sums(Random(rung * 1000 + n * 7 + go)); val lanes = 2 + go % 2; val g = sums.gate(n, rung, lanes); val ends = g.map { it.of(n) }
            assertEquals("$n at $rung: a sign for every lane", lanes, g.size)
            for (s in g) assertEquals("$s", read(s.body), s.value)
            assertTrue("$n at $rung: ${g.toList()}", ends.all { it in 1..Sums.HARD_MOST } || n < 3); assertEquals("$n at $rung: ${g.toList()} are the same", ends.size, ends.toSet().size)
        }
    }

    @Test fun `every nest has exactly one way`() {
        for (rung in 0..Sums.TOP) for (n in 2..Sums.HARD_MOST) for (steps in 1..2) {
            val p = Sums(Random(rung * 999 + n * 3 + steps)).puzzle(n, rung, steps)
            val ways = p.first.sumOf { a -> val m = a.of(n); if (p.second == null) (if (m == p.target) 1 else 0) else p.second.count { it.of(m) == p.target }.toInt() }
            assertEquals("$n at $rung: ${p.first.toList()} ${p.second?.toList()} for ${p.target}", 1, ways)
        }
    }

    @Test fun `every test has one sign that fits, and it isn't always the biggest`() {
        for (rung in 0..Sums.TOP) { var big = 0; var all = 0
            for (n in 1..Sums.HARD_MOST step 3) for (lanes in 2..3) repeat(4) { val p = Sums(Random(rung * 77 + n * 5 + lanes + it * 1009)).test(n, rung, lanes); val ends = p.first.map { s -> s.of(n) }; assertEquals("$n at $rung: ${p.first.toList()} for ${p.target}", 1, ends.count { e -> e == p.target }); all++; if (p.target == ends.max()) big++ }
            assertTrue("the biggest is right $big times of $all", big in all * 5 / 10..all * 9 / 10) }
    }

    /** The kind of sum that a step is meant to teach really turns up. */
    @Test fun `each stage practises its own`() {
        fun seen(stage: Stage) = (0 until 600).flatMap { Sums(Random(it)).gate(4 + it % 40, stage.floor + it % RUNGS).toList() }
        assertTrue(seen(Stage.COUNT).none { it.isSum || it.op == Op.TIMES || it.op == Op.DIVIDE }); assertTrue(seen(Stage.COUNT).all { it.value <= 13 })
        assertTrue(seen(Stage.ADD).count { it.isSum } > 300); assertTrue(seen(Stage.ADD).none { it.op == Op.DIVIDE || it.skill == Skill.TIMES })
        assertTrue(seen(Stage.TENS).any { it.op == Op.TIMES && it.value == 2 }); assertTrue(seen(Stage.TIMES).count { it.skill == Skill.TIMES } > 300); assertTrue(seen(Stage.MASTER).any { it.op == Op.DIVIDE })
        for (s in Stage.entries) println("$s: ${seen(s).shuffled(Random(3)).take(24)}")
    }

    @Test fun `nobody can win by always taking one side`() {
        for (rung in 0..Sums.TOP) { val k = (0 until 400).count { val g = Sums(Random(it)).gate(5 + it % 20, rung); g[0].of(5 + it % 20) > g[1].of(5 + it % 20) }; assertTrue("$rung: $k", k in 140..260) }
    }
}
