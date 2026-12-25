package io.github.realmrlogan.snackhorizon.play

/** Where progress is kept between runs: whole numbers by name. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** Looks for the player's ring; never a change to speed or size. [model] is its file, [glow] its light on the ground. */
enum class Skin(val title: String, val model: String, val glow: Int, val price: Int) {
    EMBER("Ember", "ring", 0xFFB347, 0),
    FROST("Frost", "ring-frost", 0x8FE3FF, 60),
    PETAL("Petal", "ring-petal", 0xFF9CCB, 120),
    SLIME("Slime", "ring-slime", 0x9BE84F, 200),
    TWIN("Twin", "ring-twin", 0xB79CFF, 300),
    STAR("Star", "ring-star", 0xFFE066, 450),
}

/** The three stars of a stage, as bits. */
object Star {
    const val OUTGREW = 1
    const val QUICK = 2     // with QUICK_S or more on the clock
    const val BIG_BITE = 4  // swallowed a rival on the way
}

const val QUICK_S = 25f

/** What the player has earned. Nothing here can be lost or bought with real money. */
class Progress(private val store: ProgressStore) {
    val reached: Stage get() = Stage.entries[store.get("reached").coerceIn(0, Stage.entries.lastIndex)]
    val dust get() = store.get("dust")
    val skin: Skin get() = Skin.entries.getOrElse(store.get("skin")) { Skin.EMBER }.takeIf(::owns) ?: Skin.EMBER
    var muted: Boolean
        get() = store.get("muted") != 0
        set(on) = store.set("muted", if (on) 1 else 0)

    fun unlocked(s: Stage) = s <= reached
    fun reach(s: Stage) { if (s > reached) store.set("reached", s.ordinal) }

    fun stars(s: Stage) = Integer.bitCount(store.get(starsOf(s)))
    fun award(s: Stage, stars: Int) = store.set(starsOf(s), store.get(starsOf(s)) or stars)
    private fun starsOf(s: Stage) = "stars_${s.name}"

    fun earn(amount: Int) = store.set("dust", dust + amount)

    fun owns(s: Skin) = s.price == 0 || store.get("owns_${s.name}") != 0

    /** Puts [s] on, buying it first if needed. False if there isn't enough stardust. */
    fun wear(s: Skin): Boolean {
        if (!owns(s)) {
            if (dust < s.price) return false
            store.set("dust", dust - s.price)
            store.set("owns_${s.name}", 1)
        }
        store.set("skin", s.ordinal)
        return true
    }
}
