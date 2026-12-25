package io.github.realmrlogan.moonmelt.play

import kotlin.math.abs
import kotlin.math.hypot

/** Height of the line that glass mustn't stay above. The floor is at 0, and up is up. */
const val LINE = 11f
/** Where the glass of the jar ends, a little over the line. */
const val RIM = 11.6f

/**
 * A jar's inside, given as the left half of its outline from the rim to the middle of the floor. Corners get rounded.
 * [walls] holds x, y pairs from the left rim, round the floor, to the right rim.
 */
enum class Jar(vararg half: Float) {
    TUMBLER(-4.75f, RIM, -4.55f, 0f, 0f, 0f),
    BOWL(-5f, RIM, -5f, 4.2f, -4.1f, 1.2f, -2.2f, 0f, 0f, 0f),
    PEAR(-3.7f, RIM, -3.8f, 8.6f, -5.2f, 5.6f, -5.1f, 0f, 0f, 0f),
    TUB(-5.4f, RIM, -5.4f, 0f, 0f, 0f),
    VASE(-5.1f, RIM, -4.6f, 6.5f, -3.1f, 0f, 0f, 0f),
    TWIN(-5.1f, RIM, -5.1f, 0f, -1.7f, 0f, -0.9f, 1.7f, 0f, 1.8f),
    BELL(-3.9f, RIM, -4f, 6f, -5.3f, 0f, 0f, 0f);

    val walls: FloatArray
    /** Which corners of [walls] stick into the jar. Only those can be hit: a smooth wall mustn't trip glass at its seams. */
    val points: BooleanArray
    /** Half the opening. */
    val mouth = abs(half[0])
    /** Half the widest part. */
    val widest: Float

    init {
        var p = half.toList().chunked(2) + half.toList().chunked(2).dropLast(1).reversed().map { (x, y) -> listOf(-x, y) }
        repeat(4) { p = listOf(p.first()) + p.zipWithNext().flatMap { (a, b) -> // cut every corner, four times over
            val short = CUT.coerceAtMost(0.25f * dist(a, b)) / dist(a, b)
            listOf(mix(a, b, short), mix(a, b, 1 - short))
        } + listOf(p.last()) }
        walls = p.flatten().toFloatArray()
        points = BooleanArray(p.size) { i ->
            if (i == 0 || i == p.lastIndex) false else {
                val (ax, ay) = p[i - 1]; val (x, y) = p[i]; val (bx, by) = p[i + 1]
                (x - ax) * (by - y) - (y - ay) * (bx - x) < -1e-5f
            }
        }
        widest = p.maxOf { abs(it[0]) }
    }
}

private const val CUT = 1.1f // of a corner, at most
private fun dist(a: List<Float>, b: List<Float>) = hypot(a[0] - b[0], a[1] - b[1]).coerceAtLeast(1e-4f)
private fun mix(a: List<Float>, b: List<Float>, k: Float) = listOf(a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k)

/** Something round and fixed inside the jar. With a [spin], in turns a second, it carries round whatever rests on it. */
class Peg(val x: Float, val y: Float, val r: Float, val spin: Float = 0f)
