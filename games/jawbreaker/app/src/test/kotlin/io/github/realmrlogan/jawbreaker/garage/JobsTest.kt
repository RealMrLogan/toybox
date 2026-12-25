package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Overdrive
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Worlds
import io.github.realmrlogan.jawbreaker.run.drive
import io.github.realmrlogan.jawbreaker.run.goodDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The jobs board and overdrive: what there is to do after a track is finished. */
class JobsTest {
    private val store = MemoryStore()
    private val garage = Garage(store)
    private val career = Career(store, garage)
    private fun finish(tracks: Int) { for (i in 0 until tracks) store.setStars(i, 3) }
    private fun win(run: Run): Run = run.also { it.drive(1, goodDriver); check(it.stars > 0) }

    @Test fun `a run counts once however often it is saved`() {
        val run = win(career.newRun(0))
        career.keep(0, run); career.keep(0, run)
        assertEquals(run.eaten.coerceAtMost(career.jobs.at(0).target), career.jobs.done(0))
        career.keep(0, win(career.newRun(0)))
        assertTrue(career.jobs.done(0) > run.eaten)
    }

    @Test fun `a finished job pays and makes room for the next`() {
        store.setJob(0, 0, 10)
        val before = garage.bolts
        val outcome = career.finished(0, career.newRun(0))
        assertEquals(listOf("Job done! +60"), outcome.news)
        assertEquals(before + 60, garage.bolts)
        assertEquals(listOf(3, 1, 2), List(Jobs.PLACES) { career.jobs.at(it).number })
        assertEquals(0, career.jobs.done(0))
    }

    @Test fun `jobs never run out and stay possible`() {
        for (n in 0 until 500) { val job = Job(n); assertTrue(job.text, job.target in 1..10_000 && job.reward in 60..500 && '%' !in job.text) }
        assertEquals("Beat 1 boss", Job(6).text)
        assertEquals("Beat 2 bosses", Job(13).text)
    }

    @Test fun `overdrive opens with the refiner on finished tracks`() {
        finish(31)
        assertFalse(career.isOpenInOverdrive(0))
        finish(33)
        assertTrue(career.isOpenInOverdrive(32))
        assertFalse(career.isOpenInOverdrive(33))
        assertTrue(career.hasNext(31, true)); assertFalse(career.hasNext(32, true)); assertTrue(career.hasNext(32, false))
    }

    @Test fun `overdrive pays once, keeps stars and counts towards the volt`() {
        finish(Worlds.size); store.setStars(0, 1)
        for (i in 1 until 12) store.setCrown(i)
        for (p in Part.entries) store.setLevel(p, p.levels)
        assertFalse(career.isOpen(Ride.VOLT))
        val run = win(career.newRun(0, overdrive = true))
        val first = career.finished(0, run)
        assertEquals(Career.CROWN_BONUS, first.bonus)
        assertEquals(Ride.VOLT, first.unlockedRide)
        assertEquals(1, career.stars(0))
        assertEquals(12, career.totalCrowns)
        assertEquals(0, career.finished(0, run).bonus)
    }

    @Test fun `overdrive is harder than the track it comes from`() {
        for (i in 0 until Worlds.size) {
            val track = Worlds.track(i); val again = Overdrive.of(track)
            assertTrue(track.name, again.toughness > track.toughness && (again.enemyCount > track.enemyCount || track.aim.goal != Goal.FINISH) && again.eatTarget <= again.enemyCount)
            assertEquals(track.name, track.gearX.toList(), again.gearX.toList())
        }
    }

    @Test fun `a finished machine can beat every track in overdrive`() {
        for (p in Part.entries) store.setLevel(p, p.levels)
        finish(Worlds.size)
        val tries = (0 until Worlds.size).map { t ->
            (1..20).firstOrNull { seed -> career.newRun(t, overdrive = true).let { it.drive(seed, goodDriver); career.finished(t, it).stars > 0 } } ?: 99
        }
        assertTrue("$tries", tries.max() < 99)
        assertTrue("$tries", tries.sum() > Worlds.size * 3 / 2) // or it isn't worth the name
    }
}
