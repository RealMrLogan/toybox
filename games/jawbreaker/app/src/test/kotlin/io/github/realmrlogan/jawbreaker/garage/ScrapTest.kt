package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.drive
import io.github.realmrlogan.jawbreaker.run.gasOnly
import io.github.realmrlogan.jawbreaker.run.goodDriver
import io.github.realmrlogan.jawbreaker.run.specOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrapTest {
    private val store = MemoryStore()
    private val garage = Garage(store)
    private val scrap = Scrapping(store, garage)

    /** Goes from picking a part to being over with the drive after it. */
    private fun ScrapRun.stop(seed: Int, road: Int = 0): Run {
        if (stage == ScrapRun.Stage.PICK) pick(offer.maxBy { it.rarity })
        take(road.coerceIn(roads.indices))
        return newRun(Gadget.MINES).also { it.drive(seed, goodDriver, 200f) }
    }

    @Test fun `every part changes the machine and fits as often as it says`() {
        for (find in Find.entries) for (kind in Kind.entries.filter { it.isPlayers }) {
            var spec = specOf(kind)
            repeat(find.most) { val next = find.fit(spec); assertNotEquals("${find.title} on $kind", spec, next); spec = next }
            assertTrue("${find.title} pads too much", spec.padding < 1f)
        }
    }

    @Test fun `what is on offer never changes and never repeats`() {
        for (seed in 0 until 60) {
            val run = ScrapRun(1, seed, Ride.BREAKER)
            assertEquals(3, run.offer.toSet().size)
            assertEquals(run.offer, ScrapRun(1, seed, Ride.BREAKER).offer)
            assertEquals(3, ScrapRun.rides(seed).toSet().size)
        }
        assertTrue((0 until 60).map { ScrapRun(1, it, Ride.BREAKER).offer }.toSet().size > 50)
    }

    @Test fun `a full machine is still offered something`() {
        val all = Find.entries.flatMap { f -> List(f.most) { f } }
        val run = ScrapRun(1, 3, Ride.BREAKER, stop = 8, finds = all.dropLast(3), rare = true)
        assertEquals(3, run.offer.size)
    }

    @Test fun `every third stop is a boss with no way round it`() {
        for (seed in 0 until 20) for (stop in 0 until ScrapRun.STOPS) {
            val run = ScrapRun(1, seed, Ride.BREAKER, stop, share = 0.5f, stage = ScrapRun.Stage.ROAD)
            assertEquals(stop % 3 == 2, run.roads.any { it.boss != null })
            assertEquals(if (stop % 3 == 2) 1 else 3, run.roads.size)
            if (stop % 3 != 2) assertTrue("a damaged machine finds a repair yard", run.roads.any { it.kind == Road.Kind.YARD })
        }
    }

    @Test fun `a run that is put away comes back as it was`() {
        scrap.start(1, 11, Ride.HOPPER)
        scrap.pick(scrap.run!!.offer[1]); scrap.take(1)
        val before = scrap.run!!; val back = Scrapping(store, garage).run!!
        assertEquals(before.toString(), back.toString())
        assertEquals(before.spec, back.spec)
        assertEquals(before.track().finishX, back.track().finishX)
        for (nonsense in listOf(null, "", "1;2;3", "1;5;NO_SUCH;0;1.0;;PICK;false;0;0", "1;5;HOPPER;0;1.0;NO_SUCH;PICK;false;0;0")) assertNull(ScrapRun.of(nonsense))
    }

    @Test fun `only one of the offered parts can be taken`() {
        val run = ScrapRun(1, 4, Ride.BREAKER)
        run.take(0); assertEquals(ScrapRun.Stage.PICK, run.stage)
        run.pick((Find.entries - run.offer.toSet()).first()); assertTrue(run.finds.isEmpty())
        run.pick(run.offer[0]); run.pick(run.offer[0]); assertEquals(1, run.finds.size)
    }

    @Test fun `damage lasts and new plating comes whole`() {
        val seed = (0 until 200).first { Find.THICK_PLATE in ScrapRun(1, it, Ride.BREAKER).offer }
        val run = ScrapRun(1, seed, Ride.BREAKER, share = 0.5f); val before = run.spec.armour
        run.pick(Find.THICK_PLATE)
        assertEquals(before * 0.5f + (run.spec.armour - before), run.share * run.spec.armour, 0.1f)
        run.take(0)
        assertEquals(run.share * run.spec.armour, run.newRun(Gadget.MINES).player.armour, 0.1f)
    }

    @Test fun `losing ends it and pays for the stops behind it`() {
        store.scrap = ScrapRun(1, 2, Ride.BREAKER, stop = 4, stage = ScrapRun.Stage.DRIVE).toString(); scrap.reload()
        val drive = scrap.run!!.newRun(Gadget.MINES)
        val out = scrap.finished(drive) // never got anywhere
        assertEquals(100, out.bonus); assertEquals(100, garage.bolts)
        assertNull(scrap.run); assertNull(store.scrap); assertEquals(0, scrap.won)
    }

    @Test fun `the ninth stop opens the next tier once`() {
        assertEquals(1, scrap.open); scrap.start(2, 1, Ride.BREAKER); assertNull(scrap.run)
        repeat(2) { round ->
            // The strongest machine there is, so that the last boss falls for certain.
            val run = generateSequence(0) { it + 1 }.firstNotNullOf { seed ->
                store.scrap = ScrapRun(1, seed, Ride.BREAKER, 8, finds = Find.entries.flatMap { f -> List(f.most) { f } }, stage = ScrapRun.Stage.ROAD).toString(); scrap.reload()
                scrap.take(0); scrap.run!!.newRun(Gadget.MINES).also { it.drive(seed, goodDriver, 200f) }.takeIf { it.phase == Phase.WON }
            }
            val out = scrap.finished(run)
            assertEquals(500, out.bonus); assertEquals(3, out.stars)
            assertEquals(round == 0, out.news.any { "Tier 2" in it })
            assertEquals(1, scrap.won); assertEquals(2, scrap.open); assertNull(scrap.run)
        }
    }

    /** A steady driver should get somewhere, win now and then, and find the higher tiers harder. */
    @Test fun `tiers can be won and get harder`() {
        fun reach(tier: Int) = (0 until 24).map { seed ->
            val run = ScrapRun(tier, seed, ScrapRun.rides(seed)[seed % 3])
            do { val drive = run.stop(seed + run.stop, if (run.share > 0.8f) 1 else 0) } while (run.finished(drive) && !run.done)
            run.stop
        }
        val first = reach(1); val fourth = reach(4)
        assertTrue("$first", first.count { it == ScrapRun.STOPS } in 3..18)
        assertTrue("$first", first.average() > 4)
        assertTrue("$fourth against $first", fourth.average() < first.average() - 1)
    }

    @Test fun `a spare engine gets the machine going once`() {
        fun run(spare: Int, seed: Int) = Run(ScrapRun(8, seed, Ride.BREAKER, 7, stage = ScrapRun.Stage.DRIVE).track(), specOf(Kind.BREAKER).copy(spare = spare)).apply { drive(seed, gasOnly) }
        val seed = (0 until 20).first { !run(0, it).player.alive }
        val plain = run(0, seed); val saved = run(1, seed)
        assertTrue("${saved.time} against ${plain.time}", saved.time > plain.time + 1)
    }

    @Test fun `the parts found show on the machine`() {
        val run = ScrapRun(1, 1, Ride.BREAKER, finds = listOf(Find.BIGGER_JAW, Find.BIGGER_JAW, Find.SPIKES))
        assertEquals(4, run.levels[Part.JAW]); assertEquals(2, run.levels[Part.SPIKES]); assertEquals(0, run.levels[Part.ARMOUR])
    }
}
