package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WardrobeTest {
    private val store = MemoryStore()
    private val garage = Garage(store)
    private val career = Career(store, garage)
    private val wardrobe = career.wardrobe

    @Test fun `there is plenty to wear and every place starts with one thing for free`() {
        assertTrue(Wardrobe.all.size >= 70)
        for (slot in Slot.entries) {
            assertEquals(1, Wardrobe.of(slot).count(wardrobe::owns))
            assertTrue(slot.title, Wardrobe.of(slot).size <= 15) // as many as fit on its page
            assertEquals(Wardrobe.of(slot).size, Wardrobe.of(slot).map { it.title }.toSet().size)
        }
        assertEquals(Look(), wardrobe.look)
    }

    @Test fun `filling a part opens its own cosmetic for good`() {
        assertEquals(Part.entries.size, Part.entries.map(Wardrobe::of).toSet().size)
        garage.earn(100_000)
        for (part in Part.entries) {
            val prize = Wardrobe.of(part)
            repeat(part.levels) { assertFalse(wardrobe.owns(prize)); assertTrue(garage.buy(part)) }
            assertTrue(part.title, wardrobe.owns(prize))
            store.setLevel(part, 0) // even if the part is ever taken off again
            assertTrue(part.title, wardrobe.owns(prize))
        }
    }

    @Test fun `a part that was full before cosmetics came counts too`() {
        store.setLevel(Part.JAW, Part.JAW.levels)
        assertTrue(wardrobe.owns(Teeth.SHARK))
    }

    @Test fun `only what is owned can be worn`() {
        wardrobe.wear(Hat.CROWN); wardrobe.wear(Coat.RED)
        assertEquals(Look(), wardrobe.look)
        assertFalse(wardrobe.buy(Hat.SIREN))
        garage.earn(260)
        assertTrue(wardrobe.buy(Hat.SIREN))
        assertFalse(wardrobe.buy(Hat.SIREN))
        assertEquals(10, garage.bolts)
        store.setGears(0, 7); wardrobe.wear(Coat.RED)
        assertEquals(Look(coat = Coat.RED, hat = Hat.SIREN), wardrobe.look)
    }

    @Test fun `every kind of goal opens something`() {
        for (i in 0 until Worlds.size) { store.setStars(i, 3); store.setGears(i, 7); store.setCrown(i) }
        store.farthest = 5000; store.scrapTier = ScrapRun.TIERS; store.rank = 4; store.setWon(false, 1, 14); store.setWon(true, 1, 2)
        for (part in Part.entries) store.setFull(part)
        assertEquals(Wardrobe.all.filter { it.need !is Need.Bolts }.toSet(), (wardrobe.owned).toSet())
    }

    @Test fun `new things are marked until the player has looked`() {
        assertFalse(wardrobe.hasNew(Slot.MARK))
        store.setStars(Worlds.TRACKS - 1, 1) // the first boss
        assertTrue(wardrobe.hasNew(Slot.MARK))
        wardrobe.look(Slot.MARK)
        assertFalse(wardrobe.hasNew(Slot.MARK))
    }
}
