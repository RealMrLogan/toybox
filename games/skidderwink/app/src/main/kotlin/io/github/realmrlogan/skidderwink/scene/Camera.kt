package io.github.realmrlogan.skidderwink.scene

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.tan

/** Where the view is from. */
enum class Shot {
    /** Over the table, going along with the player. */
    RACE,
    /** The whole table, for two players. */
    TABLE,
    /** Slowly round a race that nobody plays, behind the menus. */
    TITLE,
    /** One car, close up. */
    GARAGE,
}

private const val NEAR = 4f
private const val FAR = 160f
private const val VIEW = 0.27f          // tangent of half the view, from top to bottom
private const val TILT = 0.98f          // radians down from level
private const val HALF_X = 21.5f        // what has to be seen of the table
private const val HALF_Z = 14f
private const val CLOSER = 0.72f        // how much nearer a single player's view is
private const val ALONG = 0.62f         // how much of the player's way it goes along with

/** Looks down at the table. Pure maths. On a screen that is higher than wide the table is seen from its side. */
class Camera {
    /** World to clip space, column by column, as OpenGL wants it. */
    val matrix = FloatArray(16)
    /** Halfway between the sun and the eye. */
    val gleam = FloatArray(3)
    private var width = 1f
    private var height = 1f
    private var x = 0f
    private var z = 0f
    private var shot: Shot? = null
    private var spin = 0f
    /** Moves the picture aside, in screens' halves, so that a card doesn't cover what matters. */
    var toSide = 0f
    var toTop = 0f
    /** For the garage: how far the car is turned. */
    val turn get() = spin

    fun resize(w: Float, h: Float) { width = w; height = h }

    /** [atX], [atZ] is the player's car. */
    fun follow(want: Shot, atX: Float, atZ: Float, dt: Float) {
        val snap = want != shot
        shot = want
        spin = (spin + dt) % 1000f
        val upright = height > width
        val far = whole(upright)
        when (want) {
            Shot.RACE -> {
                val k = if (snap) 1f else 1f - 1f / (1f + 3.2f * dt)
                x += (atX * ALONG - x) * k; z += (atZ * ALONG - z) * k
                look(x, z, far * CLOSER, TILT, if (upright) HALF_TURN / 2 else 0f)
            }
            Shot.TABLE -> look(0f, 0f, far, TILT + 0.1f, if (upright) HALF_TURN / 2 else 0f)
            Shot.TITLE -> look(0f, 1f, far * 0.62f, 0.72f, 0.35f + 0.25f * sin(spin * 0.12f) + if (upright) HALF_TURN / 2 else 0f)
            Shot.GARAGE -> look(0f, 0f, 16f * max(1f, 1.1f * height / width), 0.42f, 0f, 0.75f)
        }
    }

    /** How far away the whole table fits the screen. */
    private fun whole(upright: Boolean): Float {
        val aspect = width / height
        val across = if (upright) HALF_Z else HALF_X; val along = if (upright) HALF_X else HALF_Z
        return max(across / (VIEW * aspect), along * sin(TILT) / VIEW) + along * cos(TILT)
    }

    private fun look(tx: Float, tz: Float, far: Float, tilt: Float, yaw: Float, ty: Float = 0f) {
        // Back is from the target to the eye; right and up follow.
        val bx = cos(tilt) * sin(yaw); val by = sin(tilt); val bz = cos(tilt) * cos(yaw)
        val rx = cos(yaw); val rz = -sin(yaw)
        val ux = by * rz; val uy = bz * rx - bx * rz; val uz = -by * rx
        val ex = tx + bx * far; val ey = ty + by * far; val ez = tz + bz * far
        val aspect = width / height
        val fy = 1 / VIEW; val fx = fy / aspect
        val a = (FAR + NEAR) / (NEAR - FAR); val b = 2 * FAR * NEAR / (NEAR - FAR)
        val dr = -(rx * ex + rz * ez); val du = -(ux * ex + uy * ey + uz * ez); val db = -(bx * ex + by * ey + bz * ez)
        val m = matrix
        m[3] = -bx; m[7] = -by; m[11] = -bz; m[15] = -db
        m[0] = fx * rx + toSide * m[3]; m[4] = toSide * m[7]; m[8] = fx * rz + toSide * m[11]; m[12] = fx * dr + toSide * m[15]
        m[1] = fy * ux + toTop * m[3]; m[5] = fy * uy + toTop * m[7]; m[9] = fy * uz + toTop * m[11]; m[13] = fy * du + toTop * m[15]
        m[2] = a * bx; m[6] = a * by; m[10] = a * bz; m[14] = a * db + b
        val sx = -0.426f; val sy = 0.853f; val sz = 0.298f // SUN, in Shaders.kt
        val l = kotlin.math.sqrt((bx + sx) * (bx + sx) + (by + sy) * (by + sy) + (bz + sz) * (bz + sz))
        gleam[0] = (bx + sx) / l; gleam[1] = (by + sy) / l; gleam[2] = (bz + sz) / l
    }

    private companion object { const val HALF_TURN = Math.PI.toFloat() }
}
