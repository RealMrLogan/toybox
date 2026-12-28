package io.github.realmrlogan.skiddlefrost.play

/** Numbers and words kept by name; 0 and "" when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
    fun text(name: String): String
    fun text(name: String, value: String)
}

/** What Teasel wears, with the stars that win it. Only for looks. Saved by its place in the list, so only add at the end. */
enum class Hat(val title: String, val stars: Int) {
    BERRY("Berry", 0), FIR("Fir", 3), HONEY("Honey", 9), CANDY("Candy cane", 18), OCEAN("Ocean", 28), PLUM("Plum", 40),
    BUMBLE("Bumblebee", 54), SNOW("Snowy", 68), DRAGON("Dragon", 82), GALAXY("Galaxy", 98), RAINBOW("Rainbow", 116), GOLD("Golden", 140),
}

/** What Teasel sits on. They all ride alike. Saved by its place in the list, so only add at the end. */
enum class Ride(val title: String, val stars: Int) {
    SPOON("Teaspoon", 0), LEAF("Oak leaf", 6), SARDINE("Sardine tin", 14), BANANA("Banana", 23), SLIPPER("Slipper", 34), WALNUT("Walnut", 47),
    PENCIL("Crayon", 61), TEACUP("Teacup", 75), MELON("Melon", 90), SHARK("Bath shark", 107), MOON("Moon", 128), CROWN("Crown", 144),
}

const val SKIP_AFTER = 3 // rides that didn't get home
const val OWN_WINDOWS = 12

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 home, 2 all three marshmallows, 4 with little warmth. */
    fun stars(l: Level) = store.get("stars${l.index}") and 7
    fun starCount(l: Level) = Integer.bitCount(stars(l))
    val allStars get() = Level.ALL.sumOf(::starCount)

    /** Three windows wait at a time, and one that stays shut after a few rides can be skipped, so that nobody is stuck. */
    fun open(l: Level) = l.index < 3 || stars(l) != 0 || (1..3).any { stars(Level.ALL[l.index - it]) != 0 } || misses(Level.ALL[l.index - 1]) >= SKIP_AFTER
    /** The window to play next: the first after the last one done, or else the first that isn't. */
    val furthest: Level get() { val last = Level.ALL.indexOfLast { stars(it) != 0 }; return Level.ALL.getOrNull(last + 1) ?: Level.ALL.firstOrNull { stars(it) == 0 } ?: Level.ALL.last() }

    /** Rides that didn't get home, until one does. After a few, the way can be shown. */
    fun misses(l: Level) = store.get("misses${l.index}")
    fun missed(l: Level) = store.set("misses${l.index}", misses(l) + 1)

    /** Keeps what a ride has won, once. */
    fun keep(run: Run): Won {
        val hats = Hat.entries.filter(::owns); val rides = Ride.entries.filter(::owns)
        if (run.won && run.level.mode == Level.Mode.WINDOW) { store.set("stars${run.level.index}", stars(run.level) or run.stars); store.set("misses${run.level.index}", 0) }
        return Won(Hat.entries.filter { owns(it) && it !in hats }, Ride.entries.filter { owns(it) && it !in rides })
    }
    class Won(val hats: List<Hat>, val rides: List<Ride>)

    /** The furthest in the endless run. */
    val best get() = store.get("best")
    fun far(n: Int): Boolean { if (n <= best) return false; store.set("best", n); return true }
    val endlessOpen get() = stars(Level.ALL[3]) != 0 || best > 0

    fun owns(h: Hat) = allStars >= h.stars
    fun owns(r: Ride) = allStars >= r.stars
    var hat: Hat
        get() = Hat.entries.getOrNull(store.get("hat"))?.takeIf(::owns) ?: Hat.BERRY
        set(v) { if (owns(v)) store.set("hat", v.ordinal) }
    var ride: Ride
        get() = Ride.entries.getOrNull(store.get("ride"))?.takeIf(::owns) ?: Ride.SPOON
        set(v) { if (owns(v)) store.set("ride", v.ordinal) }

    // ---- What is drawn on the windows

    /** A player's own window; "" for one that nobody has drawn on. */
    fun own(i: Int) = store.text("own$i")
    fun own(i: Int, sketch: String) = store.text("own$i", sketch)
    fun ownPlace(i: Int) = Place.entries.getOrNull(store.get("ownplace$i")) ?: Place.COTTAGE
    fun ownPlace(i: Int, p: Place) = store.set("ownplace$i", p.ordinal)
    /** The lines on the window that was open last, for when the player comes back to it. */
    fun lines(l: Level) = if (store.get("linesof") == l.index + 1) store.text("lines") else ""
    fun lines(l: Level, sketch: String) { store.set("linesof", l.index + 1); store.text("lines", sketch) }

    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
