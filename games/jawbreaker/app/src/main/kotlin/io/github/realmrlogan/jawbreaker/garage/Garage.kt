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
    /** The name of the chosen [Ride]; null before the player has chosen one. */
    var ride: String?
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
            topSpeed = base.topSpeed + 0.7f * gain(Part.ENGINE),
            pull = base.pull + 0.8f * gain(Part.ENGINE),
            bite = base.bite + 5f * gain(Part.JAW),
            armour = base.armour + 25f * gain(Part.ARMOUR),
            boost = base.boost + 1f * gain(Part.BOOST),
            boostSeconds = base.boostSeconds + 0.4f * gain(Part.BOOST),
        )
    }

    /** The first five levels count in full. The rest give less engine, so a finished machine still fits the tracks. */
    private fun gain(part: Part): Float {
        val level = level(part)
        val late = maxOf(0, level - EARLY_LEVELS)
        return minOf(level, EARLY_LEVELS) + late * if (part == Part.ENGINE) 0.4f else 1f
    }

    companion object {
        private val PRICES = intArrayOf(30, 60, 110, 180, 280, 400, 540, 700, 880, 1100)
        const val EARLY_LEVELS = 5
        val MAX_LEVEL = PRICES.size
    }
}
