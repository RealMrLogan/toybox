package io.github.realmrlogan.fizzwhisker.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.stream.IntStream

class RunTest {
    private fun many(n: Int, how: (Int) -> Run): List<Run> = IntStream.rangeClosed(1, n).parallel().mapToObj { how(it) }.toList()
    private fun Run.go(s: Float, held: (Run) -> Boolean = { false }) { val till = time + s; while (time < till && !over) { this.held = held(this); step() } }
    private fun heard(r: Run): List<What> { val l = ArrayList<What>(); r.eachEvent { l += it.what }; return l }

    @Test fun `there is always a way through, all the way round`() {
        val runs = many(16) { Bot(Run(Place.WORKS, it), it).play(480f) }.map { it.metres }.sorted()
        assertTrue("$runs", runs[2] > 5000 && runs[8] > 5500)
    }

    @Test fun `from every place on, on foot and with every twist`() {
        for (p in Place.entries) { val m = many(6) { Bot(Run(p, it * 7), it).play(120f) }.map { it.metres }.sorted(); assertTrue("$p $m", m[2] > 1000) }
        for (t in Twist.entries) { val m = many(6) { Bot(Run(Place.LAUNDRY, it * 3, twist = t), it).play(120f) }.map { it.metres }.sorted(); assertTrue("$t $m", m[2] > 900) }
    }

    @Test fun `better players get further, and nobody gets there by just holding on`() {
        fun half(lag: Float, slips: Float, bubble: Boolean) = many(24) { Bot(Run(Place.WORKS, it, Kit(bubble = bubble)), it, lag, slips).play(300f) }.map { it.metres }.sorted()[12]
        val child = half(0.2f, 0.6f, true); val fair = half(0.1f, 0.35f, false); val good = half(0.1f, 0.05f, false)
        assertTrue("$child $fair $good", child in 90..500 && fair > child && fair in 200..1500 && good > fair * 2)
        for (hold in listOf(true, false)) { val m = many(24) { Run(Place.WORKS, it).also { r -> r.go(200f) { hold } } }.map { it.metres }.sorted(); assertTrue("$hold $m", m[12] < 350) }
    }

    /** Only the captain matters here, so nothing is in the way. */
    @Test fun `every ride does what it says`() {
        fun body(r: Ride?) = Body().apply { mount(r); y = 3f; repeat(200) { step(false, STEP_S) } }
        fun Body.tap() { step(true, STEP_S); step(false, STEP_S) }
        fun Body.wait(s: Float, held: Boolean = false) = repeat((s / STEP_S).toInt()) { step(held, STEP_S) }
        val foot = body(null); assertTrue(foot.onFloor); foot.wait(1.2f, true); assertEquals(foot.high, foot.y, 0.01f); foot.wait(1.2f); assertEquals(foot.low, foot.y, 0.01f)
        val ball = body(Ride.BALL); ball.tap(); ball.wait(1f); assertEquals(ball.high, ball.y, 0.01f); ball.tap(); ball.wait(1f); assertEquals(ball.low, ball.y, 0.01f)
        val stomp = body(Ride.STOMPER); stomp.wait(1.4f, true); val floating = stomp.y; stomp.wait(0.6f, true); assertTrue(floating > stomp.low + 1 && floating - stomp.y < 1.7f)
        val copter = body(Ride.COPTER); repeat(3) { copter.tap(); copter.wait(0.25f) }; assertTrue(copter.y > 3.5f)
        val scoot = body(Ride.SCOOTER); scoot.tap(); scoot.wait(0.3f); val once = scoot.y; scoot.tap(); scoot.wait(0.2f); assertTrue(scoot.y > once); val vy = scoot.vy; scoot.tap(); assertTrue("no third jump", scoot.vy < vy)
        val booth = body(Ride.BOOTH); val stays = booth.y; booth.wait(1f); assertEquals(stays, booth.y, 0f); val mark = booth.mark; booth.tap(); assertEquals(mark, booth.y, 0.1f)
        val whale = body(Ride.WHALE); assertTrue(whale.y > 5f); whale.wait(1.5f, true); assertEquals(whale.low, whale.y, 0.01f)
    }

    private fun blow(r: Run) { r.put(Kind.HEAVY, r.x, r.body.y); r.step(); }

    @Test fun `a bubble and a ride take a knock each, and then it's over`() {
        val r = Run(kit = Kit(bubble = true)); r.go(0.3f); r.body.mount(Ride.WHALE); heard(r)
        blow(r); assertFalse(r.bubble); assertTrue(What.POP in heard(r)); r.go(1.6f); blow(r); assertNull(r.body.ride); assertTrue(What.WRECK in heard(r))
        blow(r); assertEquals("safe for a moment", Run.Phase.FLY, r.phase); while (r.safe > 0f) { r.put(Kind.BUBBLE, r.x + 50, 0f); r.step() }
        blow(r); assertEquals(Run.Phase.TUMBLE, r.phase); r.go(3f); assertTrue(r.over)
    }

    @Test fun `FIZZ TIME smashes what is in the way`() {
        val r = Run(); r.go(0.3f); r.put(Kind.MINT, r.x, r.body.y); r.step(); assertTrue(r.fizz > 4f); val caps = r.caps
        repeat(5) { blow(r) }; assertEquals(Run.Phase.FLY, r.phase); assertEquals(5, r.tally[Stat.SMASHED.ordinal]); assertEquals(caps + 15, r.caps)
    }

    @Test fun `the middle of the last gasp gives one second wind`() {
        val r = Run(kit = Kit(listOf(Gadget.SHAKE))); r.go(0.3f); repeat(2) { r.put(Kind.SHAKEN, r.x, r.body.y); r.step() }; assertEquals(3, r.bottles)
        blow(r); r.go(1.7f); assertEquals(Run.Phase.GASP, r.phase)
        fun aim(at: Float) { do r.step() while (r.since < 0.4f || kotlin.math.abs(r.needle - at) > 0.02f); r.gasp() }
        aim(0.5f); assertEquals(Run.Phase.FLY, r.phase); assertTrue(r.fizz > 2f); assertEquals(2, r.bottles)
        while (r.fizz > 0f || r.safe > 0f) { r.held = r.body.y < 3f; r.step() }; while (r.phase == Run.Phase.FLY) blow(r); while (r.phase == Run.Phase.TUMBLE) r.step()
        val m = r.metres; aim(0.5f); assertEquals("only once", Run.Phase.GASP, r.phase); assertEquals(m + 100, r.metres); val caps = r.caps; aim(0.05f); assertEquals(caps + 15, r.caps); assertTrue(r.over)
    }

    @Test fun `every boss can be beaten, and the next place follows`() {
        for (p in Place.entries) {
            val done = many(6) { s -> Run(p, s).also { r -> val b = Bot(r, s); while (!r.over && r.time < 200f && r.place == p) b.step() } }.filter { it.beat == 1 shl p.ordinal }
            assertTrue("$p was beaten ${done.size} times", done.size >= 4)
            assertTrue(done.all { it.place == Place.entries[(p.ordinal + 1) % 6] && it.boss == null })
        }
    }

    @Test fun `the same seed gives the same run`() { val (a, b) = List(2) { Bot(Run(Place.PRESS, 77), 3).play(60f) }; assertEquals(a.metres, b.metres); assertEquals(a.caps, b.caps) }

    @Test fun `things never run out`() { val most = many(12) { val r = Run(Place.MOON, it, Kit(lap = 3)); val b = Bot(r, it); var n = 0; while (!r.over && r.time < 120) { b.step(); n = maxOf(n, r.count) }; r }.maxOf { it.count }; assertTrue("$most", most < 200) }
}
