package io.github.realmrlogan.wigglewatt.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Distance between two points that a body is remembered by. */
const val SPACING = 0.4f
const val CAP = 400            // points in the longest body, and a little over
const val LEAST_WATTS = 9f     // hurrying never takes more than this leaves
const val START_WATTS = 12f
private const val LONGEST = 150f

fun wrap(a: Float): Float { var x = a; while (x > PI) x -= (2 * PI).toFloat(); while (x < -PI) x += (2 * PI).toFloat(); return x }

/** A creature of glowing glass tube. Its body is the way its head has gone: a ring of points, the newest one last. */
class Wiggler(val id: Int) {
    var skin = Skin.WATT
    var temper = Temper.NIBBLER
    var alive = false
    var x = 0f; var y = 0f
    var heading = 0f
    /** Where it wants to go. It turns there as fast as it can. */
    var want = 0f
    var hurry = false
    /** How bright it is. The body gets longer with it. */
    var watts = START_WATTS
    /** Seconds left of each thing it has. */
    var insulated = 0f; var magnet = 0f; var surge = 0f
    /** Seconds till it's back, once it has fizzled out. */
    var away = 0f
    /** Extra speed, from a bumper. */
    var kick = 0f
    var think = 0f; var gx = 0f; var gy = 0f
    var turnOf = 1f
    /** For the drawing: how much faster than usual it goes, smoothed, and a blink of light for what it eats. */
    var rush = 0f; var gulp = 0f
    /** Its nose is on its own body, so the ring has been counted. */
    var closed = false

    val nx = FloatArray(CAP); val ny = FloatArray(CAP)
    var newest = 0; var count = 0
    /** The part of [SPACING] gone since the last point. */
    var since = 0f

    val long: Float get() = min(LONGEST, if (watts < 60f) watts else 60f + (watts - 60f) * 0.6f)
    /** Half as thick as it is. */
    val r: Float get() = 0.40f + 0.30f * min(1f, long / 120f)
    val points: Int get() = min(count, (long / SPACING).toInt())
    /** The [i]th point from the head backwards. */
    fun slot(i: Int): Int { val s = newest - i; return if (s < 0) s + CAP else s }

    fun turnRate() = 4.3f / (1f + long / 170f)

    fun aim(dt: Float) {
        val d = wrap(want - heading); val most = turnRate() * dt
        heading = if (abs(d) <= most) want else wrap(heading + if (d > 0) most else -most)
    }
    fun ahead(d: Float) = x + cos(heading) * d
    fun aheadY(d: Float) = y + sin(heading) * d
}
