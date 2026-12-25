package io.github.realmrlogan.snackhorizon.scene

import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.Phase
import io.github.realmrlogan.snackhorizon.play.RADII
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

private const val PITCH_DEG = 56.0
private const val HALF_VIEW_DEG = 19.0 // half the vertical field of view
private val FOCAL = (1 / tan(Math.toRadians(HALF_VIEW_DEG))).toFloat()
private const val INSIDE = 1.2f        // so close to a new hole that it fills the view with black

/** Looks down at the player's hole from the near side, and backs away as it grows. Pure maths, so labels can use it too. */
class Camera {
    /** World to clip space, column by column, as OpenGL wants it. */
    val matrix = FloatArray(16)
    var x = 0f; private set
    var z = 0f; private set
    private var distance = 0f
    private var width = 1f
    private var height = 1f

    /** Where [project] put the point, in pixels. */
    var screenX = 0f; private set
    var screenY = 0f; private set

    fun resize(w: Float, h: Float) { width = w; height = h }

    /** Follows [journey]; [snap] jumps straight there, for a new game. */
    fun follow(journey: Journey, dt: Float, snap: Boolean = false) {
        val round = journey.round
        val hole = round.player
        val arriving = journey.arrival < 1f
        var want = 20f + 6.5f * RADII[hole.size - 1]
        if (width < height) want *= (height / width).toDouble().pow(0.55).toFloat() // upright screens: keep the sides in view
        if (round.phase == Phase.COLLAPSING || round.phase == Phase.OUTGROWN) want *= 1.5f
        if (snap || arriving) { x = hole.x; z = hole.z } else {
            val k = minOf(1f, 9f * dt)
            x += (hole.x - x) * k; z += (hole.z - z) * k
        }
        if (arriving) {
            val t = journey.arrival
            distance = INSIDE * (want / INSIDE).toDouble().pow((t * t * (3 - 2 * t)).toDouble()).toFloat()
        } else {
            distance += (want - distance) * if (snap) 1f else minOf(1f, 2.5f * dt)
        }
        look()
    }

    private fun look() {
        val pitch = Math.toRadians(PITCH_DEG)
        val s = sin(pitch).toFloat()
        val c = cos(pitch).toFloat()
        val near = distance * 0.1f
        val far = distance * 6f
        val a = (far + near) / (near - far)
        val b = 2 * far * near / (near - far)
        val fx = FOCAL * height / width
        // View space: right = (1,0,0), up = (0,c,-s), back = (0,s,c), eye = (x, s·distance, z + c·distance).
        val m = matrix
        m[0] = fx; m[4] = 0f; m[8] = 0f; m[12] = -fx * x
        m[1] = 0f; m[5] = FOCAL * c; m[9] = -FOCAL * s; m[13] = FOCAL * s * z
        // Depth along "back" is s·y + c·(wz - z) - distance.
        val d = -c * z - distance
        m[2] = 0f; m[6] = a * s; m[10] = a * c; m[14] = a * d + b
        m[3] = 0f; m[7] = -s; m[11] = -c; m[15] = -d
    }

    /** Finds the pixel for a point in the stage. False if it is behind the camera. */
    fun project(px: Float, py: Float, pz: Float): Boolean {
        val m = matrix
        val w = m[7] * py + m[11] * pz + m[15]
        if (w <= 0f) return false
        screenX = ((m[0] * px + m[12]) / w + 1) / 2 * width
        screenY = (1 - (m[5] * py + m[9] * pz + m[13]) / w) / 2 * height
        return true
    }

    /** Whether anything within [reach] of a point on the ground could be on screen. */
    fun sees(px: Float, pz: Float, reach: Float): Boolean {
        val m = matrix
        val w = m[11] * pz + m[15]
        if (w + reach <= 0f) return false
        val cx = m[0] * px + m[12]
        val cy = m[9] * pz + m[13]
        return abs(cx) < w + reach * (1 + m[0]) && abs(cy) < w + reach * (1 + FOCAL)
    }
}
