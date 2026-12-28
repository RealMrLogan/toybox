package io.github.realmrlogan.skiddlefrost.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun on(vararg p: Float, ink: Ink = Ink.SLIDE) = Run(Level.FREE).also { it.moveStart(p[0] + 2, p[1] - 0.7f); val c = curve(p); for (i in 2 until c.size - 1 step 2) it.pane.add(c[i - 2], c[i - 1], c[i], c[i + 1], ink, 1) }
    private fun Run.after(s: Float): Run { ride(); while (time < s && !over) step(); return this }
    private fun Run.told(): List<What> { val all = ArrayList<What>(); eachEvent { all += it.what }; return all }

    @Test fun `the sled slides down, and further on a zip line`() {
        val slow = on(10f, 10f, 40f, 20f, 100f, 21f).after(3f); val fast = on(10f, 10f, 40f, 20f, 100f, 21f, ink = Ink.ZIP).after(3f)
        assertTrue(slow.x > 25f); assertTrue("${slow.x} ${fast.x}", fast.x > slow.x + 4); assertFalse(slow.tumbled || fast.tumbled)
    }

    @Test fun `corners keep the speed, and Teasel pushes up a gentle slope`() {
        val corner = on(10f, 10f, 20f, 20f); corner.pane.add(20f, 20f, 60f, 20f, Ink.SLIDE, 1); corner.ride(); var top = 0f; while (corner.x < 24f && corner.time < 5f) { corner.step(); top = maxOf(top, corner.sled.speed) }; assertTrue("${corner.sled.speed} of $top", corner.sled.speed > top * 0.85f)
        val up = Run(Level.FREE); up.moveStart(12f, 29.3f); up.pane.add(8f, 30f, 14f, 30f, Ink.SLIDE, 1); up.pane.add(14f, 30f, 60f, 12f, Ink.SLIDE, 1); up.after(15f); assertTrue("stops at ${up.x}", up.x > 50f || up.y < 15f)
    }

    @Test fun `the same lines always give the same ride`() { val a = on(10f, 10f, 30f, 30f, 60f, 25f).after(4f); val b = on(10f, 10f, 30f, 30f, 60f, 25f).after(4f); assertEquals(a.x, b.x, 0f); assertEquals(a.y, b.y, 0f); val x = a.x; a.halt(); assertEquals(a.startX, a.x, 0f); a.after(4f); assertEquals(x, a.x, 0f) }

    @Test fun `a bouncy line throws the sled up`() { val r = Run(Level.FREE); r.moveStart(20f, 10f); r.pane.add(5f, 25f, 90f, 25f, Ink.BOUNCE, 1); r.ride(); var low = false; var up = 0f; while (!r.over && r.time < 4f) { r.step(); if (r.y > 23f) low = true; if (low) up = maxOf(up, 24f - r.y) }; assertTrue("$up", up > 3f); assertTrue(What.BOUNCE in r.told()) }

    @Test fun `Teasel tumbles off when the sled hits hard, and can still roll home`() {
        val r = Run(Level.FREE); r.moveStart(20f, 5f); r.pane.add(5f, 60f, 90f, 62f, Ink.SLIDE, 1); r.things += Thing(ThingKind.MUG, 40f, 60f); r.ride(); while (!r.over && r.time < 20f) r.step()
        assertTrue(r.tumbled); assertTrue(What.TUMBLE in r.told()); r.halt(); assertFalse(r.tumbled); assertFalse(r.over)
    }

    @Test fun `a ride that goes nowhere ends`() { val r = on(10f, 10f, 20f, 14f, 30f, 10f).after(60f); assertTrue(r.over); assertFalse(r.won); val out = Run(Level.ALL[0]).after(60f); assertTrue(out.over) }

    @Test fun `a bell opens the bar, and a new ride shuts it again`() {
        val l = Level.ALL.first { q -> q.make().any { it.kind == ThingKind.BELL } }; val r = Run(l); lay(r, l.way); ridden(r); assertTrue(r.won); assertTrue(What.BELL in r.told()); assertTrue(r.things.first { it.kind == ThingKind.BAR }.done); r.halt(); assertFalse(r.things.first { it.kind == ThingKind.BAR }.done)
    }

    @Test fun `stars are for getting home, marshmallows and little warmth`() {
        val l = Level.ALL[0]; val r = Run(l); lay(r, l.way); r.pen.start(2f, 23f); r.pen.move(38f, 23.5f); r.pen.move(4f, 24.4f); r.pen.lift(); assertTrue(r.used > l.thrifty); assertEquals(3, ridden(r).stars)
    }

    @Test fun `in the endless run warmth comes back`() { val r = Run(Level.ENDLESS, 2); r.ride(); r.pen.start(0f, -14f); for (i in 1..20) r.pen.move(if (i % 2 == 0) 0f else 20f, -14f - i); r.pen.lift(); val was = r.left; assertTrue(was < 12f); repeat(480) { r.step() }; assertTrue(r.left > was + 8) }
}
