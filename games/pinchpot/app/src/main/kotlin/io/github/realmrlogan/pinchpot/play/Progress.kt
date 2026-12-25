package io.github.realmrlogan.pinchpot.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** Something from the workbench to bring along, one at a time. Won with stars. Saved by its place in the list, so only add at the end. */
enum class Tool(val title: String, val stars: Int, val does: String) {
    HANDS("Bare hands", 0, "Just you"),
    WARM("Warm water", 6, "Start with 4 more clay"),
    SPONGE("Sponge", 16, "Peeling gives all the clay back"),
    GLAZE("Glaze", 30, "Your clay is a third tougher"),
    MALLET("Long handle", 46, "The mallet is ready sooner"),
    PADDLE("Paddle", 64, "Tubs soften faster"),
    PINS("Spare pins", 84, "Rolling pins come back once"),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    private fun key(l: Level, hard: Boolean) = if (hard) "hard${l.index}" else "stars${l.index}"
    /** Bits: 1 won, 2 with every rolling pin still there, 4 with hardly any clay lost. */
    fun stars(l: Level, hard: Boolean = false) = if (l.index < 0) 0 else store.get(key(l, hard)) and 7
    fun starCount(l: Level, hard: Boolean = false) = Integer.bitCount(stars(l, hard))
    val allStars get() = Level.ALL.sumOf { starCount(it) + starCount(it, true) }

    fun open(l: Level, hard: Boolean = false) = when { l.index < 0 -> longOpen; hard && !hardOpen -> false; l.index == 0 -> true; else -> stars(Level.ALL[l.index - 1], hard) != 0 }
    /** The level to play next: the first that isn't won, or the last. */
    fun furthest(hard: Boolean = false) = Level.ALL.firstOrNull { stars(it, hard) == 0 } ?: Level.ALL.last()
    val longOpen get() = stars(Level.ALL[PER_PLACE - 1]) != 0
    /** Twice fired: the whole table again, tougher. */
    val hardOpen get() = stars(Level.ALL.last()) != 0

    /** Lost tries in a row. Each makes the next one a little kinder, so nobody stays stuck. */
    fun tries(l: Level) = if (l.index < 0) 0 else store.get("tries${l.index}")

    /** Keeps what a run has earned so far, and returns the tools that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Tool> {
        for (i in run.made.indices) if (run.made[i]) store.set("made$i", 1)
        for (i in run.beaten.indices) if (run.beaten[i] > 0) { store.set("beat$i", (beaten(FoeKind.ALL[i]) + run.beaten[i]).coerceAtMost(99_999)); run.beaten[i] = 0 }
        val l = run.level
        if (l.index < 0) { if (run.wavesStood > best) best = run.wavesStood; return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        if (run.won) store.set(key(l, run.hard), stars(l, run.hard) or run.stars)
        store.set("tries${l.index}", if (run.won) 0 else tries(l) + 1)
        val after = allStars
        return Tool.entries.filter { it.stars in before + 1..after }
    }

    fun made(k: Kind) = store.get("made${k.ordinal}") != 0
    fun beaten(k: FoeKind) = store.get("beat${k.ordinal}")
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(t: Tool) = allStars >= t.stars
    var tool: Tool
        get() = (Tool.entries.getOrNull(store.get("tool")) ?: Tool.HANDS).takeIf(::owns) ?: Tool.HANDS
        set(t) { if (owns(t)) store.set("tool", t.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
