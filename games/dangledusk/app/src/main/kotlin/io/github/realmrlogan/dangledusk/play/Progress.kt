package io.github.realmrlogan.dangledusk.play

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** Who sits at the side of the stage and waits for the spark. Won with stars, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Friend(val title: String, val stars: Int) {
    DRAGON("Umber", 0), FOX("Cinder", 10), OWL("Hoolet", 24), TORTOISE("Tortle", 42), CAT("Sable", 62), FISH("Finnick", 84), HARE("Thistle", 108), PEACOCK("Vane", 134), WOLF("Grumble", 162), QILIN("Lumen", 194),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 fed, 2 all three fireflies in one go, 4 done in as few touches as can be. For a boss: beaten, with half the candle left, and with two sandbags wasted at most. */
    fun stars(l: Level) = if (l.endless) 0 else store.get("stars${l.index}") and 7
    /** The fewest touches it has been done in, or 0. */
    fun fewest(l: Level) = store.get("fewest${l.index}")
    val allStars get() = Level.ALL.sumOf { Integer.bitCount(stars(it)) }

    val endlessOpen get() = stars(Level.ALL[PER_ACT - 1]) != 0
    fun open(l: Level) = if (l.endless) endlessOpen else l.index == 0 || stars(Level.ALL[l.index - 1]) != 0 || l.index >= 2 && l.boss == null && Level.ALL[l.index - 1].boss == null && stars(Level.ALL[l.index - 2]) != 0
    /** The scene to play next: the first open one that isn't done, or the last. */
    val furthest get() = Level.ALL.firstOrNull { stars(it) == 0 } ?: Level.ALL.last()

    /** Lost tries in a row. They make a boss slower to win, and offer a hint in any other scene. */
    fun tries(l: Level) = if (l.endless) 0 else store.get("tries${l.index}")

    /** Keeps what a go has earned, and returns the friends that it won. Everything is paid once. */
    fun keep(s: Stage): List<Friend> {
        val l = s.level
        if (l.endless) { if (s.score > best) best = s.score; return emptyList() }
        if (!s.over || s.paid) return emptyList()
        s.paid = true
        val before = allStars
        if (s.fed && s.helped) store.set("stars${l.index}", stars(l) or 1) else if (s.fed) { store.set("stars${l.index}", stars(l) or earned(s)); if (fewest(l) == 0 || s.touches < fewest(l)) store.set("fewest${l.index}", s.touches) }
        store.set("tries${l.index}", if (s.fed) 0 else (tries(l) + 1).coerceAtMost(99))
        val after = allStars
        return Friend.entries.filter { it.stars in before + 1..after }
    }

    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(f: Friend) = allStars >= f.stars
    var friend: Friend
        get() = (Friend.entries.getOrNull(store.get("friend")) ?: Friend.DRAGON).takeIf(::owns) ?: Friend.DRAGON
        set(f) { if (owns(f)) store.set("friend", f.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)

    companion object {
        /** The stars that this go is worth. */
        fun earned(s: Stage): Int {
            if (!s.fed) return 0
            if (s.helped) return 1
            val b = s.boss
            return 1 or (if (if (b != null) b.candle >= b.burn / 2 else s.flies == 7) 2 else 0) or (if (s.touches <= if (b != null) b.most + 2 else s.level.par) 4 else 0)
        }
    }
}
