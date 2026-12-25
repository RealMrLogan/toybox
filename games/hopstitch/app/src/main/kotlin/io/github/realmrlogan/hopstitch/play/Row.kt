package io.github.realmrlogan.hopstitch.play

import kotlin.math.floor

const val EDGE = 5              // Purl can go this many squares to either side of the middle
const val SPAN = 28f            // what drives off one side comes back on the other this far away
const val NOBODY = 99

const val WARNING_S = 1.3f      // the zip's teeth shake this long before the slider comes
const val SLIDER_SPEED = 21f
const val SLIDER_LONG = 1.6f

// Where in its turn a needle does what, from 0 to 1.
private const val PEEKS = 0.34f
private const val RISES = 0.52f
private const val SINKS = 0.90f

// And the paw.
const val PAW_SHOWS = 0.18f
const val PAW_LANDS = 0.54f
const val PAW_LIFTS = 0.74f
const val PAW_REACH = 1.45f     // squares to each side of its middle

/** Something that stands in the way, or nothing. */
enum class Prop { NONE, TREE, BUSH, BLOOM }

/**
 * One row of the blanket. Everything on it that moves is worked out from the time alone,
 * so nothing has to be stepped and a scripted player can look ahead.
 */
class Row(val ground: Ground, val blanket: Blanket) {
    // ---- Standing on it
    val props = Array(2 * EDGE + 1) { Prop.NONE }
    /** Where a button lies, and where the nest stands, or [NOBODY]. */
    var button = NOBODY
    var basket = NOBODY

    // ---- Driving or floating along it: the middles of the cars or rafts when the clock starts
    var speed = 0f              // squares a second, to the right if more than 0
    var starts = FloatArray(0)
    var longs = FloatArray(0)
    /** A number for each, for the drawing to pick its looks by. */
    var looks = IntArray(0)

    // ---- Taking turns: a zip, needles and a cushion
    var turn = 1f               // seconds
    var late = 0f               // seconds
    /** How much later in their turn the needles are from one square to the next. */
    var ripple = 0.5f

    /** For loose stitches: when each square was first stepped on, or a negative number. */
    val stepped = if (ground == Ground.LOOSE) FloatArray(2 * EDGE + 1) { -1f } else NONE

    val safe get() = ground == Ground.GRASS || ground == Ground.NEST || ground == Ground.HOME

    fun prop(col: Int) = if (col in -EDGE..EDGE) props[col + EDGE] else Prop.TREE
    fun blocked(col: Int) = prop(col) != Prop.NONE || (col == basket && ground == Ground.NEST)

    /** The middle of car or raft [i] at [time]. */
    fun place(i: Int, time: Float) = wrap(starts[i] + speed * time)

    /** The car or raft that covers [x] at [time], give or take [spare] squares, or -1. */
    fun over(x: Float, time: Float, spare: Float): Int {
        for (i in starts.indices) if (kotlin.math.abs(place(i, time) - x) <= longs[i] / 2 + spare) return i
        return -1
    }

    private fun into(time: Float) = (time + late).mod(turn)

    /** Where the zip's slider is, or [NOBODY] while it's away. */
    fun slider(time: Float): Float {
        val left = turn - into(time)
        val pass = SPAN / SLIDER_SPEED
        if (left > pass) return NOBODY.toFloat()
        val x = SPAN / 2 - left * SLIDER_SPEED
        return if (speed < 0) -x else x
    }

    /** From 0 to 1 as the zip's slider gets near; 0 while there's nothing to fear. */
    fun warning(time: Float): Float {
        val left = turn - into(time) - SPAN / SLIDER_SPEED
        return if (left < 0f) 1f else (1f - left / WARNING_S).coerceIn(0f, 1f)
    }

    /** How far out the needle in square [col] is, from 0 to 1. Its point peeks out first, as a warning. */
    fun needle(col: Int, time: Float): Float {
        val f = (time / turn + late + col * ripple).mod(1f)
        return when {
            f < PEEKS -> 0f
            f < RISES -> 0.16f * minOf(1f, (f - PEEKS) * 12f)
            f < SINKS -> minOf(1f, 0.16f + (f - RISES) * turn * 9f)
            else -> maxOf(0f, 1f - (f - SINKS) * turn * 7f)
        }
    }

    /** How far through its turn the paw is, from 0 to 1. */
    fun paw(time: Float) = into(time) / turn

    /** The middle of the squares the paw goes for this time. */
    fun pawAt(time: Float): Int {
        val n = floor((time + late) / turn).toInt()
        return (scatter(n * 31 + looks[0]) and 0xFFFF) % (2 * EDGE - 1) - (EDGE - 1)
    }

    fun pawDown(time: Float) = paw(time) in PAW_LANDS..PAW_LIFTS

    companion object {
        private val NONE = FloatArray(0)
        fun wrap(x: Float) = (x + SPAN / 2).mod(SPAN) - SPAN / 2
    }
}

/** The same jumbled number for the same [n], every time. */
fun scatter(n: Int): Int { var h = n * 374761393 + 668265263; h = (h xor (h ushr 13)) * 1274126177; return h xor (h ushr 16) and Int.MAX_VALUE }
