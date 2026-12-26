package io.github.realmrlogan.parlantern.play

import kotlin.random.Random

/** One thing you can tell a lost customer to do. The names are those of the sentences. */
enum class Step(val file: String) { STRAIGHT("go.straight"), LEFT("go.left"), RIGHT("go.right"), BRIDGE("go.bridge"), FOUNTAIN("go.fountain") }

/** Which way somebody faces, clockwise from the top of the map. */
private val DX = intArrayOf(0, 1, 0, -1); private val DY = intArrayOf(-1, 0, 1, 0)

data class Walker(val x: Int, val y: Int, val face: Int)

/**
 * The streets of a town: crossings in rows and columns with a street between each, a river that only the bridge crosses, and a building at some crossings.
 * [river] is the column just right of the water, or -1.
 */
class Streets(val start: Walker, val places: Map<Pair<Int, Int>, String>, val fountain: Pair<Int, Int>?, val river: Int, val bridge: Int, val goal: String) {
    /** Where that leads, or null if it can't be done from there. */
    fun go(w: Walker, s: Step): Walker? = when (s) {
        Step.STRAIGHT -> ahead(w)
        Step.LEFT -> ahead(w.copy(face = (w.face + 3) % 4))
        Step.RIGHT -> ahead(w.copy(face = (w.face + 1) % 4))
        Step.BRIDGE -> if (river < 0 || w.y != bridge) null else when (w.x) { river - 1 -> Walker(river, w.y, 1); river -> Walker(river - 1, w.y, 3); else -> null }
        Step.FOUNTAIN -> { var at: Walker? = w; do at = at?.let(::ahead) while (at != null && at.x to at.y != fountain); at }
    }
    private fun ahead(w: Walker): Walker? {
        val x = w.x + DX[w.face]; val y = w.y + DY[w.face]
        if (x !in 0 until COLS || y !in 0 until ROWS) return null
        if (river >= 0 && w.y == y && minOf(w.x, x) == river - 1 && maxOf(w.x, x) == river && y != bridge) return null
        return Walker(x, y, w.face)
    }
    fun placeAt(w: Walker): String? = places[w.x to w.y]

    /** The fewest steps that get there from [from], or null. */
    fun way(from: Walker, allowed: List<Step>): List<Step>? {
        val seen = hashSetOf(from); val line = ArrayDeque(listOf(from to emptyList<Step>()))
        while (line.isNotEmpty()) {
            val (w, path) = line.removeFirst()
            if (placeAt(w) == goal) return path
            if (path.size < 7) for (s in allowed) { val n = go(w, s) ?: continue; if (seen.add(n)) line += n to path + s }
        }
        return null
    }

    companion object {
        const val COLS = 5; const val ROWS = 4

        /** A map where the way takes [length] steps, with [goal] at its end and [others] about. */
        fun make(dice: Random, goal: String, others: List<String>, allowed: List<Step>, length: Int): Streets {
            var best: Streets? = null
            repeat(400) {
                val river = if (Step.BRIDGE in allowed && dice.nextInt(3) > 0) 2 + dice.nextInt(2) else -1
                val spots = (0 until COLS).flatMap { x -> (0 until ROWS).map { x to it } }.shuffled(dice)
                val start = Walker(1 + dice.nextInt(3), ROWS - 1, 0); val free = spots.filter { it != start.x to start.y }
                val fountain = if (Step.FOUNTAIN in allowed) free[0] else null
                val places = LinkedHashMap<Pair<Int, Int>, String>(); places[free[1]] = goal
                for ((i, o) in others.take(4).withIndex()) places[free[2 + i]] = o
                val map = Streets(start, places, fountain, river, 1 + dice.nextInt(2), goal)
                val way = map.way(start, allowed) ?: return@repeat
                if (way.size == length) return map
                if (best == null) best = map
            }
            return best ?: Streets(Walker(2, 3, 0), mapOf((2 to 2) to goal), null, -1, 1, goal)
        }
    }
}
