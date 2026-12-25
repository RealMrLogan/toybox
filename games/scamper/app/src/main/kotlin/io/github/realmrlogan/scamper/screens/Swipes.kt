package io.github.realmrlogan.scamper.screens

import kotlin.math.abs

enum class Swipe { LEFT, RIGHT, UP, DOWN }

/**
 * Finds swipes in a moving finger. One counts as soon as it has gone [far], without waiting for the finger to lift.
 * However long it goes on that way it stays one swipe, but the same finger can turn and make another.
 */
class Swipes(private val far: Float) {
    private var x = 0f
    private var y = 0f
    private var last: Swipe? = null

    fun down(x: Float, y: Float) { this.x = x; this.y = y; last = null }

    /** The swipe this step completes, or null. */
    fun move(toX: Float, toY: Float): Swipe? {
        val dx = toX - x
        val dy = toY - y
        if (dx == 0f && dy == 0f) return null
        val way = if (abs(dx) > abs(dy)) (if (dx > 0) Swipe.RIGHT else Swipe.LEFT) else (if (dy > 0) Swipe.DOWN else Swipe.UP)
        val new = way != last
        if (new && maxOf(abs(dx), abs(dy)) < far) return null
        // Still the same swipe: measure any turn from where the finger is now, not from where it began.
        x = toX; y = toY
        last = way
        return if (new) way else null
    }
}
