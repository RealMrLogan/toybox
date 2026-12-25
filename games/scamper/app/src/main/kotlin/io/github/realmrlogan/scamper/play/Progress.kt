package io.github.realmrlogan.scamper.play

/** Where progress is kept between runs: whole numbers by name. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

private const val HELP_AFTER = 2 // falls on one trail

/** What the player has earned. Nothing here can be lost or bought with real money. */
class Progress(private val store: ProgressStore) {
    var muted: Boolean by flag("muted")
    /** Sound effects without music. */
    var noMusic: Boolean by flag("no_music")
    var gentle: Boolean by flag("gentle")
    val coins get() = store.get("coins")
    /** The furthest Wild Run, in metres. */
    val best get() = store.get("best")

    // ---- Trails and stars

    /** The stars won on [t], as [Star] bits. */
    fun stars(t: Trail) = store.get("stars_${t.index}")
    val allStars get() = Trail.ALL.sumOf { Integer.bitCount(stars(it)) }
    private fun finished(t: Trail) = stars(t) and Star.FLAG != 0

    /** Open once the trail before it is finished and, for a new zone, there are stars enough. */
    fun open(t: Trail): Boolean {
        val before = Trail.ALL.getOrNull(t.index - 1) ?: return true
        return finished(before) && allStars >= t.zone.needs
    }

    /** The trail to offer first: the furthest one open. */
    val furthest get() = Trail.ALL.last(::open)

    val wildOpen get() = finished(Trail(Zone.JUNGLE, TRAILS_PER_ZONE - 1))

    /** How often [t] has beaten the player since the last time it was finished. */
    private fun falls(t: Trail) = store.get("falls_${t.index}")
    fun fell(t: Trail) = store.set("falls_${t.index}", falls(t) + 1)

    /** Whether the next try at [t] starts with a bubble, so nobody stays stuck. */
    fun helps(t: Trail) = falls(t) >= HELP_AFTER

    /** Keeps the stars of a finished run. Those already won stay won. */
    fun award(t: Trail, stars: Int) {
        if (stars == 0) return
        store.set("stars_${t.index}", stars(t) or stars)
        store.set("falls_${t.index}", 0)
    }

    /** True if [metres] is a new best. */
    fun ran(metres: Int): Boolean {
        if (metres <= best) return false
        store.set("best", metres)
        return true
    }

    // ---- Coins and animals

    fun earn(amount: Int) = store.set("coins", coins + amount)

    fun owns(r: Runner) = when {
        r == Runner.FOX -> true
        r == Runner.FROG -> wildOpen
        r.stars > 0 -> allStars >= r.stars
        else -> store.get("owns_${r.name}") != 0
    }

    val runner: Runner get() = Runner.entries.getOrElse(store.get("runner")) { Runner.FOX }.takeIf(::owns) ?: Runner.FOX

    /** Picks [r], buying it first if needed. False if it can't be had yet. */
    fun pick(r: Runner): Boolean {
        if (!owns(r)) {
            if (r.price == 0 || coins < r.price) return false
            store.set("coins", coins - r.price)
            store.set("owns_${r.name}", 1)
        }
        store.set("runner", r.ordinal)
        return true
    }

    // ---- Hats

    fun owns(h: Hat) = if (h.stars > 0) allStars >= h.stars else store.get("owns_hat_${h.name}") != 0

    /** What the animal wears, or null. */
    val hat: Hat? get() = Hat.entries.getOrNull(store.get("hat") - 1)?.takeIf(::owns)

    /** Puts [h] on, buying it first if needed, or takes the hat off. False if it can't be had yet. */
    fun wear(h: Hat?): Boolean {
        if (h != null && !owns(h)) {
            if (h.price == 0 || coins < h.price) return false
            store.set("coins", coins - h.price)
            store.set("owns_hat_${h.name}", 1)
        }
        store.set("hat", if (h == null) 0 else h.ordinal + 1)
        return true
    }

    private fun flag(name: String) = object : kotlin.properties.ReadWriteProperty<Progress, Boolean> {
        override fun getValue(thisRef: Progress, property: kotlin.reflect.KProperty<*>) = store.get(name) != 0
        override fun setValue(thisRef: Progress, property: kotlin.reflect.KProperty<*>, value: Boolean) = store.set(name, if (value) 1 else 0)
    }
}
