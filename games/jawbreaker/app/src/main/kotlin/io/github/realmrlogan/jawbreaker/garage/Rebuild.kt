package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Spec

/** What a rebuild leaves behind for good. The same one can be picked again and again. Saved by name. */
enum class Keepsake(val title: String, val about: String, internal val fit: (Spec, Int) -> Spec) {
    TEETH("Old teeth", "Bites +8%", { s, n -> s.copy(bite = s.bite * (1 + 0.08f * n)) }),
    PLATE("Deep plate", "Armour +8%", { s, n -> s.copy(armour = s.armour * (1 + 0.08f * n)) }),
    TANK("Hot tank", "Boost lasts +10%", { s, n -> s.copy(boostSeconds = s.boostSeconds * (1 + 0.1f * n)) }),
    SCRAP("Rich scrap", "Bolts +15%", { s, n -> s.copy(rich = s.rich * (1 + 0.15f * n)) }),
    CHARGE("Spare charge", "Gadget +1", { s, n -> s.copy(charges = s.charges + n) }),
    ROOF("Tough roof", "Crashes hurt a third less", { s, n -> s.copy(roof = s.roof * Math.pow(0.67, n.toDouble()).toFloat()) }),
}

/**
 * The way on for a player who owns every upgrade: trade all of them in for a [Keepsake] and climb again. Stars, machines, bolts and
 * cosmetics stay. Every track pays out once more in each [rank], and its hunters are a little tougher.
 */
class Rebuild(private val store: GarageStore, private val garage: Garage) {
    /** How often the machine was rebuilt. */
    val rank get() = store.rank
    val fullParts get() = Part.entries.count { garage.level(it) == it.levels }
    val ready get() = fullParts == Part.entries.size
    fun kept(it: Keepsake) = store.keepsake(it)

    fun rebuild(pick: Keepsake): Boolean {
        if (!ready) return false
        for (p in Part.entries) { store.setFull(p); store.setLevel(p, 0) }
        store.setKeepsake(pick, kept(pick) + 1)
        store.rank++
        return true
    }

    /** What the hunters of a track are multiplied with. */
    val tougher get() = 1 + TOUGHER * rank
    /** Whether [track] still has its bonus for this rank. */
    fun pays(track: Int) = rank > store.paidRank(track)
    fun pay(track: Int) = store.setPaidRank(track, rank)

    private companion object { const val TOUGHER = 0.08f }
}
