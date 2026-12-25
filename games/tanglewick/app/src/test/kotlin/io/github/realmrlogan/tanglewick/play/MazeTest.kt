package io.github.realmrlogan.tanglewick.play

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MazeTest {
    private val levels = World.entries.flatMap { w -> listOf(0, 35, 70, 90, 95).flatMap { p -> (0..5).map { levelFor(w, p, it) } } } + (1..40).map { wildLevel(5, it, 8) }

    @Test fun `everything can be reached, and nothing shares a tile`() = levels.forEach { l ->
        val m = makeMaze(l); val f = Field(m.size); f.clear(); f.from(m.start); f.spread(m) { true }
        assertEquals("all of it is joined up", m.open.count { it }, f.count())
        val things = m.runes.toList() + m.gate + m.chest + m.start + m.specials.keys + m.boosts.keys
        assertEquals("one thing a tile", things.size, things.toSet().size)
        assertTrue(things.all { m.open[it] && !m.coin[it] })
        assertEquals(l.runes, m.runes.size)
        for (x in 0 until m.w) assertFalse(m.open[x] || m.open[m.size - 1 - x])
        for (y in 0 until m.h) assertFalse(m.open[y * m.w] || m.open[y * m.w + m.w - 1])
    }

    @Test fun `there are always two ways out`() = levels.forEach { l ->
        val m = makeMaze(l); val f = Field(m.size); val all = m.open.count { it }
        for (i in 0 until m.size) if (m.open[i]) {
            assertTrue("no dead ends", m.ways(i) >= 2)
            if (m.x(i) % 2 == m.y(i) % 2) continue
            m.open[i] = false
            f.clear(); f.from((0..3).map { i + m.step[it] }.first { m.open[it] }); f.spread(m) { true }
            assertEquals("closing one lane cuts nothing off", all - 1, f.count())
            m.open[i] = true
        }
    }

    @Test fun `orcs start well away from Wick`() = levels.forEach { l ->
        val m = makeMaze(l); val f = Field(m.size); f.clear(); f.from(m.start); f.spread(m) { true }
        assertTrue(m.orcs.isNotEmpty()); assertTrue(m.orcs.all { f.dist[it] >= 5 })
    }

    @Test fun `the same level is the same maze, and the next one isn't`() {
        val a = makeMaze(levelFor(World.CORAL_COAST, 40, 9)); val b = makeMaze(levelFor(World.CORAL_COAST, 40, 9)); val c = makeMaze(levelFor(World.CORAL_COAST, 40, 10))
        assertArrayEquals(a.open, b.open); assertArrayEquals(a.runes, b.runes); assertArrayEquals(a.ground, b.ground)
        assertFalse(a.open.contentEquals(c.open) && a.runes.contentEquals(c.runes))
    }

    @Test fun `every world has its own ground`() = World.entries.filter { it.ground != Ground.PLAIN }.forEach { w -> assertTrue(w.title, (0..3).all { w.ground in makeMaze(levelFor(w, 50, it * 4)).ground }) }

    @Test fun `mazes grow through a world and from one to the next`() {
        for (w in World.entries) assertTrue(hardness(w.ordinal, 95) > hardness(w.ordinal, 0))
        for (w in 1..7) { assertTrue(hardness(w, 0) < hardness(w - 1, 95)); assertTrue(hardness(w, 95) > hardness(w - 1, 95)) }
        assertTrue(hardness(7, 100) <= 1.01f)
    }
}
