package io.github.realmrlogan.jawbreaker.garage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryStore(override var bolts: Int = 0) : GarageStore {
    private val levels = HashMap<Part, Int>()
    override fun level(part: Part) = levels[part] ?: 0
    override fun setLevel(part: Part, level: Int) { levels[part] = level }
    private val stars = HashMap<Int, Int>()
    override fun stars(track: Int) = stars[track] ?: 0
    override fun setStars(track: Int, stars: Int) { this.stars[track] = stars }
    private val losses = HashMap<Int, Int>()
    override fun losses(track: Int) = losses[track] ?: 0
    override fun setLosses(track: Int, losses: Int) { this.losses[track] = losses }
    private val gears = HashMap<Int, Int>()
    override fun gears(track: Int) = gears[track] ?: 0
    override fun setGears(track: Int, found: Int) { gears[track] = found }
    override var gadget: String? = null
    private val worn = HashMap<Slot, String>()
    override fun worn(slot: Slot) = worn[slot]
    override fun setWorn(slot: Slot, name: String) { worn[slot] = name }
    private val bought = HashSet<String>()
    override fun bought(slot: Slot, name: String) = "$slot $name" in bought
    override fun setBought(slot: Slot, name: String) { bought += "$slot $name" }
    private val seen = HashMap<Slot, Int>()
    override fun seen(slot: Slot) = seen[slot] ?: 1
    override fun setSeen(slot: Slot, count: Int) { seen[slot] = count }
    private val full = HashSet<Part>()
    override fun full(part: Part) = part in full
    override fun setFull(part: Part) { full += part }
    override var rank = 0
    private val keepsakes = HashMap<Keepsake, Int>()
    override fun keepsake(it: Keepsake) = keepsakes[it] ?: 0
    override fun setKeepsake(it: Keepsake, count: Int) { keepsakes[it] = count }
    private val paid = HashMap<Int, Int>()
    override fun paidRank(track: Int) = paid[track] ?: 0
    override fun setPaidRank(track: Int, rank: Int) { paid[track] = rank }
    override var scrap: String? = null
    override var scrapTier = 0
    private val won = HashMap<Boolean, Pair<Long, Int>>()
    override fun lastWon(weekly: Boolean) = won[weekly]?.first ?: -1
    override fun wins(weekly: Boolean) = won[weekly]?.second ?: 0
    override fun setWon(weekly: Boolean, number: Long, wins: Int) { won[weekly] = number to wins }
    override var farthest = 0
    override var ride: String? = null
    override var muted = false
    private val crowns = HashSet<Int>()
    override fun crown(track: Int) = track in crowns
    override fun setCrown(track: Int) { crowns += track }
    private val jobs = HashMap<Int, Pair<Int, Int>>()
    override fun job(place: Int) = jobs[place]?.first ?: place
    override fun jobDone(place: Int) = jobs[place]?.second ?: 0
    override fun setJob(place: Int, job: Int, done: Int) { jobs[place] = job to done }
}

class GarageTest {
    @Test fun `buying takes the price and raises the level`() {
        val garage = Garage(MemoryStore(100))
        val price = garage.price(Part.JAW)!!
        assertTrue(garage.buy(Part.JAW))
        assertEquals(100 - price, garage.bolts)
        assertEquals(1, garage.level(Part.JAW))
    }

    @Test fun `too few bolts buys nothing`() {
        val garage = Garage(MemoryStore(5))
        assertFalse(garage.buy(Part.ENGINE))
        assertEquals(5, garage.bolts)
        assertEquals(0, garage.level(Part.ENGINE))
    }

    @Test fun `a finished part has no price`() {
        val garage = Garage(MemoryStore(10_000))
        repeat(Part.BOOST.levels) { assertTrue(garage.buy(Part.BOOST)) }
        assertNull(garage.price(Part.BOOST))
        assertFalse(garage.buy(Part.BOOST))
    }

    @Test fun `every upgrade improves the machine`() {
        val garage = Garage(MemoryStore(10_000))
        val before = garage.playerSpec()
        for (part in Part.entries) garage.buy(part)
        val after = garage.playerSpec()
        assertTrue(after.topSpeed > before.topSpeed)
        assertTrue(after.bite > before.bite)
        assertTrue(after.armour > before.armour)
        assertTrue(after.boostSeconds > before.boostSeconds)
    }
}
