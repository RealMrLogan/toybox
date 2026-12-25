package io.github.realmrlogan.waddlemore.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Half the road's width. y goes from -ROAD at the far edge to ROAD at the near one. */
const val ROAD = 3f

/** Signs side by side over the road. They hang face down until [shown], and are written for the flock that comes. */
class Gate(val x: Float, val lanes: Int, val nest: Nest? = null, val last: Boolean = true) {
    var signs: Array<Sign> = emptyArray()
    /** When the signs turned over, below 0 before that. */
    var shown = -1f
    /** Which way the flock went, or -1. */
    var went = -1; var passed = 0f
    /** The ducks that came, and what each sign makes of them. */
    var came = 0; var results = IntArray(0)
    val wide get() = ROAD * 2 / lanes
    fun lane(y: Float) = ((y + ROAD) / wide).toInt().coerceIn(0, lanes - 1)
    fun middle(lane: Int) = -ROAD + wide * (lane + 0.5f)
    val best: Int get() { var b = 0; for (i in 1 until signs.size) if (signs[i].of(came) > signs[b].of(came)) b = i; return b }
}

/** Wants exactly [target] ducks to come by. */
class Nest(val x: Float, val index: Int, val steps: Int) { var puzzle: Puzzle? = null; val target get() = puzzle?.target ?: 0; /** 1 when the egg was won, -1 when not. */ var result = 0; var time = 0f }

/** Snappers standing across the road, from [y0] to [y1]. Each one that's left takes a duck. */
class Band(val x: Float, val y0: Float, val y1: Float, var left: Int) { val all = left; var met = false; val y get() = (y0 + y1) / 2 }

/** Something that doesn't move: a pile of blocks, or a hole in the road. */
class Bar(val x0: Float, val x1: Float, val y0: Float, val y1: Float, val hole: Boolean) { var hits = 0 }

/** Something that does. Where it is depends only on the time. */
class Mover(val kind: Piece, val x: Float, val y: Float, private val beat: Float, private val speed: Float) {
    var hits = 0
    private fun turn(t: Float) = t * speed + beat
    fun atX(t: Float) = if (kind == Piece.TOPS) x + 1.1f * cos(turn(t)) else x
    fun atY(t: Float) = when (kind) { Piece.BALLS -> 2.5f * sin(turn(t)); Piece.TOPS -> y + 1.1f * sin(turn(t)); else -> y }
    /** A mallet's height, from 0 on the road to 1 straight up. It waits up there, shakes, and falls. */
    fun lift(t: Float): Float {
        if (kind != Piece.MALLETS) return 0f
        val k = (turn(t) / (2 * PI.toFloat())) % 1f
        return when { k < 0.55f -> 1f; k < 0.62f -> 1f - ((k - 0.55f) / 0.07f).let { it * it }; k < 0.76f -> 0f; else -> (k - 0.76f) / 0.24f }
    }
    fun warns(t: Float) = kind == Piece.MALLETS && (turn(t) / (2 * PI.toFloat())) % 1f in 0.36f..0.55f
    val r get() = when (kind) { Piece.BALLS -> 0.62f; Piece.TOPS -> 0.6f; else -> 0.95f }
    fun hits(px: Float, py: Float, t: Float): Boolean {
        if (kind == Piece.MALLETS && lift(t) > 0.12f) return false
        val dx = px - atX(t); val dy = py - atY(t); if (abs(dx) > r) return false
        return dx * dx + dy * dy < r * r
    }
}

/** A duckling that waits to join in. */
class Loose(val x: Float, val y: Float) { var taken = false }

/** It gets away when it has been run into [most] times and there is still something [left] of it. */
class Boss(val kind: BossKind, val whole: Int, val most: Int) {
    var left = whole; var x = 0f; var y = 0f
    /** Seconds since it was last bumped, or since it came. */
    var hurt = 9f; var charges = 0; var beaten = false
    /** True while it stands still and the flock runs at it. */
    var open = false
}

enum class What {
    FLIP, TICK, LEAVE, BEST, GOOD, RUSH, HIT, SNAP, FALL, EGG, NO_EGG, JOIN, KNOCK, BOSS_COMES, BOSS_BUMP, BOSS_AWAY, BOSS_BEATEN, HOME, TEN, WON, LOST,
}
class Event(val what: What, val x: Float, val y: Float, val n: Int)
