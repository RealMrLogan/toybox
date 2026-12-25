package io.github.realmrlogan.pinchpot.play

/** The four tubs of clay. [wait] is how long a tub takes to soften again. */
enum class Clay(val title: String, val cost: Int, val wait: Float) { RED("Red", 4, 4.5f), YELLOW("Yellow", 2, 4.5f), BLUE("Blue", 2, 10f), WHITE("White", 3, 11f) }

/**
 * Everything the player can make: one clay, or two pressed together. Saved by its place in the list, so only add at the end.
 * [hp] is how many seconds of a Crumb's nibbling it stands. [does] is for the colour book.
 */
enum class Kind(val title: String, val a: Clay, val b: Clay?, val hp: Float, val does: String) {
    FLICK("Flick", Clay.RED, null, 5f, "Flicks pellets"),
    DOLLOP("Dollop", Clay.YELLOW, null, 5f, "Makes clay"),
    SLAB("Slab", Clay.BLUE, null, 42f, "Stands in the way"),
    MARBLE("Marble", Clay.WHITE, null, 6f, "Waits, then rolls"),
    TRIPLET("Triplet", Clay.RED, Clay.RED, 9f, "Flicks three at once"),
    HONEYPOT("Honeypot", Clay.YELLOW, Clay.YELLOW, 9f, "Makes lots of clay"),
    CASTLE("Castle", Clay.BLUE, Clay.BLUE, 115f, "Too tall to hop over"),
    BOULDER("Boulder", Clay.WHITE, Clay.WHITE, 14f, "Rolls over three rows"),
    POPPER("Popper", Clay.RED, Clay.YELLOW, 8f, "Lobs over shields"),
    THUMPER("Thumper", Clay.RED, Clay.BLUE, 34f, "Punches what's close"),
    GLOOP("Gloop", Clay.YELLOW, Clay.BLUE, 12f, "Makes a sticky puddle"),
    CUDDLE("Cuddle", Clay.RED, Clay.WHITE, 9f, "Mends its neighbours"),
    LANTERN("Lantern", Clay.YELLOW, Clay.WHITE, 9f, "Hurries its neighbours"),
    PUFF("Puff", Clay.BLUE, Clay.WHITE, 16f, "Blows them back");

    val single get() = b == null
    val cost get() = a.cost + (b?.cost ?: 0)

    companion object {
        val ALL = entries.toTypedArray()
        private val SINGLES = Clay.entries.map { c -> ALL.first { it.single && it.a == c } }.toTypedArray()
        private val MIXES = Array(4) { i -> Array(4) { j -> ALL.first { !it.single && (it.a.ordinal == i && it.b!!.ordinal == j || it.a.ordinal == j && it.b!!.ordinal == i) } } }
        fun of(c: Clay) = SINGLES[c.ordinal]
        /** What [c] pressed into [k] makes, or null when [k] is mixed already. */
        fun mix(k: Kind, c: Clay): Kind? = if (k.single) MIXES[k.a.ordinal][c.ordinal] else null
    }
}

/** Something standing on the board. */
class Piece(var kind: Kind, var row: Int, var col: Int) {
    var hp = kind.hp
    /** Seconds until it does its thing again. */
    var wait = 0f
    /** Seconds since it last did its thing, was made, and was nibbled; for the drawing. */
    var acted = 9f; var age = 0f; var hurt = 9f
    var asleep = 0f
    /** How far its quarter turn on the wheel still has to go, from 1 to 0. */
    var turn = 0f
    /** Pellets still to come from a Triplet. */
    var burst = 0
}
