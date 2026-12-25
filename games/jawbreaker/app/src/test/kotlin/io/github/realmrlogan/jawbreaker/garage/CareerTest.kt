package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.Run
import io.github.realmrlogan.jawbreaker.run.Worlds
import io.github.realmrlogan.jawbreaker.run.drive
import io.github.realmrlogan.jawbreaker.run.gasOnly
import io.github.realmrlogan.jawbreaker.run.goodDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** One run by a scripted player who always buys the cheapest upgrade they can afford. */
class Played(val track: Int, val run: Run, val outcome: Outcome)

/** Plays the newest open track over and over until the game is finished or [limit] runs are used up. */
fun playCareer(seed: Int, limit: Int, driver: Run.() -> Unit): List<Played> {
    val store = MemoryStore()
    val garage = Garage(store)
    val career = Career(store, garage)
    val log = ArrayList<Played>()
    while (career.stars(Worlds.size - 1) == 0 && log.size < limit) {
        val track = career.newestOpen
        val run = career.newRun(track)
        run.drive(seed * 1000 + log.size, driver)
        garage.earn(run.takeUnpaid())
        log += Played(track, run, career.finished(track, run))
        while (true) Part.entries.filter(garage::canBuy).minByOrNull { garage.price(it)!! }?.let(garage::buy) ?: break
    }
    return log
}

class CareerTest {
    private val store = MemoryStore()
    private val garage = Garage(store)
    private val career = Career(store, garage)

    /** Track 0 played well enough to win. */
    private fun win(): Run = career.newRun(0).also { it.drive(1, goodDriver); check(it.stars > 0) }
    private fun lose(): Run = career.newRun(0) // never started, so never won

    @Test fun `finishing a track opens the next and pays once for each star`() {
        assertFalse(career.isOpen(1))
        val run = win()
        val first = career.finished(0, run)
        assertTrue(career.isOpen(1))
        assertEquals(run.stars * Career.STAR_BONUS + Career.FIRST_FINISH_BONUS, garage.bolts)
        assertEquals(0, career.finished(0, run).bonus)
    }

    @Test fun `a worse run never takes stars away`() {
        store.setStars(0, 3)
        career.finished(0, win())
        career.finished(0, lose())
        assertEquals(3, career.stars(0))
    }

    @Test fun `losing twice eases a track until it is won`() {
        career.finished(0, lose())
        assertEquals(1f, career.enemyBite(0), 0f)
        career.finished(0, lose())
        assertTrue(career.enemyBite(0) < 1f)
        career.finished(0, win())
        assertEquals(1f, career.enemyBite(0), 0f)
    }

    @Test fun `the hopper waits for enough stars`() {
        career.choose(Ride.HOPPER)
        assertEquals(Ride.BREAKER, career.ride)
        for (i in 0 until 4) store.setStars(i, 3)
        career.choose(Ride.HOPPER)
        assertEquals(Ride.HOPPER, career.ride)
    }

    @Test fun `each machine opens at its stars and swapping goes round the open ones`() {
        assertFalse(career.canSwap)
        for (i in 0 until 9) store.setStars(i, 3)
        assertEquals(listOf(Ride.HOPPER, Ride.DIGGER, Ride.BREAKER), List(3) { career.swap(); career.ride })
        assertEquals(Ride.SHUNTER, career.nextRide)
    }

    @Test fun `golden gears count once each and open gadgets and paint`() {
        assertEquals(listOf(Gadget.MINES), career.gadgets)
        for (i in 0 until 2) store.setGears(i, 7)
        assertEquals(6, career.totalGears)
        career.swapGadget(); career.swapCoat()
        assertEquals(Gadget.SPRINGS, career.gadget)
        assertEquals(Coat.RED, career.coat)
        assertEquals(Gadget.SPRINGS, career.newRun(0).gadget)
    }

    @Test fun `gears are kept when a run is left half way and announced when it ends`() {
        for (i in 1 until 3) store.setGears(i, if (i == 1) 7 else 3)
        val run = career.newRun(0)
        run.gears[1] = true
        career.keep(0, run)
        career.keep(0, run)
        assertEquals(6, career.totalGears)
        assertEquals(listOf("New gadget: Hop!"), career.finished(0, run).news)
    }

    @Test fun `the endless run opens with the first boss and remembers the farthest`() {
        assertFalse(career.endlessOpen)
        for (i in 0 until Worlds.TRACKS) store.setStars(i, 1)
        assertTrue(career.endlessOpen)
        val run = career.newRun(ENDLESS, seed = 2)
        run.drive(1, goodDriver)
        assertEquals("Your longest run ever!", career.finished(ENDLESS, run).news.first())
        assertEquals(run.distance, career.farthest)
        assertEquals(Worlds.TRACKS, career.totalStars)
        assertTrue("Your longest run ever!" !in career.finished(ENDLESS, career.newRun(ENDLESS)).news)
    }

    @Test fun `beating a boss opens the next world once`() {
        for (i in 0 until 7) store.setStars(i, 1)
        val last = Worlds.TRACKS - 1
        val run = win()
        assertEquals("Foundry", career.finished(last, run).unlockedWorld)
        assertTrue(career.isOpen(Worlds.TRACKS))
        assertEquals(null, career.finished(last, run).unlockedWorld)
    }

    @Test fun `a good driver finishes the game without grinding`() {
        for (seed in 0 until 4) {
            val log = playCareer(seed, 180, goodDriver)
            assertTrue("seed $seed took ${log.size} runs", log.last().outcome.stars > 0 && log.last().track == Worlds.size - 1)
            assertTrue("seed $seed took ${log.size} runs", log.size in 80..150) // fewer, and it is too easy again
        }
    }

    @Test fun `a driver who only holds the gas can still finish in the end`() {
        for (seed in 0 until 4) {
            val log = playCareer(seed, 380, gasOnly)
            assertTrue("seed $seed stuck on track ${log.last().track}", log.last().outcome.stars > 0)
        }
    }
}
