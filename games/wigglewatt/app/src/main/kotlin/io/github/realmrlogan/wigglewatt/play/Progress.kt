package io.github.realmrlogan.wigglewatt.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 done, 2 without fizzling out, 4 within the time. */
    fun stars(l: Level) = if (l.endless) 0 else store.get("stars${l.index}") and 7
    val allStars get() = Level.ALL.sumOf { Integer.bitCount(stars(it)) } + Level.RUSH.sumOf { Integer.bitCount(stars(it)) }

    val endlessOpen get() = stars(Level.ALL[PER_DISTRICT - 1]) != 0
    val rushOpen get() = stars(Level.ALL.last()) != 0
    /** A round opens when the one before it is done. One that's too hard can be left for later, but not a boss. */
    fun open(l: Level): Boolean {
        if (l.endless) return endlessOpen
        if (l.rush && !rushOpen) return false
        val all = if (l.rush) Level.RUSH else Level.ALL; val i = l.number - 1
        return i == 0 || stars(all[i - 1]) != 0 || i >= 2 && l.boss == null && all[i - 1].boss == null && stars(all[i - 2]) != 0
    }
    /** The round to play next: the first open one that isn't done, or the last. */
    val furthest get() = Level.ALL.firstOrNull { stars(it) == 0 } ?: Level.RUSH.firstOrNull { stars(it) == 0 } ?: Level.RUSH.last()

    /** Lost goes in a row. They make the rivals a little slower to think. */
    fun tries(l: Level) = if (l.endless) 0 else store.get("tries${l.index}")

    /** Keeps what a round has earned, and returns who has been won with it. Everything is paid once. */
    fun keep(a: Arena): List<Skin> {
        val l = a.level
        if (l.endless) { if (a.most.toInt() > best) best = a.most.toInt(); return emptyList() }
        if (a.phase == Phase.PLAYING || a.paid) return emptyList()
        a.paid = true
        val before = allStars; val won = a.phase == Phase.WON
        if (won) store.set("stars${l.index}", stars(l) or earned(a))
        store.set("tries${l.index}", if (won) 0 else (tries(l) + 1).coerceAtMost(99))
        return Skin.entries.filter { it.stars in before + 1..allStars }
    }

    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(s: Skin) = allStars >= s.stars
    var skin: Skin
        get() = (Skin.entries.getOrNull(store.get("skin")) ?: Skin.WATT).takeIf(::owns) ?: Skin.WATT
        set(s) { if (owns(s)) store.set("skin", s.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
    /** The hurry button is on the left, for whoever steers with the right hand. */
    var swapped get() = store.get("swapped") != 0; set(v) = store.set("swapped", if (v) 1 else 0)

    companion object {
        /** The stars that this go is worth. */
        fun earned(a: Arena) = if (a.phase != Phase.WON) 0 else 1 or (if (a.lost == 0) 2 else 0) or (if (a.time - a.since <= a.level.par) 4 else 0)
    }
}
