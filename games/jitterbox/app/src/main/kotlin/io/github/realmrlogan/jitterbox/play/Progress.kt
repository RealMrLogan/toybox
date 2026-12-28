package io.github.realmrlogan.jitterbox.play

/** Whole numbers and words kept by name; 0 or nothing when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
    fun words(name: String): String
    fun set(name: String, value: String)
}

/** Who hops. Won with stars. Saved by their place in the list, so only add at the end. */
enum class Look(val title: String, val stars: Int) {
    SKIP("Skip", 0), TABBY("Tabby", 2), TOAST("Toast", 4), DIE("Dicey", 6), TELLY("Telly", 8), FROG("Ribbit", 10), CHEESE("Cheddar", 12), PENGUIN("Waddles", 14),
    GIFT("Surprise", 16), FOX("Foxtrot", 18), RADIO("Radio", 20), ZEBRA("Stripes", 22), ROBOT("Clank", 24), HIPSTER("Cool Cat", 26), OWL("Hoot", 28), ICE("Chill", 30),
    BEAR("Honey", 32), BUNNY("Bunny Hop", 34), MELON("Melon", 36), SPEAKER("Boom", 39), MOON("Moonlight", 42), DISCO("Disco", 45), STAR("Stardust", 49), KING("The King", 54),
}

const val OWN_SONGS = 3
const val JAM_AFTER = 3 // songs
private const val ALL_NOTES = 7

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 played to the end, 2 with all its gold notes, 4 in one take. */
    fun stars(song: Int) = store.get("stars$song") and 7
    fun starCount(song: Int) = Integer.bitCount(stars(song))
    /** Which of its gold notes have been found, in any take so far. */
    fun notes(song: Int) = store.get("notes$song") and ALL_NOTES
    /** The fewest takes it has been done in, or 0. */
    fun fewest(song: Int) = store.get("takes$song")
    val allStars get() = Song.NAMES.indices.sumOf(::starCount)
    val done get() = Song.NAMES.indices.count { stars(it) != 0 }

    /** The first two songs that haven't been played to the end are both open, so that one that is too hard can wait. */
    fun open(song: Int) = stars(song) != 0 || (0 until song).count { stars(it) == 0 } <= 1 && (song == 0 || done > 0)
    /** The song to play next: the first that isn't done, then the first without all its stars. */
    val furthest get() = Song.NAMES.indices.firstOrNull { stars(it) == 0 } ?: Song.NAMES.indices.firstOrNull { stars(it) != 7 } ?: 0
    val jamOpen get() = done >= JAM_AFTER

    /** Keeps what a run has earned so far, and returns who it won. Call it whenever the run may be left: nothing is paid twice. */
    fun keep(song: Int, run: Run): List<Look> {
        val before = allStars; val found = notes(song) or run.kept
        if (found != notes(song)) store.set("notes$song", found)
        if (run.state == State.WON) {
            store.set("stars$song", stars(song) or 1 or (if (found == ALL_NOTES) 2 else 0) or (if (run.oneTake) 4 else 0))
            if (!run.helped && (fewest(song) == 0 || run.take < fewest(song))) store.set("takes$song", run.take)
        }
        val after = allStars
        return Look.entries.filter { it.stars in before + 1..after }
    }

    /** The most bars in a jam session. */
    var bestJam get() = store.get("jam"); private set(v) = store.set("jam", v)
    fun keepJam(run: Run): Boolean { val b = run.bars; if (b <= bestJam) return false; bestJam = b; return true }

    fun owns(l: Look) = allStars >= l.stars
    var look: Look
        get() = (Look.entries.getOrNull(store.get("look")) ?: Look.SKIP).takeIf(::owns) ?: Look.SKIP
        set(l) { if (owns(l)) store.set("look", l.ordinal) }

    fun own(i: Int) = Own.read(store.words("own$i"))
    fun keepOwn(i: Int, o: Own) = store.set("own$i", o.toString())

    fun knows(l: Lesson) = store.get("lessons") shr l.ordinal and 1 == 1
    fun learn(l: Lesson) = store.set("lessons", store.get("lessons") or (1 shl l.ordinal))
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
