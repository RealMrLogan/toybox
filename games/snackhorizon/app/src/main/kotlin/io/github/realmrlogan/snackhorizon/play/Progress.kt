package io.github.realmrlogan.snackhorizon.play

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Where progress is kept between runs: whole numbers by name. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/**
 * Looks for the player's ring; never a change to speed or size. [model] is its file, [glow] its light on the ground.
 * It costs [price] stardust, or is the prize for a full [page] of the collection book.
 */
enum class Skin(val title: String, val model: String, val glow: Int, val price: Int, val page: Stage? = null) {
    EMBER("Ember", "ring", 0xFFB347, 0),
    FROST("Frost", "ring-frost", 0x8FE3FF, 60),
    PETAL("Petal", "ring-petal", 0xFF9CCB, 120),
    SLIME("Slime", "ring-slime", 0x9BE84F, 200),
    TWIN("Twin", "ring-twin", 0xB79CFF, 300),
    STAR("Star", "ring-star", 0xFFE066, 450),
    VILLAGE("Village", "ring-town", 0x9BE27A, 0, Stage.TOWN),
    SKYLINE("Skyline", "ring-city", 0xFFD84D, 0, Stage.CITY),
    GLOBE("Globe", "ring-world", 0x6FC8FF, 0, Stage.WORLD),
    ORBIT("Orbit", "ring-solar", 0xFFC27A, 0, Stage.SOLAR),
    SPIRAL("Spiral", "ring-galaxy-prize", 0xC79CFF, 0, Stage.GALAXY),
    BLOCKS("Blocks", "ring-playroom", 0xFF8A6B, 0, Stage.PLAYROOM),
    WAVE("Wave", "ring-sea", 0x8FF0E0, 0, Stage.SEA),
    CANE("Candy cane", "ring-candy", 0xFF9CD6, 0, Stage.CANDY),
    ;

    companion object {
        val SHOP = entries.filter { it.page == null }
        fun prizeOf(s: Stage) = entries.first { it.page == s }
    }
}

/** The three stars of a stage, as bits. */
object Star {
    const val OUTGREW = 1
    const val QUICK = 2     // with QUICK_S or more on the clock
    const val BIG_BITE = 4  // swallowed a rival on the way
}

const val QUICK_S = 25f

private const val HELP_S = 10f
private const val MOST_HELP_S = 30f

/** What the player has earned. Nothing here can be lost or bought with real money. */
class Progress(private val store: ProgressStore) {
    /** The furthest stage of the journey. */
    val reached: Stage get() = Stage.entries[store.get("reached").coerceIn(0, Stage.GALAXY.ordinal)]
    val dust get() = store.get("dust")
    val skin: Skin get() = Skin.entries.getOrElse(store.get("skin")) { Skin.EMBER }.takeIf(::owns) ?: Skin.EMBER
    var muted by flag("muted")
    var musicOff by flag("music_off")

    fun unlocked(s: Stage) = if (s.sideTrip) allStars >= s.starsNeeded else s <= reached
    fun reach(s: Stage) { if (!s.sideTrip && s > reached) store.set("reached", s.ordinal) }

    val allStars get() = Stage.entries.sumOf(::stars)
    fun stars(s: Stage) = Integer.bitCount(store.get("stars_${s.name}"))

    /** For outgrowing [s]. */
    fun award(s: Stage, stars: Int) {
        add("stars_${s.name}", stars)
        store.set("missed_${s.name}", 0)
    }

    /** Running out of time twice in a row on a stage starts to buy more of it, until the stage is outgrown. */
    fun miss(s: Stage) = store.set("missed_${s.name}", store.get("missed_${s.name}") + 1)
    fun help(s: Stage) = ((store.get("missed_${s.name}") - 1) * HELP_S).coerceIn(0f, MOST_HELP_S)

    fun earn(amount: Int) = store.set("dust", dust + amount)

    // ---- The collection book

    fun tasted(k: Kind) = store.get("tasted_${k.stage.name}") shr k.spot and 1 == 1
    fun found(s: Stage) = s.kinds.count(::tasted)
    fun full(s: Stage) = found(s) == s.kinds.size

    /** Writes the [kinds] of a stage, as bits, into the book. Returns the ones that are new. */
    fun taste(s: Stage, kinds: Int): Int = add("tasted_${s.name}", kinds)

    // ---- Rings

    fun owns(s: Skin) = when {
        s.page != null -> full(s.page)
        else -> s.price == 0 || store.get("owns_${s.name}") != 0
    }

    /** Puts [s] on, buying it first if needed. False if it isn't earned, or there isn't enough stardust. */
    fun wear(s: Skin): Boolean {
        if (!owns(s)) {
            if (s.page != null || dust < s.price) return false
            store.set("dust", dust - s.price)
            store.set("owns_${s.name}", 1)
        }
        store.set("skin", s.ordinal)
        return true
    }

    /** Sets [bits] in a stored number. Returns those that weren't set before. */
    private fun add(name: String, bits: Int): Int {
        val before = store.get(name)
        val fresh = bits and before.inv()
        if (fresh != 0) store.set(name, before or bits)
        return fresh
    }

    private fun flag(name: String) = object : ReadWriteProperty<Progress, Boolean> {
        override fun getValue(thisRef: Progress, property: KProperty<*>) = store.get(name) != 0
        override fun setValue(thisRef: Progress, property: KProperty<*>, value: Boolean) = store.set(name, if (value) 1 else 0)
    }
}
