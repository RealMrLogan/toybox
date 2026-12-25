package io.github.realmrlogan.jawbreaker.run

/**
 * The boss: a walking car press that marches ahead of the player with its press hanging out behind it.
 * It lifts the press as a warning, slams it, and then has to drag it free. That is the moment to bite.
 */
class Crusher(startX: Float, track: Track) {
    enum class State { MARCH, RAISE, STUCK }

    var x = startX; private set
    var y = track.groundY(startX); private set
    var state = State.MARCH; private set
    var speed = 0f; private set
    /** 0 = resting on the ground, 1 = lifted right up. */
    var lift = CARRY; private set
    var pistons = PISTONS; private set
    var stride = 0f; private set
    var hurt = 0f; private set
    private var left = PISTON_ARMOUR
    private var clock = 2f

    val beaten get() = pistons == 0
    val health get() = if (beaten) 0f else (pistons - 1 + left / PISTON_ARMOUR) / PISTONS
    val pressX get() = x - PRESS_BACK
    var pressY = 0f; private set
    /** Nothing gets past here: the press while it is down, the body otherwise. */
    val wallX get() = if (state == State.STUCK) pressX - PRESS_HALF else x - BODY_HALF

    fun step(dt: Float, playerTip: Float, track: Track) {
        val gap = pressX - playerTip
        clock -= dt
        hurt = maxOf(0f, hurt - dt * 4)
        val want = when {
            state == State.STUCK -> 1.5f
            gap > 16f -> 3f    // waits for a player who has fallen back
            gap > 7f -> 8f
            else -> 9.5f
        }
        speed += (want - speed) * minOf(1f, 5 * dt)
        x += speed * dt
        stride += speed * dt
        y = track.groundY(x)
        when (state) {
            State.MARCH -> {
                lift += (CARRY - lift) * minOf(1f, 4 * dt)
                if (clock <= 0f && gap < REACT_GAP) enter(State.RAISE, RAISE_S)
            }
            State.RAISE -> {
                lift += (1f - lift) * minOf(1f, 6 * dt)
                if (clock <= 0f) { lift = 0f; enter(State.STUCK, STUCK_S) }
            }
            State.STUCK -> if (clock <= 0f) enter(State.MARCH, MARCH_S)
        }
        pressY = track.groundY(pressX) - lift * LIFT_M
    }

    private fun enter(next: State, seconds: Float) { state = next; clock = seconds }

    /** Returns true when the bite breaks a piston; that also shakes the press loose. */
    fun bitten(damage: Float): Boolean {
        hurt = 1f
        left -= damage
        if (left > 0f) return false
        pistons--
        left = PISTON_ARMOUR
        enter(State.MARCH, MARCH_S)
        return true
    }

    companion object {
        const val PISTONS = 3
        const val PRESS_BACK = 5f     // from its middle back to the press
        const val PRESS_HALF = 1.5f
        const val BODY_HALF = 2.6f
        const val LIFT_M = 4.2f
        const val SLAM_DAMAGE = 36f
        const val BOLTS = 120
        private const val CARRY = 0.7f
        private const val PISTON_ARMOUR = 300f
        private const val REACT_GAP = 4.5f
        private const val MARCH_S = 2.2f
        private const val RAISE_S = 1.1f
        private const val STUCK_S = 2.8f
    }
}
