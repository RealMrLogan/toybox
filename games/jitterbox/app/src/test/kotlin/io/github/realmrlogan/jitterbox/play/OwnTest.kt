package io.github.realmrlogan.jitterbox.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Whatever is put together in the studio has to work. */
class OwnTest {
    private fun random(r: Random) = Own(Place.entries.random(r), List(r.nextInt(1, MOST_LINES + 1)) {
        var l = Line(Mode.entries.random(r)); repeat(r.nextInt(1, 30)) { l = l.with(Riff.entries.random(r)) ?: l }; l
    })

    @Test fun `any song that can be made can be played to its end`() { for (seed in 0 until 600) { val o = random(Random(seed)); val r = finish(Run(o.chart(), 118f)); assertEquals("$o at ${r.beat}", State.WON, r.state) } }

    @Test fun `it comes back as it was saved`() { for (seed in 0 until 200) { val o = random(Random(seed)); assertEquals(o.toString(), Own.read(o.toString()).toString()) } }

    @Test fun `nonsense makes an empty song or leaves things out`() {
        for (s in listOf("", "NOWHERE HOP:^", "CITY", "CITY :", "CITY WHAT:^^")) assertTrue(s, Own.read(s).empty)
        assertEquals("CITY HOP:^^", Own.read("CITY HOP:^?5^").toString()); assertEquals(MOST_LINES, Own.read("FAIR" + " HOP:^".repeat(40)).lines.size); Own.read("CITY HOP:" + "^".repeat(999)).chart()
    }

    @Test fun `what doesn't fit can't be added`() {
        assertNull("nothing to step down from", Line(Mode.HOP).with(Riff.DOWN)); assertNull(Line(Mode.HOP).with(Riff.G4)); assertNull("too steep", Line(Mode.ZIG, "1").with(Riff.G7))
        var l = Line(Mode.HOP); var n = 0; while (true) { l = l.with(Riff.SPIKE) ?: break; n++ }; assertEquals(14, n); assertEquals(1f, l.full, 0f)
    }
}
