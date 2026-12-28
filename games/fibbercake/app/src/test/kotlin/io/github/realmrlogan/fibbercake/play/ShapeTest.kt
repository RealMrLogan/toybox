package io.github.realmrlogan.fibbercake.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class ShapeTest {
    private val square = Shape.read("0,0 100,0 100,100 0,100")
    /** A comb with three teeth: a line across the teeth leaves four pieces. */
    private val comb = Shape.read("0,0 100,0 100,100 80,100 80,40 60,40 60,100 40,100 40,40 20,40 20,100 0,100")

    @Test fun `a square in two`() {
        val (right, left) = square.split(Line(-10f, 30f, 110f, 30f))
        assertEquals(7000f, right.single().area, 1f); assertEquals(3000f, left.single().area, 1f)
        assertEquals(100f, right.single().cutLength, .1f); assertEquals(1, left.single().cut.count { it })
    }

    @Test fun `a line can leave many pieces`() {
        val (a, b) = comb.split(Line(-10f, 70f, 110f, 70f)); assertEquals(3, a.size); assertEquals(1, b.size)
        assertEquals(comb.area, (a + b).sumOf { it.area.toDouble() }.toFloat(), 1f)
    }

    @Test fun `a line that misses, or runs through corners`() {
        assertTrue(square.split(Line(0f, 200f, 10f, 200f)).let { (a, b) -> a.isEmpty() || b.isEmpty() })
        val (a, b) = square.split(Line(0f, 0f, 100f, 100f)); assertEquals(5000f, a.single().area, 20f); assertEquals(5000f, b.single().area, 20f)
    }

    @Test fun `no cake gets lost, wherever it's cut`() {
        val luck = Random(5)
        for (cake in Cake.entries) { val o = OUTLINES[cake]; repeat(60) {
            var all = listOf(o)
            repeat(4) { val l = Line(luck.nextFloat() * 1000, luck.nextFloat() * 1000, luck.nextFloat() * 1000, luck.nextFloat() * 1000); if (l.length > 50) all = all.flatMap { s -> val (a, b) = s.split(l); a + b } }
            assertEquals("$cake", o.area, all.sumOf { it.area.toDouble() }.toFloat(), o.area * .002f)
            for (s in all) { var a = 0f; val t = s.triangles; for (i in t.indices step 3) { val p = t[i].toInt(); val q = t[i + 1].toInt(); val r = t[i + 2].toInt(); a += ((s.x[q] - s.x[p]) * (s.y[r] - s.y[p]) - (s.x[r] - s.x[p]) * (s.y[q] - s.y[p])) / 2 }; assertTrue("$cake has a hole in it: ${s.area} but $a", abs(a - s.area) < s.area * .02f + 30) }
        } }
    }

    @Test fun `a turned piece finds its hole`() {
        val (a, b) = OUTLINES[Cake.DUCK].split(Line(300f, 0f, 600f, 1000f))
        for (s in a + b) if (s.area > 20000) for (t in listOf(0f, 37f, 90f, 200f)) { val f = Hole(s.turned(t, 500f, 500f)).best(s); assertTrue("${f.share} at $t", f.share > .96f) }
        assertTrue(Hole(a.maxBy { it.area }).best(OUTLINES[Cake.DUCK]).run { tooBig && share < FED })
        assertFalse(Hole(OUTLINES[Cake.DUCK]).best(a.maxBy { it.area }).tooBig)
    }
}
