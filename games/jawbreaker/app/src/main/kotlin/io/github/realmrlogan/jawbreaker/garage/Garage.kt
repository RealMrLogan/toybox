package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Spec
import io.github.realmrlogan.jawbreaker.run.specOf

enum class Part(val title: String, val hint: String) {
    ENGINE("Engine", "Go faster"),
    JAW("Jaw", "Bite harder"),
    ARMOUR("Armour", "Take more hits"),
    BOOST("Boost", "Burn for longer"),
}

/** Where progress is kept. */
interface GarageStore {
    var bolts: Int
    fun level(part: Part): Int
    fun setLevel(part: Part, level: Int)
    fun stars(track: Int): Int
    fun setStars(track: Int, stars: Int)
    /** Losses in a row on a track. */
    fun losses(track: Int): Int
    fun setLosses(track: Int, losses: Int)
    var hopperChosen: Boolean
    var muted: Boolean
}

/** The upgrade rules: what a level costs and what it does. */
class Garage(private val store: GarageStore) {
    val bolts get() = store.bolts
    fun level(part: Part) = store.level(part).coerceIn(0, MAX_LEVEL)

    fun levels() = Part.entries.associateWith { level(it) }

    /** Price of the next level, or null when the part is finished. */
    fun price(part: Part) = PRICES.getOrNull(level(part))
    fun canBuy(part: Part) = price(part)?.let { it <= bolts } ?: false

    fun buy(part: Part): Boolean {
        val price = price(part) ?: return false
        if (price > bolts) return false
        store.bolts -= price
        store.setLevel(part, level(part) + 1)
        return true
    }

    fun earn(amount: Int) { store.bolts += amount }

    fun playerSpec(ride: Kind = Kind.BREAKER): Spec {
        val base = specOf(ride)
        return base.copy(
            topSpeed = base.topSpeed + 0.7f * level(Part.ENGINE),
            pull = base.pull + 0.8f * level(Part.ENGINE),
            bite = base.bite + 5f * level(Part.JAW),
            armour = base.armour + 25f * level(Part.ARMOUR),
            boost = base.boost + 1f * level(Part.BOOST),
            boostSeconds = base.boostSeconds + 0.4f * level(Part.BOOST),
        )
    }

    companion object {
        private val PRICES = intArrayOf(30, 60, 110, 180, 280)
        val MAX_LEVEL = PRICES.size
    }
}
