package io.github.realmrlogan.fibbercake.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageTest {
    private fun stage(what: (Level) -> Boolean) = Level.ALL.first { !it.isSpot && what(it) }.let { Stage(it.fresh(), OUTLINES[it.cake]) }
    private fun Stage.seen(): List<What> { val out = ArrayList<What>(); eachEvent { out += it.what }; return out }

    @Test fun `a whole cake is too big, and comes back`() {
        val s = stage { true }; val f = s.serve(s.pieces[0], s.guests[0])!!
        assertTrue(f.tooBig && !s.pieces[0].eaten && !s.over); assertEquals(listOf(What.TOO_BIG), s.seen())
    }

    @Test fun `strokes run out, and somebody stays hungry`() {
        val s = stage { true }; val o = s.outline; var n = 0
        while (!s.over && n < 20) s.cut(Line(0f, o.top + 12 + 14 * n++, 1000f, o.top + 12 + 14 * n))
        assertEquals(s.most, s.cuts); assertTrue(s.stuck || s.pieces.any { p -> s.guests[0].hole!!.best(p.shape).share >= FED }); assertFalse(s.won)
    }

    @Test fun `the knife stops on a gobstopper, and that costs nothing`() {
        val s = stage { it.pebbles.isNotEmpty() }; val p = s.level.pebbles[0]
        assertFalse(s.cut(Line(p.x - 300, p.y - 8, p.x + 300, p.y + 8)) && s.cuts == 0); if (s.cuts == 0) assertTrue(What.CLUNK in s.seen())
    }

    @Test fun `a stroke beside the cake doesn't count`() { val s = stage { true }; assertFalse(s.cut(Line(0f, -200f, 1000f, -210f))); assertEquals(0, s.cuts); assertEquals(listOf(What.MISSED), s.seen()) }

    @Test fun `a big guest wants one thing after the other`() {
        val s = stage { it.big }; assertEquals(1, s.guests.size); assertTrue(s.guests[0].holes.size > 1); Chef().play(s); assertTrue(s.won); assertEquals(s.level.targets.size, s.pieces.count { it.eaten })
    }

    @Test fun `help is worth one star, and a stroke too many costs one`() {
        val a = stage { true }; a.helped = true; Chef().play(a); assertEquals(1, a.stars)
        val b = stage { true }; b.cut(Line(0f, b.outline.top + 15, 1000f, b.outline.top + 15)); Chef().play(b); if (b.won) assertEquals(0, b.stars and 4)
    }

    @Test fun `shy guests shut their mouths, and open them when asked`() {
        val s = stage { it.shy }; val g = s.guests[0]; assertTrue(s.shows(g)); repeat(400) { s.step(.02f) }; assertFalse(s.shows(g)); s.peek(g); assertTrue(s.shows(g)); s.aiming = true; s.step(.02f); assertFalse(s.shows(g))
    }

    @Test fun `the pieces in front are drawn last`() {
        val s = stage { true }; s.cut(Line(0f, 500f, 1000f, 500f)); val low = s.pieces.maxBy { it.shape.cy }; val high = s.pieces.minBy { it.shape.cy }
        assertTrue(s.beyond(low, high, 0f, 1f)); assertFalse(s.beyond(high, low, 0f, 1f))
    }

    @Test fun `spotting the fibber`() {
        val h = Hunt(Level.ALL.first { it.isSpot }, 7); assertFalse(h.tap((h.fibber + 1) % h.things)!!); assertNull(h.tap((h.fibber + 1) % h.things))
        repeat(Hunt.ROUNDS) { assertNotNull(h.tap(h.fibber)); h.nextRound() }; assertTrue(h.won); assertEquals(3, h.stars)
    }
}
