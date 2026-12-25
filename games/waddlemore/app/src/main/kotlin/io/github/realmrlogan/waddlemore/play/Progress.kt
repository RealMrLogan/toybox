package io.github.realmrlogan.waddlemore.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What kind of toy the flock is. Won with stars, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Flock(val title: String, val one: String, val stars: Int) {
    DUCK("Ducks", "duck", 0), CHICK("Chicks", "chick", 6), PENGUIN("Penguins", "penguin", 14), PIG("Pigs", "pig", 24), BUNNY("Bunnies", "bunny", 36),
    HEDGEHOG("Hedgehogs", "hedgehog", 50), FROG("Frogs", "frog", 64), ELEPHANT("Elephants", "elephant", 80), DINO("Dinos", "dino", 98), UNICORN("Unicorns", "unicorn", 118),
}

const val PLAYERS = 4

/** What one player keeps. Names never change: older versions saved under them. */
class Player(private val store: ProgressStore, val id: Int) {
    private fun get(name: String) = store.get("p$id$name")
    private fun set(name: String, v: Int) = store.set("p$id$name", v)

    /** False until this player has picked their sums. */
    val begun get() = get("stage") != 0
    /** Every stage keeps its own points, so trying a harder one loses nothing. */
    var stage: Stage
        get() = Stage.entries.getOrNull(get("stage") - 1) ?: Stage.COUNT
        set(s) = set("stage", s.ordinal + 1)
    fun points(s: Stage) = get("points${s.ordinal}")
    fun learner() = Learner(stage, points(stage))

    /** Bits: 1 home, 2 every golden egg, 4 the best way through nearly every gate. */
    fun stars(r: Road) = if (r.endless) 0 else get("stars${r.index}") and 7
    /** The eggs found so far, one bit each. They add up over several runs. */
    fun eggs(r: Road) = if (r.endless) 0 else get("eggs${r.index}") and 7
    /** The most ducks ever brought home. */
    fun most(r: Road) = get("most${r.index}")
    val allStars get() = Road.ALL.sumOf { Integer.bitCount(stars(it)) }
    fun open(r: Road) = if (r.endless) endlessOpen else r.index == 0 || stars(Road.ALL[r.index - 1]) != 0
    val endlessOpen get() = stars(Road.ALL[PER_PLACE - 1]) != 0
    /** The road to play next: the first that isn't done, or the last. */
    val furthest get() = Road.ALL.firstOrNull { stars(it) == 0 } ?: Road.ALL.last()
    /** Lost tries in a row. They make a road easier, so nobody stays stuck. */
    fun tries(r: Road) = if (r.endless) 0 else get("tries${r.index}")

    fun asked(s: Skill) = get("asked${s.ordinal}")
    fun right(s: Skill) = get("right${s.ordinal}")
    var best get() = get("best"); private set(v) = set("best", v)
    /** All the ducks ever brought home. */
    var home get() = get("home"); private set(v) = set("home", v)
    fun owns(f: Flock) = allStars >= f.stars
    var flock: Flock
        get() = (Flock.entries.getOrNull(get("flock")) ?: Flock.DUCK).takeIf(::owns) ?: Flock.DUCK
        set(f) { if (owns(f)) set("flock", f.ordinal) }

    /** Keeps what a run has earned so far, and returns the flocks that it won. Call it whenever the run may be left: everything is paid once. */
    fun keep(run: Run): List<Flock> {
        val r = run.road; val l = run.learner
        set("points${l.stage.ordinal}", l.points)
        for (s in Skill.entries) { val i = s.ordinal; if (l.asked[i] > 0) { set("asked$i", (asked(s) + l.asked[i]).coerceAtMost(99_999)); set("right$i", (right(s) + l.right[i]).coerceAtMost(99_999)); l.asked[i] = 0; l.right[i] = 0 } }
        if (r.endless) { if (run.far > best) best = run.far; return emptyList() }
        if (!run.over || run.paid) return emptyList()
        run.paid = true
        val before = allStars
        if (run.won) { set("eggs${r.index}", eggs(r) or run.eggs); if (run.n > most(r)) set("most${r.index}", run.n); home = (home + run.n).coerceAtMost(9_999_999) }
        val all = (1 shl r.nests) - 1
        set("stars${r.index}", stars(r) or run.stars or if (run.won && eggs(r) == all) 2 else 0)
        set("tries${r.index}", if (run.won) 0 else tries(r) + 1)
        val after = allStars
        return Flock.entries.filter { it.stars in before + 1..after }
    }
}

/** Up to four players share a tablet, each with their own sums, roads and flock. */
class Progress(private val store: ProgressStore) {
    val players = List(PLAYERS) { Player(store, it) }
    var who get() = store.get("who").coerceIn(0, PLAYERS - 1); set(v) = store.set("who", v)
    val player get() = players[who]
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
