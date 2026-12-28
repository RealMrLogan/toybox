package io.github.realmrlogan.sparklode.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {
    /** A wall with nothing on it that matches, but for what [change] puts there: a pattern of all but rubies. */
    private fun wall(change: Board.() -> Unit) = Board(3, colours = 7, refill = false).apply { for (i in 0 until CELLS) what[i] = 1 + (i % SIDE + 2 * (i / SIDE)) % 6; change() }
    private fun at(x: Int, y: Int) = y * SIDE + x
    private fun Board.burnOut() { var n = 0; while (burn(0.02f)) check(n++ < 1000) }
    private val ruby = Gem.RUBY.ordinal
    private fun Board.line(vararg cells: Int) { for (c in cells) { what[c] = ruby; power[c] = Power.NONE } }

    @Test fun `only a swap that makes a line works`() = wall {
        line(at(0, 4), at(1, 4), at(2, 3))
        assertTrue(works(at(2, 3), at(2, 4))); assertFalse(works(at(2, 3), at(3, 3))); assertFalse(works(at(0, 4), at(1, 4))); assertFalse(works(at(0, 0), at(2, 0)))
        ice[at(2, 3)] = 1; assertFalse("frozen stones can't be moved", works(at(2, 3), at(2, 4)))
    }.let { }

    @Test fun `three go, four make a beam and five a prism`() {
        wall { line(at(0, 4), at(1, 4), at(2, 3)); swap(at(2, 3), at(2, 4)); burnOut(); assertEquals(3, gathered[ruby]); assertEquals(NOTHING, what[at(2, 4)]) }
        wall { line(at(0, 4), at(1, 4), at(2, 3), at(3, 4)); swap(at(2, 3), at(2, 4)); burnOut(); assertEquals(Power.COLUMN, power[at(2, 4)]); assertEquals(ruby, what[at(2, 4)]); assertEquals(4, gathered[ruby]) }
        wall { line(at(0, 4), at(1, 4), at(2, 3), at(3, 4), at(4, 4)); swap(at(2, 3), at(2, 4)); burnOut(); assertEquals(PRISM, what[at(2, 4)]) }
        wall { line(at(0, 4), at(1, 4), at(2, 3), at(2, 5), at(2, 6)); swap(at(2, 3), at(2, 4)); burnOut(); assertEquals(Power.BURST, power[at(2, 4)]) }
    }

    @Test fun `a beam sets off what it hits`() = wall {
        line(at(0, 4), at(1, 4), at(2, 3)); power[at(0, 4)] = Power.ROW; power[at(6, 4)] = Power.COLUMN
        swap(at(2, 3), at(2, 4)); burnOut()
        assertEquals(2, fired); for (k in 0 until SIDE) { assertEquals(NOTHING, what[at(k, 4)]); assertEquals(NOTHING, what[at(6, k)]) }
    }.let { }

    @Test fun `a prism takes a colour, and two prisms take everything`() {
        wall { what[at(3, 3)] = PRISM; val colour = what[at(4, 3)]; swap(at(3, 3), at(4, 3)); burnOut(); assertEquals(0, count(colour)); assertEquals(1, fired) }
        wall { what[at(3, 3)] = PRISM; what[at(4, 3)] = PRISM; swap(at(3, 3), at(4, 3)); burnOut(); assertTrue(what.all { it == NOTHING }) }
    }

    @Test fun `ice, earth, rocks and embers give way`() = wall {
        line(at(0, 4), at(1, 4), at(2, 3))
        ice[at(0, 4)] = 2; earth[at(1, 4)] = 2; what[at(0, 5)] = ROCK; hard[at(0, 5)] = 2; what[at(1, 3)] = EMBER
        swap(at(2, 3), at(2, 4)); burnOut()
        assertEquals("the stone stays under its ice", ruby, what[at(0, 4)]); assertEquals(1, ice[at(0, 4)]); assertEquals(1, earth[at(1, 4)]); assertEquals(1, hard[at(0, 5)]); assertEquals(1, doused); assertEquals(NOTHING, what[at(1, 3)])
    }.let { }

    @Test fun `stones fall whichever way they are pulled, past what is stuck`() {
        for (p in Pull.entries) wall {
            pull = p; val far = when (p) { Pull.DOWN -> at(3, 7); Pull.UP -> at(3, 0); Pull.LEFT -> at(0, 3); Pull.RIGHT -> at(7, 3) }
            val back = far - 2 * (p.dx + p.dy * SIDE); val between = far - (p.dx + p.dy * SIDE); val was = what[back]
            what[far] = NOTHING; ice[between] = 1; fall()
            assertEquals("$p", was, what[far]); assertEquals(2f, away[far], 0f)
            while (move(0.02f)) Unit; assertEquals(0f, away[far], 0f)
        }
    }

    @Test fun `a full wall never matches by itself and always has a move`() {
        repeat(200) { seed -> val b = Board(seed, colours = 5); b.fill(); assertTrue(b.anyMove()); assertEquals(0, b.matches()); b.shuffle(); assertTrue(b.anyMove()); assertEquals(0, b.matches()) }
    }
}
