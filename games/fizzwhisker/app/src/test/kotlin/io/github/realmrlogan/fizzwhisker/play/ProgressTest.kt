package io.github.realmrlogan.fizzwhisker.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class Memory : ProgressStore { val all = HashMap<String, Int>(); override fun get(name: String) = all[name] ?: 0; override fun set(name: String, value: Int) { all[name] = value } }
    private val store = Memory(); private val p = Progress(store)
    /** A run that's over, and brought this. */
    private fun ran(vararg what: Pair<Stat, Int>, kit: Kit = p.kit(), day: Int? = null): Payout { val r = Run(kit = kit); for ((s, n) in what) r.add(s, n); r.stop(); return p.keep(r, day) }

    @Test fun `a run is paid once`() { val r = Run(); r.add(Stat.CAPS, 50); r.stop(); assertEquals(50, p.keep(r).caps); assertEquals(0, p.keep(r).caps); assertEquals(50, p.caps); assertEquals(1, p.runs) }

    @Test fun `missions add up over runs, or have to be done in one`() {
        ran(Stat.METRES to 150, Stat.CAPS to 60, Stat.FOAMED to 4); assertEquals(0, p.soFar(0)); assertEquals(60, p.soFar(1)); assertFalse(p.done(1))
        val a = ran(Stat.CAPS to 40); assertEquals(1, a.done.size); assertTrue(p.done(1)); assertFalse(a.issueUp)
        val b = ran(Stat.METRES to 200, Stat.FOAMED to 6); assertTrue(b.issueUp); assertEquals(2, p.issue); assertTrue((0..2).none(p::done)); assertEquals(100 + b.reward, p.caps)
    }

    @Test fun `a goal is told in the run as soon as it's reached`() {
        ran(Stat.CAPS to 60); val r = Run(kit = p.kit()); r.add(Stat.CAPS, 39); fun told(): Int { var n = 0; r.eachEvent { if (it.what == What.MISSION) n++ }; return n }
        assertEquals(0, told()); r.add(Stat.CAPS); assertEquals(1, told()); r.add(Stat.CAPS, 9); assertEquals(0, told())
    }

    @Test fun `the last issue leads to a new volume, which pays more and asks more`() {
        store.set("issue", Mission.ISSUES - 1); assertEquals(1, p.volume); val had = p.missions(); ran(*had.map { it.stat to it.n }.toTypedArray())
        assertEquals(2, p.volume); assertEquals(1, p.issue); assertEquals(1.1f, p.bonus, 0.001f); assertEquals(300, p.missions()[0].n); assertTrue(p.owns(Suit.INKLING)); assertTrue(p.owns(Jet.RAINBOW))
        assertTrue(p.missions().all { it.n > 0 })
    }

    @Test fun `every mission can be read and is asked for once`() {
        assertEquals(60, Mission.ALL.size); assertEquals(60, Mission.ALL.map { it.text }.toSet().size); assertTrue(Mission.ALL.all { it.n > 0 && it.text.length < 48 })
        for (i in 0 until Mission.ISSUES) assertEquals("issue ${i + 1} asks for three different things", 3, Mission.ALL.drop(i * 3).take(3).map { it.stat }.toSet().size)
    }

    @Test fun `buying, wearing and tuning`() {
        store.set("caps", 1000)
        assertFalse(p.buy(Suit.NINJA) && p.buy(Suit.NINJA)); assertEquals(0, p.caps); p.suit = Suit.NINJA; assertEquals(Suit.NINJA, p.suit); p.suit = Suit.SHARK; assertEquals("not bought", Suit.NINJA, p.suit)
        assertFalse(p.buy(Suit.GOLDEN)); store.set("caps", 5000)
        assertTrue(p.buy(Gadget.MAGNET) && p.buy(Gadget.CORKS) && p.buy(Gadget.LUCKY)); assertEquals(listOf(Gadget.MAGNET, Gadget.CORKS), p.worn()); assertFalse(p.wear(Gadget.LUCKY)); p.wear(Gadget.MAGNET); assertTrue(p.wear(Gadget.LUCKY))
        assertTrue(p.tune(Ride.COPTER) && p.tune(Ride.COPTER)); assertTrue(p.settle().isEmpty()); assertTrue(p.tune(Ride.COPTER)); assertEquals(listOf<Wear>(Suit.BEE), p.settle()); assertTrue(p.settle().isEmpty()); assertFalse(p.tune(Ride.COPTER)); assertEquals(5000 - 1200 - 1700, p.caps)
    }

    @Test fun `a beaten boss opens the next place`() { assertFalse(p.open(Place.KITCHEN)); p.start = Place.KITCHEN; assertEquals(Place.WORKS, p.start); store.set("beaten", 1); p.start = Place.KITCHEN; assertEquals(Place.KITCHEN, p.start); assertFalse(p.open(Place.LAUNDRY)) }

    @Test fun `the day's stars are paid once a day`() {
        fun fly(metres: Int, day: Int): Payout { val r = Daily(day).run(Kit()); while (r.metres < metres) { r.put(Kind.MINT, r.x, r.body.y); r.step() }; r.stop(); return p.keep(r, day) }
        assertEquals(1, fly(320, 9).stars); assertEquals(0, fly(320, 9).stars); assertEquals(1, fly(620, 9).stars); assertEquals(2, p.dayStars(9)); assertEquals(0, p.dayStars(10)); assertEquals(2, fly(610, 10).stars); assertEquals(4, p.allDayStars)
        assertTrue((0..40).map { Daily(it).twist }.toSet().size == Twist.entries.size)
    }

    @Test fun `quiet help for those who are new or keep losing`() { assertTrue(p.kit().bubble); repeat(3) { ran() }; store.set("runs", 20); assertTrue(p.kit().bubble); store.set("short", 0); assertFalse(p.kit().bubble) }

    @Test fun `what is won some other way has no price`() { for (w in Suit.entries + Jet.entries) assertTrue(w.title, w.won == null || w.price == 0) }
}
