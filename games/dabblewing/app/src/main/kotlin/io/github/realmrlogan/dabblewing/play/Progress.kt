package io.github.realmrlogan.dabblewing.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What colour Dab is painted. Won with stars, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Coat(val title: String, val stars: Int) {
    ACORN("Acorn", 0), MOSS("Moss", 8), PLUM("Plum", 18), RIVER("River", 32), ROBIN("Robin", 48), SPECKLE("Speckle", 66),
    TIGER("Tiger", 86), STORM("Storm", 108), PEACH("Peach", 132), KOI("Koi", 160), PEACOCK("Peacock", 210), RAINBOW("Rainbow", 270),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    private fun name(what: String, l: Level) = "${if (l.moon) "moon" else ""}$what${l.index}"
    /** Bits: 1 home before the rain, 2 all three suns, 4 enough painted. */
    fun stars(l: Level) = if (l.endless) 0 else store.get(name("stars", l)) and 7
    fun starCount(l: Level) = Integer.bitCount(stars(l))
    /** The suns found so far, one bit each. They add up over several runs. */
    fun suns(l: Level) = if (l.endless) 0 else store.get(name("suns", l)) and 7
    /** The most of a level ever painted, out of 100. */
    fun painted(l: Level) = if (l.endless) 0 else store.get(name("painted", l)).coerceIn(0, 100)
    val allStars get() = Level.ALL.sumOf(::starCount) + Level.MOON.sumOf(::starCount)

    /** The moonlit hills open once the rain has been beaten. */
    val moonOpen get() = stars(Level.ALL.last()) != 0
    val endlessOpen get() = stars(Level.ALL[PER_PLACE - 1]) != 0
    fun open(l: Level) = when { l.endless -> endlessOpen; l.index == 0 -> !l.moon || moonOpen; else -> stars((if (l.moon) Level.MOON else Level.ALL)[l.index - 1]) != 0 }

    /** The level to play next: the first that isn't done, by day and then by moonlight, or the last. */
    val furthest get() = Level.ALL.firstOrNull { stars(it) == 0 } ?: Level.MOON.firstOrNull { stars(it) == 0 } ?: Level.MOON.last()

    /** Lost tries in a row. They slow the rain down, so nobody stays stuck. */
    fun tries(l: Level) = if (l.endless) 0 else store.get(name("tries", l))

    /** Keeps what a run has earned so far, and returns the coats that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Coat> {
        val l = run.level
        for (k in FoeKind.entries) if (run.popped[k.ordinal] > 0) { store.set("met${k.ordinal}", (met(k) + run.popped[k.ordinal]).coerceAtMost(99_999)); run.popped[k.ordinal] = 0 }
        if (l.endless) { if (run.far.toInt() > best) best = run.far.toInt(); return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        if (run.won) { store.set(name("suns", l), suns(l) or run.suns); if (run.percent > painted(l)) store.set(name("painted", l), run.percent) }
        store.set(name("stars", l), stars(l) or run.stars or if (run.won && suns(l) == 7) 2 else 0)
        store.set(name("tries", l), if (run.won) 0 else tries(l) + 1)
        val after = allStars
        return Coat.entries.filter { it.stars in before + 1..after }
    }

    fun met(k: FoeKind) = store.get("met${k.ordinal}")
    /** The furthest on the Long Way. */
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(c: Coat) = allStars >= c.stars
    var coat: Coat
        get() = (Coat.entries.getOrNull(store.get("coat")) ?: Coat.ACORN).takeIf(::owns) ?: Coat.ACORN
        set(c) { if (owns(c)) store.set("coat", c.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
