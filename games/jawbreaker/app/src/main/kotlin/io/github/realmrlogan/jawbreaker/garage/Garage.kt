package io.github.realmrlogan.jawbreaker.garage

import io.github.realmrlogan.jawbreaker.run.Kind
import io.github.realmrlogan.jawbreaker.run.Spec
import io.github.realmrlogan.jawbreaker.run.specOf

private val BIG = intArrayOf(30, 60, 110, 180, 280, 400, 540, 700, 880, 1100)
private val SMALL = intArrayOf(80, 160, 300, 500, 800)
private val LATE = intArrayOf(400, 800, 1400, 2200, 3200)

/** What can be upgraded. Levels are saved under these names, so none may be renamed. */
enum class Part(val title: String, val hint: String, /** What each level costs. */ internal val prices: IntArray) {
    ENGINE("Engine", "Go faster", BIG),
    JAW("Jaw", "Bite harder", BIG),
    ARMOUR("Armour", "Tougher shell", BIG),
    BOOST("Boost", "Burn longer", BIG),
    TYRES("Tyres", "Grip and flip", SMALL),
    SCOOP("Scoop", "Pull bolts in", SMALL),
    WELDER("Welder", "Meals fix you", SMALL),
    GADGET("Gadget", "Ready sooner", SMALL),
    SPIKES("Spikes", "Biters get hurt", LATE),
    PADDING("Padding", "Softer crashes", LATE);

    val levels get() = prices.size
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
    /** Which golden gears were found on a track, one bit for each. */
    fun gears(track: Int): Int
    fun setGears(track: Int, found: Int)
    /** The name of the chosen [io.github.realmrlogan.jawbreaker.run.Gadget] ; null for the first. */
    var gadget: String?
    /** The name of what is worn in a [Slot], what was bought for it, and how many there the player has seen. */
    fun worn(slot: Slot): String?
    fun setWorn(slot: Slot, name: String)
    fun bought(slot: Slot, name: String): Boolean
    fun setBought(slot: Slot, name: String)
    fun seen(slot: Slot): Int
    fun setSeen(slot: Slot, count: Int)
    /** Whether a part has ever been fitted to its last level. */
    fun full(part: Part): Boolean
    fun setFull(part: Part)
    /** How often the machine was rebuilt, how often each keepsake was picked, and the last rank that a track paid out in. */
    var rank: Int
    fun keepsake(it: Keepsake): Int
    fun setKeepsake(it: Keepsake, count: Int)
    fun paidRank(track: Int): Int
    fun setPaidRank(track: Int, rank: Int)
    /** The scrap run that is going on, as [ScrapRun] writes it, and the highest tier won. */
    var scrap: String?
    var scrapTier: Int
    /** The number of the last daily or weekly challenge won, and how many there were. */
    fun lastWon(weekly: Boolean): Long
    fun wins(weekly: Boolean): Int
    fun setWon(weekly: Boolean, number: Long, wins: Int)
    /** The longest endless run, in metres. */
    var farthest: Int
    /** The name of the chosen [Ride]; null before the player has chosen one. */
    var ride: String?
    var muted: Boolean
    /** Whether a track was finished in overdrive. */
    fun crown(track: Int): Boolean
    fun setCrown(track: Int)
    /** The number of the job in a place on the board, and how much of it is done. */
    fun job(place: Int): Int
    fun jobDone(place: Int): Int
    fun setJob(place: Int, job: Int, done: Int)
}

/** The upgrade rules: what a level costs and what it does. */
class Garage(private val store: GarageStore) {
    val bolts get() = store.bolts
    fun level(part: Part) = store.level(part).coerceIn(0, part.levels)

    fun levels() = Part.entries.associateWith { level(it) }

    /** Price of the next level, or null when the part is finished. Every rebuild makes them dearer. */
    fun price(part: Part) = part.prices.getOrNull(level(part))?.let { (it * (1 + DEARER * store.rank)).toInt() }
    fun canBuy(part: Part) = price(part)?.let { it <= bolts } ?: false

    fun buy(part: Part): Boolean {
        val price = price(part) ?: return false
        if (price > bolts) return false
        store.bolts -= price
        store.setLevel(part, level(part) + 1)
        if (level(part) == part.levels) store.setFull(part)
        return true
    }

    /** Whether [part] is at its last level, or was once. Saves from before this was kept only have the level. */
    fun wasFull(part: Part) = store.full(part) || level(part) == part.levels

    fun earn(amount: Int) { store.bolts += amount }

    fun playerSpec(ride: Kind = Kind.BREAKER) = Keepsake.entries.fold(spec(ride, ::level)) { spec, it -> store.keepsake(it).let { n -> if (n > 0) it.fit(spec, n) else spec } }

    companion object {
        const val EARLY_LEVELS = 5
        private const val DEARER = 0.25f // for every rebuild

        /** [ride] with parts of the given levels fitted. */
        fun spec(ride: Kind, level: (Part) -> Int): Spec {
            /** The first five levels count in full. The rest give less engine, so a finished machine still fits the tracks. */
            fun gain(part: Part) = minOf(level(part), EARLY_LEVELS) + maxOf(0, level(part) - EARLY_LEVELS) * if (part == Part.ENGINE) 0.4f else 1f
            val base = specOf(ride)
            return base.copy(
                topSpeed = base.topSpeed + 0.7f * gain(Part.ENGINE),
                pull = base.pull + 0.8f * gain(Part.ENGINE),
                bite = base.bite + 5f * gain(Part.JAW),
                armour = base.armour + 25f * gain(Part.ARMOUR),
                boost = base.boost + 1f * gain(Part.BOOST),
                boostSeconds = base.boostSeconds + 0.4f * gain(Part.BOOST),
                grip = base.grip * (1 + 0.12f * level(Part.TYRES)),
                airSpin = base.airSpin * (1 + 0.05f * level(Part.TYRES)),
                scoop = base.scoop + 0.8f * level(Part.SCOOP),
                repair = base.repair + 5f * level(Part.WELDER),
                spikes = base.spikes + 6f * level(Part.SPIKES),
                padding = 0.09f * level(Part.PADDING),
            )
        }
    }
}
