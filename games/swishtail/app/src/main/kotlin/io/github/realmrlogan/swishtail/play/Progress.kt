package io.github.realmrlogan.swishtail.play

import kotlin.math.max
import kotlin.math.min

/** Whole numbers kept by name; 0 when never set. */
interface ProgressStore {
    fun get(name: String): Int
    fun set(name: String, value: Int)
}

/** What the stroke looks like. Won with seals, and only for looks. Saved by its place in the list, so only add at the end. */
enum class Brush(val title: String, val seals: Int) {
    INK("Ink", 0), INDIGO("Indigo", 3), LEAF("Leaf", 8), RED("Red", 14), PLUM("Plum", 21), GOLD("Gold", 29),
    SEA("Sea", 38), PETAL("Petal", 48), FIREFLY("Firefly", 58), RAINBOW("Rainbow", 70), MOONLIGHT("Moonlight", 84),
}

/** Everything the player keeps. Names never change: older versions saved under them. */
class Progress(private val store: ProgressStore) {
    /** Bits: 1 half painted, 2 all painted, 4 flourish. */
    fun seals(p: Picture) = store.get("seals${p.index}") and 7
    fun sealCount(p: Picture) = Integer.bitCount(seals(p))
    val allSeals get() = Picture.ALL.sumOf(::sealCount)

    fun open(p: Picture) = p.index == 0 || seals(Picture.ALL[p.index - 1]) != 0

    /** The picture to play next: the first without a seal, or the last. */
    val furthest get() = Picture.ALL.firstOrNull { seals(it) == 0 } ?: Picture.ALL.last()
    val longOpen get() = seals(Picture.ALL[PER_SCROLL - 1]) != 0
    val openScrolls get() = furthest.scroll.ordinal + 1

    /** Colour given at the start, after two tries in a row without a seal. It grows, so nobody stays stuck. */
    fun help(p: Picture) = min(0.45f, max(0, store.get("tries${p.index}") - 1) * HELP_STEP)

    /** Keeps what a finished run won, and returns the brushes that it opened. */
    fun finish(run: Run): List<Brush> {
        val p = run.picture
        if (p == null) { best = max(best, run.score); return emptyList() }
        val before = allSeals
        val now = seals(p) or run.seals
        store.set("seals${p.index}", now)
        store.set("tries${p.index}", if (now != 0) 0 else store.get("tries${p.index}") + 1)
        val after = allSeals
        return Brush.entries.filter { it.seals in before + 1..after }
    }

    var best get() = store.get("best"); private set(v) = store.set("best", v)
    fun owns(b: Brush) = allSeals >= b.seals
    var brush: Brush
        get() = (Brush.entries.getOrNull(store.get("brush")) ?: Brush.INK).takeIf(::owns) ?: Brush.INK
        set(b) { if (owns(b)) store.set("brush", b.ordinal) }
    var muted get() = store.get("muted") != 0; set(v) = store.set("muted", if (v) 1 else 0)
    var noMusic get() = store.get("noMusic") != 0; set(v) = store.set("noMusic", if (v) 1 else 0)
}
