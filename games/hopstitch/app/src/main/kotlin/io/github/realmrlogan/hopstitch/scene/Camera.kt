package io.github.realmrlogan.hopstitch.scene

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** Where the view is from. */
enum class Shot(val tilt: Float, val turn: Float, val across: Float, val along: Float, val ahead: Float, val up: Float) {
    /** High up behind Purl, with the way ahead filling the screen. */
    PLAY(49f, 11f, 7.5f, 7.6f, 1.9f, 0f),
    /** The meadow at home. */
    MEADOW(30f, 0f, 5.2f, 4.9f, 1.0f, 0.75f),
    /** Close up, for trying on a jumper. */
    FITTING(14f, 0f, 2.4f, 2.5f, 0f, 0.2f),
}

private const val VIEW_DEG = 27f

/** Looks down at the blanket, where up the blanket is -z. Pure maths. */
class Camera {
    /** World to clip space, column by column, as OpenGL wants it. */
    val matrix = FloatArray(16)
    /** What it looks at. */
    var x = 0f; private set
    var z = 0f; private set
    /** The rows and squares worth drawing around what it looks at. */
    var nearRow = 6; private set
    var farRow = 14; private set
    var wide = 9f; private set

    /** Moves the picture over to make room for a card: to the right and up, as parts of half the screen. */
    var toSide = 0f
    var toTop = 0f
    private var side = 0f
    private var top = 0f

    private var width = 1f
    private var height = 1f
    private var shot: Shot? = null

    fun resize(w: Float, h: Float) { width = w; height = h; shot = null }

    /** Goes after a thing at [toX], [toRow]. It gets there gently, unless the [want]ed shot is new. */
    fun follow(want: Shot, toX: Float, toRow: Float, dt: Float) {
        val new = want != shot
        shot = want
        val k = if (new) 1f else min(1f, 6f * dt)
        x += (toX - x) * k
        z += (toRow - z) * k
        side += (toSide - side) * k
        top += (toTop - top) * k
        look(want)
    }

    fun jump() { shot = null }

    private fun look(s: Shot) {
        val t = tan(Math.toRadians(VIEW_DEG / 2.0)).toFloat()
        val aspect = width / height
        val far = max(s.along / (2 * t), s.across / (2 * t * aspect)) // far enough back to fit both ways
        val high = 2 * t * far
        val tilt = Math.toRadians(s.tilt.toDouble()).toFloat()
        val turn = Math.toRadians(s.turn.toDouble()).toFloat()
        // A tall screen has more rows ahead, and Purl stays in the lower part of it.
        val ahead = s.ahead + if (s == Shot.PLAY) (high - s.along) * 0.22f else 0f
        nearRow = (high / 2 / sin(tilt) * (1f + max(0f, top)) - ahead).toInt() + 3
        farRow = (high / 2 / sin(tilt) * 1.25f + ahead).toInt() + 3
        wide = high * aspect / 2 * (1.18f + abs(side)) + 1.5f

        val bx = sin(turn) * cos(tilt); val by = sin(tilt); val bz = cos(turn) * cos(tilt) // from what it looks at, back to it
        val rx = cos(turn); val rz = -sin(turn)
        val ux = by * rz; val uy = bz * rx - bx * rz; val uz = -by * rx
        val tx = x + sin(-turn) * ahead; val tz = -z - ahead * cos(turn); val ty = s.up
        val ex = tx + bx * far; val ey = ty + by * far; val ez = tz + bz * far
        val fy = 1 / t; val fx = fy / aspect
        val n = max(0.5f, far - 16f); val f = far + 34f
        val a = (f + n) / (n - f); val b = 2 * f * n / (n - f)
        val dr = -(rx * ex + rz * ez); val du = -(ux * ex + uy * ey + uz * ez); val db = -(bx * ex + by * ey + bz * ez)
        val m = matrix
        m[0] = fx * rx; m[4] = 0f; m[8] = fx * rz; m[12] = fx * dr
        m[1] = fy * ux; m[5] = fy * uy; m[9] = fy * uz; m[13] = fy * du
        m[2] = a * bx; m[6] = a * by; m[10] = a * bz; m[14] = a * db + b
        m[3] = -bx; m[7] = -by; m[11] = -bz; m[15] = -db
        for (i in 0..12 step 4) { m[i] += side * m[i + 3]; m[i + 1] += top * m[i + 3] }
    }
}
