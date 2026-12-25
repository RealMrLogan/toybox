package io.github.realmrlogan.scamper.scene

import io.github.realmrlogan.scamper.play.Runner
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where a hat sits on an animal: metres from where its head turns, how many degrees it tips back, and its size.
 * Copied from the art set's manifest; a test keeps the two the same.
 */
class Seat(val x: Float, val y: Float, val z: Float, val tip: Float, val scale: Float) {
    /** From the hat to the head, column by column. */
    val matrix = FloatArray(16).also { m ->
        val a = Math.toRadians(-tip.toDouble())
        val c = cos(a).toFloat() * scale; val s = sin(a).toFloat() * scale
        m[0] = scale; m[5] = c; m[6] = s; m[9] = -s; m[10] = c
        m[12] = x; m[13] = y; m[14] = z; m[15] = 1f
    }
}

fun seatOf(r: Runner) = SEATS[r.ordinal]

private val SEATS = listOf(
    Seat(0f, 0.53f, -0.11f, 20f, 1f),
    Seat(0f, 0.43f, -0.13f, 24f, 1f),
    Seat(0f, 0.53f, 0f, 4f, 1.15f),
    Seat(0f, 0.57f, -0.11f, 18f, 1f),
    Seat(0f, 0.55f, -0.03f, 6f, 1.32f),
    Seat(0f, 0.53f, -0.1f, 18f, 1f),
)
