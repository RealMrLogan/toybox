package io.github.realmrlogan.scamper.screens

import kotlin.math.abs

enum class Swipe { LEFT, RIGHT, UP, DOWN }

/**
 * Finds swipes in a moving finger. One counts as soon as it has gone [far], without waiting for the finger to lift,
 * and the same finger can go on to make another. Going on the same way takes [again] as far, so one long swipe is one move.
 */
class Swipes(private val far: Float, private val again: Float = 3f) {
    private var x = 0f
    private var y = 0f
    private var last: Swipe? = null

    fun down(x: Float, y: Float) { this.x = x; this.y = y; last = null }

    /** The swipe this step completes, or null. */
    fun move(toX: Float, toY: Float): Swipe? {
        val dx = toX - x
        val dy = toY - y
        val way = if (abs(dx) > abs(dy)) (if (dx > 0) Swipe.RIGHT else Swipe.LEFT) else (if (dy > 0) Swipe.DOWN else Swipe.UP)
        if (maxOf(abs(dx), abs(dy)) < if (way == last) far * again else far) return null
        x = toX; y = toY
        last = way
        return way
    }
}
