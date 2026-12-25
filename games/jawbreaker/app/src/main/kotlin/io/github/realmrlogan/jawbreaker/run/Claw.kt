package io.github.realmrlogan.jawbreaker.run

import kotlin.math.abs

/**
 * The Shipyard's boss: a crane that walks ahead and hunts with a claw on a chain. The claw drops where the player is
 * heading. Slow down so that it lands in front, and it is stuck there for a while. That is the moment to bite.
 */
class Claw(startX: Float, track: Track) : Boss(startX, track, heartArmour = 520f, bolts = 700) {
    enum class State { HUNT, AIM, STUCK }

    var state = State.HUNT; private set
    var clawX = startX - 6f; private set
    var clawY = -HIGH; private set
    private var clock = 2.5f

    override val open get() = state == State.STUCK
    /** The crane itself is out of reach; only a claw that landed in front is in the way. */
    override val wallX get() = if (open && inFront) clawX - CLAW_HALF else x - 3f
    private var inFront = false
    override val second = Shot.Load.ROCK
    override val broken = "Chain snapped!"
    override val downed = "You clawed the Claw!"

    override fun act(dt: Float, run: Run) {
        val p = run.player
        val gap = x - run.jawTip
        val cruise = p.spec.topSpeed * 0.8f
        roll(dt, when {
            open && inFront -> 1.5f
            gap > 17f -> 3f
            gap > 11f -> cruise * 0.85f
            else -> cruise * 1.3f
        })
        clock -= dt
        val ground = run.track.groundY(clawX)
        when (state) {
            State.HUNT -> {
                clawX += (p.x + p.vx * 0.9f - clawX) * minOf(1f, 4 * dt)
                clawY += (ground - HIGH - clawY) * minOf(1f, 5 * dt)
                if (clock <= 0f) { state = State.AIM; clock = AIM_S; clawX = p.x + p.vx * AIM_S; run.events += Event(Effect.RAISE, clawX, clawY) }
            }
            State.AIM -> {
                // Hangs still for most of the warning, then falls.
                val fall = 1 - (clock / FALL_S).coerceIn(0f, 1f)
                clawY = ground - HIGH * (1 - fall * fall)
                if (clock <= 0f) land(run, ground)
            }
            State.STUCK -> { clawY = ground; if (clock <= 0f) lift() }
        }
    }

    private fun land(run: Run, ground: Float) {
        clawY = ground
        state = State.STUCK; clock = STUCK_S
        inFront = run.jawTip < clawX + 0.5f
        run.events += Event(Effect.SLAM, clawX, ground)
        if (!inFront) clock = 0.8f
        if (abs(run.player.x - clawX) > REACH || run.player.y < ground - 3.5f) return
        run.harm(DAMAGE)
        run.player.vy = -5f; run.player.vx = -4f
        run.player.x = minOf(run.player.x, clawX - CLAW_HALF - run.player.spec.jawX)
        inFront = true
    }

    private fun lift() { state = State.HUNT; clock = if (hearts == 1) HUNT_S * 0.6f else HUNT_S; inFront = false }
    override fun shakenOff() = lift()

    companion object {
        const val HIGH = 6.2f
        const val CLAW_HALF = 1.3f
        private const val REACH = 1.9f
        private const val DAMAGE = 32f
        private const val HUNT_S = 1.8f
        const val AIM_S = 1.1f
        private const val FALL_S = 0.3f
        private const val STUCK_S = 3f
    }
}
