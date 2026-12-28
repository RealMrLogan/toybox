package io.github.realmrlogan.sparklode.play

/** The stones, each with a cut of its own, so that nobody needs to tell them apart by colour. Gathering goals name them, so only add at the end. */
enum class Gem(val title: String) {
    RUBY("Ruby"), AMBER("Amber"), TOPAZ("Topaz"), EMERALD("Emerald"), SAPPHIRE("Sapphire"), AMETHYST("Amethyst"), DIAMOND("Diamond");

    companion object { val ALL = entries.toList() }
}

/** What a stone does when it goes. A line of four makes a beam, a corner or a cross makes a burst. */
enum class Power { NONE, ROW, COLUMN, BURST }

/** Which way loose stones fall. */
enum class Pull(val dx: Int, val dy: Int) { DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0), UP(0, -1) }

// What lies in a cell. 0 to 6 are the stones, by their place in Gem.
const val NOTHING = -1
/** Made by five in a line. Swapped with a stone, it takes every stone of that colour. */
const val PRISM = 7
/** Has to be brought to the cart. Nothing breaks it. */
const val GEODE = 8
/** In the way until it's broken by a match beside it, or by a power. */
const val ROCK = 9
/** Fire. It spreads after every move in which none was put out. */
const val EMBER = 10

enum class What {
    /** A swap that does nothing, and is taken back. */ NOPE, SWAP, MATCH, POP, MADE, FIRE, CRACK, DIG, CHIP, BREAK, DOUSE, SPREAD, LAND, GEODE, TREASURE, LOOT, SHUFFLE, CHARGED, THUMP, DEEPER, GOAL, FINALE, OVER
}

/** Something to see or hear. Reused, so don't keep it. [n] is how many or how far, [kind] what it happened to, [power] with what. */
class Event { var what = What.NOPE; var cell = 0; var n = 0; var kind = NOTHING; var power = Power.NONE }

/** Holds the last events until they have been seen. */
class Events {
    private val all = Array(MOST) { Event() }
    private var n = 0
    fun add(what: What, cell: Int = 0, n: Int = 0, kind: Int = NOTHING, power: Power = Power.NONE) {
        if (this.n == MOST) return
        all[this.n++].let { it.what = what; it.cell = cell; it.n = n; it.kind = kind; it.power = power }
    }
    fun each(see: (Event) -> Unit) { for (i in 0 until n) see(all[i]); n = 0 }
    private companion object { const val MOST = 400 }
}
