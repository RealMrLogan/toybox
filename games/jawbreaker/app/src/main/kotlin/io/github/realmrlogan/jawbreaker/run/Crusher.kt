package io.github.realmrlogan.jawbreaker.run

/**
 * The Scrapyard's boss: a walking car press that marches ahead of the player with its press hanging out behind it.
 * It lifts the press as a warning, slams it, and then has to drag it free. That is the moment to bite.
 */
class Crusher(startX: Float, track: Track) : Boss(startX, track, heartArmour = 400f, bolts = 120) {
    enum class State { MARCH, RAISE, STUCK }

    var state = State.MARCH; private set
    /** 0 = resting on the ground, 1 = lifted right up. */
    var lift = CARRY; private set
    private var clock = 2f

    val pressX get() = x - PRESS_BACK
    var pressY = 0f; private set
    override val open get() = state == State.STUCK
    override val wallX get() = if (open) pressX - PRESS_HALF else x - BODY_HALF
    override val second = Shot.Load.BARREL
    override val broken = "Piston broken!"
    override val downed = "Crushed the Crusher!"

    override fun act(dt: Float, run: Run) {
        val gap = pressX - run.jawTip
        clock -= dt
        roll(dt, when {
            open -> 1.5f
            gap > 16f -> 3f    // waits for a player who has fallen back
            gap > 7f -> 8f
            else -> 9.5f
        })
        when (state) {
            State.MARCH -> {
                lift += (CARRY - lift) * minOf(1f, 4 * dt)
                if (clock <= 0f && gap < REACT_GAP) { enter(State.RAISE, RAISE_S); run.events += Event(Effect.RAISE, pressX, pressY) }
            }
            State.RAISE -> {
                lift += (1f - lift) * minOf(1f, 6 * dt)
                if (clock <= 0f) { lift = 0f; enter(State.STUCK, STUCK_S); slam(run) }
            }
            State.STUCK -> if (clock <= 0f) enter(State.MARCH, MARCH_S)
        }
        pressY = run.track.groundY(pressX) - lift * LIFT_M
    }

    private fun slam(run: Run) {
        run.events += Event(Effect.SLAM, pressX, run.track.groundY(pressX))
        if (run.jawTip <= pressX - PRESS_HALF) return
        run.harm(SLAM_DAMAGE)
        run.player.vx = -5.5f; run.player.vy = -4f
    }

    private fun enter(next: State, seconds: Float) { state = next; clock = seconds }

    /** Losing a piston also shakes the press loose. */
    override fun shakenOff() = enter(State.MARCH, MARCH_S)

    companion object {
        const val PRESS_BACK = 5f     // from its middle back to the press
        const val PRESS_HALF = 1.5f
        const val BODY_HALF = 2.6f
        const val LIFT_M = 4.2f
        const val SLAM_DAMAGE = 36f
        private const val CARRY = 0.7f
        private const val REACT_GAP = 4.5f
        private const val MARCH_S = 2.2f
        private const val RAISE_S = 1.1f
        private const val STUCK_S = 3.1f
    }
}
