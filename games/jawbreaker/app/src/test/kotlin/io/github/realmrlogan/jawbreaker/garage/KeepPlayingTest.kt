package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Goal
import io.github.realmrlogan.jawbreaker.run.Phase
import io.github.realmrlogan.jawbreaker.run.drive
import io.github.realmrlogan.jawbreaker.run.goodDriver
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Challenges and rebuilds: what there is to do once everything is bought. */
class KeepPlayingTest {
    private var day = LocalDate.of(2026, 12, 25).toEpochDay()
    private val store = MemoryStore()
    private val garage = Garage(store)
    private val career = Career(store, garage, { day })

    @Test fun `a day has one road for everybody`() {
        for (d in day until day + 50) {
            val a = Challenge.ofDay(d); val b = Challenge.ofDay(d)
            assertEquals(a.about, b.about); assertEquals(a.track().boltX.toList(), b.track().boltX.toList())
        }
        assertTrue((day until day + 50).map { Challenge.ofDay(it).about }.toSet().size > 45)
    }

    @Test fun `weeks run from Monday to Sunday`() {
        for (d in day until day + 30) {
            val date = LocalDate.ofEpochDay(d)
            assertEquals(date.dayOfWeek == DayOfWeek.MONDAY, Challenge.ofWeek(d).number != Challenge.ofWeek(d - 1).number)
            assertEquals(8 - date.dayOfWeek.value, Challenge.daysLeft(d))
        }
    }

    @Test fun `a challenge pays once and there is a new one the next day`() {
        val c = career.challenges; val today = c.day
        assertEquals(300, c.win(today)); assertEquals(0, c.win(today))
        assertTrue(c.isWon(today)); assertFalse(c.isWon(c.week)); assertEquals(1, c.won(weekly = false)); assertEquals(300, garage.bolts)
        assertTrue(career.wardrobe.owns(Mark.SUNBURST))
        day++
        assertNotEquals(today.number, c.day.number); assertFalse(c.isWon(c.day)); assertEquals(1, c.won(weekly = false))
    }

    /** The clock could run out on a day nobody can win, and nobody would know why. */
    @Test fun `a steady driver wins nearly every challenge`() {
        for (weekly in listOf(false, true)) {
            val hopeless = (3000L until 3040L).filter { n -> Challenge(weekly, n).let { c -> (0 until 4).none { seed -> c.newRun().apply { drive(seed, goodDriver, 200f) }.phase == Phase.WON } } }
            assertTrue("weekly $weekly: ${hopeless.map { Challenge(weekly, it).about }}", hopeless.size <= if (weekly) 6 else 2)
        }
    }

    @Test fun `every goal comes up`() = assertEquals(Goal.entries.toSet(), (0L until 200L).map { Challenge.ofDay(it).goal }.toSet())

    @Test fun `a rebuild takes ten full parts and gives a power for good`() {
        assertFalse(career.rebuild.rebuild(Keepsake.PLATE))
        garage.earn(100_000); for (p in Part.entries) while (garage.buy(p)) Unit
        store.setStars(0, 3); store.ride = "BREAKER"
        val bolts = garage.bolts; val bare = Garage(MemoryStore()).playerSpec(); val price = Part.ENGINE.prices[0]
        assertTrue(career.rebuild.rebuild(Keepsake.PLATE))
        assertEquals(1, career.rebuild.rank); assertEquals(0, career.rebuild.fullParts)
        assertEquals(bolts, garage.bolts); assertEquals(3, career.stars(0))
        assertEquals(bare.armour * 1.08f, garage.playerSpec().armour, 0.01f); assertEquals(bare.bite, garage.playerSpec().bite, 0.01f)
        assertTrue(garage.price(Part.ENGINE)!! > price)
        for (p in Part.entries) assertTrue("the prize for a full $p stays", career.wardrobe.owns(Wardrobe.of(p)))
        assertTrue(career.wardrobe.owns(Mark.COGS))
        assertFalse(career.rebuild.rebuild(Keepsake.PLATE))
    }

    @Test fun `every track pays again after a rebuild and is tougher`() {
        fun win() = career.newRun(0).also { it.drive(1, goodDriver); assertEquals(Phase.WON, it.phase) }
        store.setStars(0, 3)
        val before = win(); assertEquals(0, career.finished(0, before).bonus)
        store.rank = 1
        val after = win(); assertTrue(after.track.toughness > before.track.toughness)
        assertEquals(Career.RANK_BONUS, career.finished(0, after).bonus)
        assertEquals(0, career.finished(0, win()).bonus)
    }

    @Test fun `keepsakes add up`() {
        store.setKeepsake(Keepsake.CHARGE, 2); store.setKeepsake(Keepsake.SCRAP, 1)
        val run = career.newRun(0)
        assertEquals(career.gadget.charges + 2, run.slots); assertEquals(1.15f, run.player.spec.rich, 0.001f)
    }
}
