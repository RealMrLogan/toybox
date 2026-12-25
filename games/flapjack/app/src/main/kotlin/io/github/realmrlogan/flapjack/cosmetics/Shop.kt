package io.github.realmrlogan.flapjack.cosmetics

import io.github.realmrlogan.flapjack.Slot
import io.github.realmrlogan.flapjack.Cosmetic

/** Everything the player keeps between runs. */
data class Profile(
    val coins: Int = 0,
    val owned: Set<String> = emptySet(),
    val equipped: Map<Slot, String> = emptyMap(),
)

/** Port: where the profile is kept. The shop rules don't know it's SharedPreferences. */
interface ProfileStore {
    fun load(): Profile
    fun save(p: Profile)
}

/** Wallet, store and wardrobe rules. Every change is saved straight away. */
class Shop(private val store: ProfileStore, private val catalog: List<Cosmetic> = Catalog.all) {
    var profile = store.load(); private set
    val coins get() = profile.coins

    fun owns(c: Cosmetic) = c.price == 0 || c.id in profile.owned

    /** Saved choice if it's still valid (an item may have been removed from the catalog), else the slot default. */
    fun equipped(slot: Slot): Cosmetic =
        catalog.firstOrNull { it.slot == slot && it.id == profile.equipped[slot] && owns(it) }
            ?: catalog.first { it.slot == slot }

    fun isEquipped(c: Cosmetic) = equipped(c.slot).id == c.id

    /** Buys and equips. False if already owned or too expensive. */
    fun buy(c: Cosmetic): Boolean {
        if (owns(c) || coins < c.price) return false
        update(profile.copy(coins = coins - c.price, owned = profile.owned + c.id, equipped = profile.equipped + (c.slot to c.id)))
        return true
    }

    fun equip(c: Cosmetic): Boolean {
        if (!owns(c)) return false
        update(profile.copy(equipped = profile.equipped + (c.slot to c.id)))
        return true
    }

    fun addCoins(n: Int) {
        if (n > 0) update(profile.copy(coins = coins + n))
    }

    private fun update(p: Profile) {
        profile = p
        store.save(p)
    }
}
