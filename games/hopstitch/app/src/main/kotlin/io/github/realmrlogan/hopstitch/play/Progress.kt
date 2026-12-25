package io.github.realmrlogan.hopstitch.play

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** Where progress is kept between runs: whole numbers by name. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

const val KNIT_WORTH = 3 // buttons, the first time each one gets home

/** What the player has earned. Nothing here can be lost or bought with real money. Names of what's saved never change. */
class Progress(private val store: ProgressStore) {
    var muted: Boolean by flag("muted")
    /** Sound effects without music. */
    var noMusic: Boolean by flag("no_music")
    val buttons get() = store.get("buttons")
    /** The best score on the Long Blanket. */
    val best get() = store.get("best")

    // ---- Journeys and Knits

    /** Bits for the Knits of [j] that have been brought home. */
    fun home(j: Journey) = store.get("home_${j.index}")
    val allHome get() = Journey.ALL.sumOf { Integer.bitCount(home(it)) }
    fun finished(j: Journey) = store.get("done_${j.index}") != 0
    /** Finished without a bump, once. */
    fun gold(j: Journey) = store.get("gold_${j.index}") != 0

    /** How many more Knits [b] waits for. */
    fun short(b: Blanket) = maxOf(0, b.needs - allHome)

    /** Open once the one before it is finished and, for a new blanket, there are Knits enough at home. */
    fun open(j: Journey): Boolean {
        val before = Journey.ALL.getOrNull(j.index - 1) ?: return true
        return finished(before) && short(j.blanket) == 0
    }

    /** The journey to offer first: the furthest one open. */
    val furthest get() = Journey.ALL.last(::open)

    val longOpen get() = finished(LONG_AFTER)

    /** The Knits at home, by their numbers, the last ones last. */
    fun family() = Journey.ALL.flatMap { j -> (0 until KNITS).filter { home(j) shr it and 1 != 0 }.map { j.index * KNITS + it } }

    /** What a run brought in. */
    class Haul(val buttons: Int, val newKnits: Int, val best: Boolean)

    /** Keeps what [run] earned, finished or not. Call it once for each. */
    fun keep(run: Run): Haul {
        val j = run.journey
        var new = 0
        var record = false
        if (j == null) {
            record = run.score > best
            if (record) store.set("best", run.score)
        } else {
            new = Integer.bitCount(run.home and home(j).inv())
            store.set("home_${j.index}", home(j) or run.home)
            if (run.phase == Phase.HOME) store.set("done_${j.index}", 1)
            if (run.gold) store.set("gold_${j.index}", 1)
        }
        val earned = run.buttons + new * KNIT_WORTH
        store.set("buttons", buttons + earned)
        return Haul(earned, new, record)
    }

    // ---- Jumpers

    fun owns(y: Yarn) = y.price == 0 || store.get("owns_yarn_${y.name}") != 0
    fun owns(p: Pattern) = p.price == 0 || store.get("owns_pattern_${p.name}") != 0

    /** What Purl wears. Saved as places in the lists, counted from 1. */
    val jumper get() = Jumper(
        Pattern.entries.getOrNull(store.get("pattern") - 1) ?: Pattern.STRIPES,
        Yarn.entries.getOrNull(store.get("main_yarn") - 1) ?: Yarn.CHERRY,
        Yarn.entries.getOrNull(store.get("second_yarn") - 1) ?: Yarn.CREAM,
    )

    /** What has to be paid for the parts of [j] that aren't owned yet. */
    fun price(j: Jumper): Int {
        var sum = if (owns(j.pattern)) 0 else j.pattern.price
        if (!owns(j.main)) sum += j.main.price
        if (!owns(j.second) && j.second != j.main) sum += j.second.price
        return sum
    }

    /** Puts [j] on, buying what's missing. False if there aren't buttons enough. */
    fun wear(j: Jumper): Boolean {
        val price = price(j)
        if (price > buttons) return false
        store.set("buttons", buttons - price)
        store.set("owns_pattern_${j.pattern.name}", 1)
        store.set("owns_yarn_${j.main.name}", 1)
        store.set("owns_yarn_${j.second.name}", 1)
        store.set("pattern", j.pattern.ordinal + 1)
        store.set("main_yarn", j.main.ordinal + 1)
        store.set("second_yarn", j.second.ordinal + 1)
        return true
    }

    private fun flag(name: String) = object : ReadWriteProperty<Progress, Boolean> {
        override fun getValue(thisRef: Progress, property: KProperty<*>) = store.get(name) != 0
        override fun setValue(thisRef: Progress, property: KProperty<*>, value: Boolean) = store.set(name, if (value) 1 else 0)
    }

    companion object {
        /** The Long Blanket opens after this one. */
        val LONG_AFTER = Journey(Blanket.MEADOW, 2)
    }
}
