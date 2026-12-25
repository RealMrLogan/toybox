package io.github.realmrlogan.moonmelt.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What the jar is made of. Won with stars, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Tint(val title: String, val stars: Int) {
    CLEAR("Clear", 0), ROSE("Rose", 4), AMBER("Amber", 10), MINT("Mint", 17), COBALT("Cobalt", 25), VIOLET("Violet", 34),
    SUNSET("Sunset", 44), AURORA("Aurora", 55), GOLD("Gold", 67), RAINBOW("Rainbow", 80),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 goal met, 2 within par, 4 streak. */
    fun stars(n: Night) = if (n.index < 0) 0 else store.get("stars${n.index}") and 7
    fun starCount(n: Night) = Integer.bitCount(stars(n))
    val allStars get() = Night.ALL.sumOf(::starCount)

    fun open(n: Night) = if (n.index < 0) longOpen else n.index == 0 || stars(Night.ALL[n.index - 1]) != 0

    /** The night to play next: the first that isn't won, or the last. */
    val furthest get() = Night.ALL.firstOrNull { stars(it) == 0 } ?: Night.ALL.last()
    /** Nights won, which is how full the Moon is. */
    val won get() = Night.ALL.count { stars(it) != 0 }
    val longOpen get() = stars(Night.ALL[PER_PLACE - 1]) != 0

    /** Lost tries in a row. Each makes the next one a little luckier, so nobody stays stuck. */
    fun tries(n: Night) = if (n.index < 0) 0 else store.get("tries${n.index}")

    /**
     * Keeps what a run has earned so far, and returns the tints that it won. Call it whenever the run may be left:
     * everything is paid once.
     */
    fun keep(run: Run): List<Tint> {
        for (g in Glim.ALL) if (run.met[g.ordinal] > 0) store.set("met${g.ordinal}", (met(g) + run.met[g.ordinal]).coerceAtMost(99_999))
        run.met.fill(0)
        val n = run.night
        if (n.index < 0) { if (run.score > best) best = run.score; return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        store.set("stars${n.index}", stars(n) or run.stars)
        store.set("tries${n.index}", if (run.won) 0 else tries(n) + 1)
        val after = allStars
        return Tint.entries.filter { it.stars in before + 1..after }
    }

    fun met(g: Glim) = store.get("met${g.ordinal}")
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(t: Tint) = allStars >= t.stars
    var tint: Tint
        get() = (Tint.entries.getOrNull(store.get("tint")) ?: Tint.CLEAR).takeIf(::owns) ?: Tint.CLEAR
        set(t) { if (owns(t)) store.set("tint", t.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
