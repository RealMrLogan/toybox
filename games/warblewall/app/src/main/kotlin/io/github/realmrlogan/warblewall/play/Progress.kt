package io.github.realmrlogan.warblewall.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** A set of tiles, each with an instrument of its own. Won with stars. Saved by its place in the list, so only add at the end. */
enum class Glaze(val title: String, val voice: String, val stars: Int) {
    COBALT("Cobalt", "Piano", 0), LEMON("Lemon", "Music box", 5), POPPY("Poppy", "Guitar", 12), FERN("Fern", "Marimba", 20), TIDE("Tide", "Harp", 30),
    PLUM("Plum", "Glass", 42), COPPER("Copper", "Bells", 56), PIXEL("Pixel", "Bleeps", 72), PAWS("Paws", "Cats", 90), RAINBOW("Rainbow", "Orchestra", 120),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    private fun name(s: Song, encore: Boolean) = if (encore) "encore${s.index}" else "stars${s.index}"

    /** Bits: 1 played to the end, 2 without a slip, 4 on the gold line. */
    fun stars(s: Song, encore: Boolean = false) = store.get(name(s, encore)) and 7
    fun starCount(s: Song, encore: Boolean = false) = Integer.bitCount(stars(s, encore))
    val allStars get() = Song.ALL.sumOf { starCount(it) + starCount(it, true) }

    fun awake(b: Bird) = stars(Song.ALL.first { it.bird == b }) != 0
    val birds get() = Song.ALL.count { stars(it) != 0 }

    /** The first two songs that haven't been played yet are both open, so that one that is too hard can wait. */
    fun open(s: Song, encore: Boolean = false): Boolean = if (encore) encoreOpen else stars(s) != 0 || Song.ALL.take(s.index).count { stars(it) == 0 } <= 1 && (s.index == 0 || birds > 0)

    /** The song to play next: the first that isn't done, then the first encore, then the last. */
    val furthest get() = Song.ALL.firstOrNull { stars(it) == 0 } ?: Song.ALL.firstOrNull { stars(it, true) == 0 } ?: Song.ALL.last()
    val encoreOpen get() = birds == Song.ALL.size
    val longOpen get() = (0 until PER_HALL).all { stars(Song.ALL[it]) != 0 }

    /** Lost tries in a row. Each makes the next one a little slower, so nobody stays stuck. */
    fun tries(s: Song, encore: Boolean = false) = store.get("tries" + name(s, encore))

    /** Keeps what a run has earned, and returns the glazes that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Glaze> {
        val s = run.song
        if (s == null) { if (run.played > best) best = run.played; return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        store.set(name(s, run.encore), stars(s, run.encore) or run.stars)
        store.set("tries" + name(s, run.encore), if (run.won) 0 else tries(s, run.encore) + 1)
        val after = allStars
        return Glaze.entries.filter { it.stars in before + 1..after }
    }

    /** Most tiles in the Long Song. */
    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(g: Glaze) = allStars >= g.stars
    var glaze: Glaze
        get() = (Glaze.entries.getOrNull(store.get("glaze")) ?: Glaze.COBALT).takeIf(::owns) ?: Glaze.COBALT
        set(g) { if (owns(g)) store.set("glaze", g.ordinal) }
    /** Halls whose new tile has been explained. */
    fun shown(h: Hall) = store.get("shown") shr h.ordinal and 1 == 1
    fun show(h: Hall) = store.set("shown", store.get("shown") or (1 shl h.ordinal))
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
