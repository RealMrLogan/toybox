package io.github.realmrlogan.sparklode.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** How the stones are cut. Won with stars, and only for looks: the outlines stay the same. Saved by its place in the list, so only add at the end. */
enum class Cut(val title: String, val stars: Int) { BRILLIANT("Brilliant", 0), SEAGLASS("Sea glass", 24), GILDED("Gilded", 60), STARLIT("Starlit", 104) }

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 won, 2 with moves to spare, 4 enough powers set off. */
    fun stars(l: Level) = if (l.endless) 0 else store.get("stars${l.index}") and 7
    fun starCount(l: Level) = Integer.bitCount(stars(l))
    val allStars get() = Level.ALL.sumOf(::starCount)

    fun open(l: Level) = when {
        l === Level.DEEP -> stars(Level.ALL[DEEP_AFTER - 1]) != 0
        l === Level.QUIET -> stars(Level.ALL[QUIET_AFTER - 1]) != 0
        else -> l.index == 0 || stars(Level.ALL[l.index - 1]) != 0
    }

    /** The level to play next: the first that isn't won, or the last. */
    val furthest get() = Level.ALL.firstOrNull { stars(it) == 0 } ?: Level.ALL.last()
    val won get() = Level.ALL.count { stars(it) != 0 }

    /** Lost tries in a row. Each gives the next one more moves, so nobody stays stuck. */
    fun tries(l: Level) = if (l.endless) 0 else store.get("tries${l.index}")

    fun has(t: Treasure) = store.get("found${t.name}") != 0
    val treasures get() = Treasure.entries.count(::has)

    /** Keeps what a run has earned so far, and returns the cuts that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Cut> {
        val l = run.level
        if (run.found) l.treasure?.let { store.set("found${it.name}", 1) }
        if (l === Level.DEEP) { if (run.depth > deepest) deepest = run.depth; return emptyList() }
        // A level counts as won when its goal is met, though the finale may still be on.
        if (l.endless || run.paid || !run.over && !run.won) return emptyList()
        run.paid = true
        val before = allStars
        store.set("stars${l.index}", stars(l) or run.stars)
        store.set("tries${l.index}", if (run.won) 0 else tries(l) + 1)
        val after = allStars
        return Cut.entries.filter { it.stars in before + 1..after }
    }

    /** Rows down in the Deep, at best. */
    var deepest get() = store.get("deepest"); private set(v) = store.set("deepest", v)
    fun owns(c: Cut) = allStars >= c.stars
    var cut: Cut
        get() = (Cut.entries.getOrNull(store.get("cut")) ?: Cut.BRILLIANT).takeIf(::owns) ?: Cut.BRILLIANT
        set(c) { if (owns(c)) store.set("cut", c.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)

    companion object { const val DEEP_AFTER = 8; const val QUIET_AFTER = 3 }
}
