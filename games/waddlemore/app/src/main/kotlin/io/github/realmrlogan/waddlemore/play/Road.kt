package io.github.realmrlogan.waddlemore.play

/** Where a road goes. Saved by its place in the list, so only add at the end. */
enum class Place(val title: String) { POND("Duckpond Green"), TOWN("Brick Town"), QUAY("Sandcastle Quay"), FAIR("Merry-go Fair"), FROST("Frostwood"), ROCKET("Rocket Yard") }

enum class BossKind(val title: String) { FOX("Foxtrot"), GUARD("Major Crackers"), OCTO("Octopeg"), JACK("Boing"), BEAR("Humbug"), ROBOT("Clunk") }

const val PER_PLACE = 8

/** What a road is made of, in the order it comes. */
enum class Piece { GATE, NEST, LOOSE, BLOCKS, BALLS, HOLES, TOPS, MALLETS, SNAPPERS }

class Road(val place: Place, val index: Int, val endless: Boolean = false, val calm: Boolean = false) {
    private val nth get() = index % PER_PLACE
    val boss get() = if (!endless && !calm && nth == PER_PLACE - 1) BossKind.entries[place.ordinal] else null
    val title get() = if (endless) "The Long Parade" else "Road ${index + 1}"
    /** Golden nests on it, one egg in each. */
    val nests get() = if (endless || calm) 0 else if (index < 6) 1 else if (index < 24) 2 else 3

    /** The trouble each place brings, and what came before it. */
    private val trouble get() = when (place) {
        Place.POND -> if (nth < 2) listOf(Piece.LOOSE) else if (nth < 4) listOf(Piece.LOOSE, Piece.BLOCKS) else listOf(Piece.BLOCKS, Piece.SNAPPERS)
        Place.TOWN -> listOf(Piece.BALLS, Piece.SNAPPERS, Piece.BLOCKS)
        Place.QUAY -> listOf(Piece.HOLES, Piece.SNAPPERS, Piece.BALLS)
        Place.FAIR -> listOf(Piece.TOPS, Piece.BLOCKS, Piece.SNAPPERS, Piece.BALLS)
        Place.FROST -> listOf(Piece.MALLETS, Piece.HOLES, Piece.SNAPPERS, Piece.BALLS)
        Place.ROCKET -> listOf(Piece.TOPS, Piece.MALLETS, Piece.HOLES, Piece.SNAPPERS, Piece.BLOCKS)
    }

    /** The same road is always laid the same way; only its sums change. */
    val pieces: List<Piece> = if (endless || calm) emptyList() else buildList {
        val gates = if (boss != null) 3 else 4 + nth / 3 + place.ordinal / 3
        val between = trouble; var t = index; var nest = 0
        for (g in 0 until gates) {
            add(Piece.GATE); add(between[t++ % between.size])
            if (nest < nests && (g + 1) * nests >= (nest + 1) * gates) { add(Piece.NEST); nest++; add(if (index < 3 || t % 3 == 0) Piece.LOOSE else between[t++ % between.size]) }
        }
    }

    companion object {
        val ALL = List(Place.entries.size * PER_PLACE) { Road(Place.entries[it / PER_PLACE], it) }
        fun endless(place: Place) = Road(place, 0, endless = true)
    }
}
