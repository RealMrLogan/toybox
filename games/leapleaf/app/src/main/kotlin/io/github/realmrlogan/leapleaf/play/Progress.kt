package io.github.realmrlogan.leapleaf.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What Tuck is cut from. Won with stars, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Paper(val title: String, val stars: Int) {
    LEAF("Leaf", 0), GINGHAM("Gingham", 8), MAP("Map", 18), CANDY("Candy", 32), COMIC("Comic", 48), WAVES("Waves", 66),
    MUSIC("Music", 86), BLOSSOM("Blossom", 108), GALAXY("Galaxy", 132), GOLD("Gold leaf", 160), PATCHWORK("Patchwork", 220), RAINBOW("Rainbow", 300),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    private fun name(what: String, p: Page) = "${if (p.back) "back" else ""}$what${p.index}"
    /** Bits: 1 to the top, 2 all three scraps, 4 no heart lost. */
    fun stars(p: Page) = if (p.endless) 0 else store.get(name("stars", p)) and 7
    fun starCount(p: Page) = Integer.bitCount(stars(p))
    /** The gold scraps found so far, one bit each. They add up over several climbs. */
    fun scraps(p: Page) = if (p.endless) 0 else store.get(name("scraps", p)) and 7
    val allStars get() = Page.ALL.sumOf(::starCount) + Page.BACK.sumOf(::starCount)

    /** The back of the book opens once the front has been read. */
    val backOpen get() = stars(Page.ALL.last()) != 0
    val endlessOpen get() = stars(Page.ALL[PER_CHAPTER - 1]) != 0
    fun open(p: Page) = when { p.endless -> endlessOpen; p.index == 0 -> !p.back || backOpen; else -> stars((if (p.back) Page.BACK else Page.ALL)[p.index - 1]) != 0 }

    /** The page to play next: the first that isn't done, front then back, or the last. */
    val furthest get() = Page.ALL.firstOrNull { stars(it) == 0 } ?: Page.BACK.firstOrNull { stars(it) == 0 } ?: Page.BACK.last()

    /** Lost tries in a row. They bring more hearts, so nobody stays stuck. */
    fun tries(p: Page) = if (p.endless) 0 else store.get(name("tries", p))

    /** Keeps what a run has earned so far, and returns the papers that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Paper> {
        val p = run.page
        for (k in FoeKind.entries) if (run.stomped[k.ordinal] > 0) { store.set("met${k.ordinal}", (met(k) + run.stomped[k.ordinal]).coerceAtMost(99_999)); run.stomped[k.ordinal] = 0 }
        if (p.endless) { if (run.high.toInt() > best) best = run.high.toInt(); return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        if (run.won) store.set(name("scraps", p), scraps(p) or run.scraps)
        store.set(name("stars", p), stars(p) or run.stars or if (run.won && scraps(p) == 7) 2 else 0)
        store.set(name("tries", p), if (run.won) 0 else tries(p) + 1)
        val after = allStars
        return Paper.entries.filter { it.stars in before + 1..after }
    }

    fun met(k: FoeKind) = store.get("met${k.ordinal}")
    /** The highest on the endless scroll. */
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(p: Paper) = allStars >= p.stars
    var paper: Paper
        get() = (Paper.entries.getOrNull(store.get("paper")) ?: Paper.LEAF).takeIf(::owns) ?: Paper.LEAF
        set(p) { if (owns(p)) store.set("paper", p.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
