package io.github.realmrlogan.tanglewick.play

/** Something that walks the maze from the middle of one tile to the next. */
open class Walker(protected val maze: Maze, var tile: Int) {
    /** The way it faces, and whether it's on its way to the next tile. */
    var face = 2
    var going = false
    /** How much of the way there is done, 0 to 1. */
    var part = 0f

    val x get() = maze.x(tile) + if (going) DX[face] * part else 0f
    val y get() = maze.y(tile) + if (going) DY[face] * part else 0f
    /** The tile it is mostly on. */
    val on get() = if (going && part >= 0.5f) tile + maze.step[face] else tile

    fun turnBack() { if (going) { tile += maze.step[face]; part = 1 - part }; face = back(face) }

    fun put(i: Int) { tile = i; going = false; part = 0f }

    /** Walks [far] tiles, asking [next] for a way (or -1 to stand) each time it reaches the middle of one. */
    inline fun walk(far: Float, arrived: () -> Unit, next: () -> Int) {
        var left = far
        var turns = 0
        while (left > 0 && turns++ < 4) {
            if (!going) { val d = next(); if (d < 0) return; face = d; going = true; part = 0f }
            val rest = 1 - part
            if (left < rest) { part += left; return }
            left -= rest
            land(); arrived()
        }
    }
    fun land() { tile += maze.step[face]; going = false; part = 0f }
}

enum class Mood { STROLL, CHASE, LOOK, WIND_UP, DASH, DIZZY, BLOW, THROW, SMASH, LAUGH, EAT, SLEEP }

/** An orc, or the warden. [Run] decides what it does; this is what it remembers. */
class Orc(maze: Maze, tile: Int, val kind: Kind, val warden: Boolean = false) : Walker(maze, tile) {
    var mood = Mood.STROLL
    /** Seconds left in this mood, for those that end by themselves. */
    var left = 0f
    /** Until it may do its trick again. */
    var rest = 0f
    /** Where it last saw or heard Wick, and how long it keeps going there. */
    var goal = -1
    var keen = 0f
    var saw = false
    var walls = 0
    /** A glider's own place: it doesn't keep to the tiles. */
    var fx = maze.x(tile).toFloat(); var fy = maze.y(tile).toFloat()
    val floats get() = kind == Kind.GLIDER && !warden
    val px get() = if (floats) fx else x
    val py get() = if (floats) fy else y
    var stride = 0f
    fun be(m: Mood, s: Float = 0f) { mood = m; left = s }
}
