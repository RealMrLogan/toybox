package io.github.realmrlogan.skidderwink.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DT = 1 / 60f

/** Scripted players of every kind on every track. */
class RaceTest {
    /** How a race goes for a player who dares [nerve], and reacts [late] seconds late. */
    private class Result(val place: Int, val time: Float, val falls: Int, val zips: Int, val rivalFalls: Int)

    private fun race(e: Event, nerve: Float, late: Float = 0f, seed: Int = e.index): Result {
        val r = Race(Track(e.plan), 1, e.skill, seed)
        val said = ArrayDeque<Boolean>(); val wait = (late / DT).toInt()
        var zips = 0
        while (!r.over) {
            said += r.running && Rival.drive(r, r.cars[0], nerve)
            r.hold(0, if (said.size > wait) said.removeFirst() else false)
            r.step(DT)
            zips += r.news.count { it.what == Happening.ZIP && it.car == 0 }; r.news.clear()
            assertTrue("${e.plan.name} never ends: ${r.cars[0].gone} of ${r.track.whole * e.plan.laps}", r.time < 240f)
        }
        return Result(r.place(r.cars[0]), r.cars[0].done, r.cars[0].falls, zips, r.cars.drop(1).sumOf { it.falls })
    }

    @Test fun `a sharp player wins every race without flying off`() {
        val said = StringBuilder()
        for (e in Event.ALL) {
            val good = race(e, 0.96f); val fair = race(e, 0.80f, 0.06f); val calm = race(e, 0.62f, 0.1f)
            said.append("%2d %-22s %3.0f m x%d  sharp %d %4.1fs falls %d zips %d | fair %d %4.1fs falls %d | calm %d %4.1fs falls %d | rivals fall %d\n".format(e.index, e.plan.name, Track(e.plan).whole, e.plan.laps, good.place, good.time, good.falls, good.zips, fair.place, fair.time, fair.falls, calm.place, calm.time, calm.falls, good.rivalFalls))
        }
        println(said)
        for (e in Event.ALL) {
            val tries = (1..3).map { race(e, 0.96f, seed = it) }
            for (t in tries) { assertEquals("${e.plan.name}: falls", 0, t.falls); assertTrue("${e.plan.name} takes ${t.time} s", t.time in 24f..75f) }
            assertTrue("${e.plan.name}: places ${tries.map { it.place }}", tries.count { it.place == 1 } >= 2) // a train or a paw can be bad luck
        }
    }

    @Test fun `just holding on gets nobody anywhere`() {
        for (e in Event.ALL) {
            val r = Race(Track(e.plan), 1, e.skill, 1); r.hold(0, true)
            while (!r.over && r.time < 200f) { r.hold(0, true); r.step(DT); r.news.clear() }
            assertTrue("${e.plan.name}: ${r.place(r.cars[0])}", r.place(r.cars[0]) == r.cars.size && r.cars[0].falls >= e.plan.laps)
            assertTrue("${e.plan.name} still ends", r.over)
        }
    }

    @Test fun `two people race in lanes of their own`() {
        val r = Race(Track(Place.RUG.races[2]), 2, 0.8f)
        while (!r.over) { for (p in 0..1) r.hold(p, r.running && Rival.drive(r, r.cars[p], 0.9f - 0.1f * p)); r.step(DT) }
        assertEquals(1, r.place(r.cars[0])); assertEquals(3, r.cars.size)
        assertEquals(listOf(0, 1, 2), r.cars.map { r.place(it) }.sorted().map { it - 1 })
    }
}
