package io.github.realmrlogan.hopstitch.play

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

const val HOP_S = 0.17f         // one hop

/**
 * A place to stand: a square of a row, or a place on raft [raft] of it, [at] squares from the raft's middle.
 * It moves along with the raft.
 */
class Spot {
    var row = 0
    var raft = -1
    var at = 0f

    fun set(row: Int, raft: Int, at: Float) { this.row = row; this.raft = raft; this.at = at }
    fun set(s: Spot) = set(s.row, s.raft, s.at)
}

/** Purl or a Knit: standing on its [spot], or on the way there. */
open class Hopper {
    val spot = Spot()
    var x = 0f; protected set
    /** Rows up the blanket. */
    var z = 0f; protected set
    /** How high off the ground. */
    var y = 0f; protected set
    /** Which way it looks, as a turn from straight ahead: right is -1/4 of a circle. */
    var facing = 0f
    /** From 0 to 1 through the hop, and on past 1 while it rests. */
    var hop = 9f; protected set

    private var fromX = 0f
    private var fromZ = 0f
    private var long = HOP_S
    private var high = 0.5f

    val resting get() = hop >= 1f
    /** The row it can be bumped on: the one it left until half way. */
    val on get() = if (hop < 0.5f) fromZ.toInt() else spot.row

    /** Sets off for [spot], which the caller has just changed. */
    fun leap(takes: Float = HOP_S, height: Float = 0.42f, wait: Float = 0f) {
        fromX = x; fromZ = z; long = takes; high = height
        hop = -wait / takes
    }

    /** Stands there at once. */
    fun stand(spotX: Float) { x = spotX; z = spot.row.toFloat(); y = 0f; hop = 9f }

    /** [spotX] is where the spot is now. */
    fun move(dt: Float, spotX: Float) {
        hop += dt / long
        val f = hop.coerceIn(0f, 1f)
        x = fromX + (spotX - fromX) * f
        z = fromZ + (spot.row - fromZ) * f
        y = max(0f, sin(f * PI.toFloat())) * high
        if (hop >= 1f) { x = spotX; z = spot.row.toFloat(); y = 0f }
    }
}

enum class Fate { WAITING, FOLLOWING, BOUNCING, TUCKED, GONE }

/** One of Purl's lost babies. [number] tells them apart: it picks their wool. */
class Knit(val number: Int, val slot: Int, row: Int, col: Int) : Hopper() {
    var fate = Fate.WAITING
    /** How many hops behind Purl it is while it follows; 0 is at her feet. */
    var behind = 0

    init { spot.set(row, -1, col.toFloat()); stand(col.toFloat()) }
}
