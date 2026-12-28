package io.github.realmrlogan.skidderwink.play

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Where progress is kept: whole numbers by name. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

const val MOST_STARS = 3

/** What the player has won. Nothing here can be lost or bought. Names of what's saved never change. */
class Progress(private val store: ProgressStore) {
    var muted: Boolean by flag("muted")
    /** Sound effects without music. */
    var noMusic: Boolean by flag("no_music")

    /** 0 if the race was never finished, or else 1 to 3. */
    fun stars(e: Event) = store.get("stars_${e.index}")
    /** Won once without flying off. */
    fun crown(e: Event) = store.get("crown_${e.index}") != 0
    /** The best time in hundredths of a second, or 0. */
    fun best(e: Event) = store.get("best_${e.index}")
    val allStars get() = Event.ALL.sumOf(::stars)

    /** How many more stars [p] waits for. */
    fun short(p: Place) = maxOf(0, p.needs - allStars)
    fun short(b: Body) = maxOf(0, b.stars - allStars)

    /** Open once the one before it is finished and, for a new place, there are stars enough. */
    fun open(e: Event): Boolean {
        val before = Event.ALL.getOrNull(e.index - 1) ?: return true
        return stars(before) > 0 && short(e.place) == 0
    }

    /** The race to offer first: the furthest one open. */
    val furthest get() = Event.ALL.last(::open)

    /** What a race brought in. [opened] and [car] are what it was the last star for. */
    class Haul(val stars: Int, val more: Int, val crown: Boolean, val best: Boolean, val opened: Place?, val car: Body?)

    /** Keeps how a race on [e] ended for a single player: in which [place], after how many [falls] and in what [time]. */
    fun keep(e: Event, place: Int, falls: Int, time: Float): Haul {
        val had = allStars
        val won = maxOf(1, MOST_STARS + 1 - place)
        val more = maxOf(0, won - stars(e))
        if (more > 0) store.set("stars_${e.index}", won)
        val crown = place == 1 && falls == 0
        if (crown) store.set("crown_${e.index}", 1)
        val took = (time * 100).toInt(); val record = best(e) == 0 || took < best(e)
        if (record) store.set("best_${e.index}", took)
        val now = had + more
        return Haul(won, more, crown, record, Place.entries.lastOrNull { it.needs in had + 1..now }, Body.entries.lastOrNull { it.stars in had + 1..now })
    }

    /** What [player] drives, 0 or 1. Saved as places in the lists, counted from 1. */
    fun ride(player: Int) = Ride(
        Body.entries.getOrNull(store.get("body_$player") - 1)?.takeIf { short(it) == 0 } ?: Body.entries[player],
        Coat.entries.getOrNull(store.get("coat_$player") - 1) ?: Coat.entries[player],
    )

    fun choose(player: Int, r: Ride) {
        store.set("body_$player", r.body.ordinal + 1)
        store.set("coat_$player", r.coat.ordinal + 1)
    }

    /** What the players drive in a race: never both in the same paint. */
    fun rides(people: Int): List<Ride> {
        val a = ride(0); if (people == 1) return listOf(a)
        val b = ride(1)
        return listOf(a, if (b.coat == a.coat) b.copy(coat = Coat.entries[(a.coat.ordinal + 1) % Coat.entries.size]) else b)
    }

    private fun flag(name: String) = object : ReadWriteProperty<Progress, Boolean> {
        override fun getValue(thisRef: Progress, property: KProperty<*>) = store.get(name) != 0
        override fun setValue(thisRef: Progress, property: KProperty<*>, value: Boolean) = store.set(name, if (value) 1 else 0)
    }
}
