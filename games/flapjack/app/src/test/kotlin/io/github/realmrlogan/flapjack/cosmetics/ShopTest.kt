package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot

import io.github.realmrlogan.flapjack.Hat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class MemoryStore(var saved: Profile = Profile()) : ProfileStore {
    override fun load() = saved
    override fun save(p: Profile) { saved = p }
}

class ShopTest {
    private val mint = Catalog.all.first { it.id == "char_mint" }
    private val berry = Catalog.all.first { it.id == "char_berry" }

    @Test fun catalogHasAFreeDefaultPerSlotAndUniqueIds() {
        for (s in Slot.entries) assertEquals(0, Catalog.all.first { it.slot == s }.price)
        assertEquals(Catalog.all.size, Catalog.all.map { it.id }.toSet().size)
    }

    @Test fun onlyHatsHaveAHatShapeAndTheFreeHatIsNone() {
        for (c in Catalog.all) assertEquals(c.id, c.slot == Slot.HAT && c.price > 0, c.hat != Hat.NONE)
        assertEquals(Hat.NONE, Shop(MemoryStore()).equipped(Slot.HAT).hat)
    }

    @Test fun everySlotHasTwentyItemsAtTheSameRisingPrices() {
        val ladder = Catalog.all.filter { it.slot == Slot.BODY }.map { it.price }
        assertEquals(20, ladder.size)
        assertEquals(ladder.distinct().sorted(), ladder)
        for (s in Slot.entries) assertEquals(s.title, ladder, Catalog.all.filter { it.slot == s }.map { it.price })
    }

    @Test fun newPlayerWearsTheDefaults() {
        val shop = Shop(MemoryStore())
        for (s in Slot.entries) assertEquals(0, shop.equipped(s).price)
    }

    @Test fun buyingSpendsEquipsAndSaves() {
        val store = MemoryStore(Profile(coins = mint.price + 2))
        val shop = Shop(store)
        assertTrue(shop.buy(mint))
        assertEquals(2, shop.coins)
        assertTrue(shop.isEquipped(mint))
        assertEquals(Profile(2, setOf(mint.id), mapOf(Slot.BODY to mint.id)), store.saved)
    }

    @Test fun cannotBuyWithoutEnoughCoins() {
        val store = MemoryStore(Profile(coins = 5))
        assertFalse(Shop(store).buy(mint))
        assertEquals(Profile(coins = 5), store.saved)
    }

    @Test fun cannotBuyTwice() {
        val shop = Shop(MemoryStore(Profile(coins = 1000, owned = setOf(mint.id))))
        assertFalse(shop.buy(mint))
        assertEquals(1000, shop.coins)
    }

    @Test fun cannotEquipWhatYouDoNotOwn() {
        val shop = Shop(MemoryStore())
        assertFalse(shop.equip(berry))
        assertEquals("char_sunny", shop.equipped(Slot.BODY).id)
    }

    @Test fun staleSavedChoiceFallsBackToDefault() {
        val shop = Shop(MemoryStore(Profile(equipped = mapOf(Slot.BODY to "gone"), owned = setOf("gone"))))
        assertEquals("char_sunny", shop.equipped(Slot.BODY).id)
    }

    @Test fun addCoinsIgnoresNothing() {
        val store = MemoryStore()
        val shop = Shop(store)
        shop.addCoins(0)
        shop.addCoins(3)
        assertEquals(3, store.saved.coins)
    }
}
