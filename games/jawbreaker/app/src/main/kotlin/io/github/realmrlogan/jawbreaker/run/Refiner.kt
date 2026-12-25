package io.github.realmrlogan.jawbreaker.run

/**
 * The Refinery's boss: a walking refinery. It throws kegs with a lit fuse. Reaching one in time bats it back, and that is
 * the only thing that opens the tanks. Once it is damaged it mixes in the Smelter's molten metal.
 */
class Refiner(startX: Float, track: Track) : Boss(startX, track, heartArmour = 1500f, bolts = 500) {
    private var clock = 2.5f
    private var thrown = 0
    /** Seconds it stays open after a keg hits it. */
    var stunned = 0f; private set
    var recoil = 0f; private set

    override val open get() = stunned > 0f
    override val wallX get() = x - BODY_HALF
    override val broken = "Tank burst!"
    override val downed = "You ate the Refiner!"

    override fun act(dt: Float, run: Run) {
        val gap = wallX - run.jawTip
        val cruise = run.player.spec.topSpeed * 0.72f
        stunned = maxOf(0f, stunned - dt)
        recoil = maxOf(0f, recoil - dt * 3)
        roll(dt, when {
            open -> 2f
            gap > 14f -> 4f
            gap > 9f -> cruise * 0.8f
            else -> cruise * 1.1f
        })
        if (open) return
        clock -= dt
        if (clock > 0f) return
        thrown++
        recoil = 1f
        clock = when (hearts) { HEARTS -> 2.4f; 2 -> 1.9f; else -> 1.5f }
        val slag = hearts < HEARTS && thrown % 2 == 0
        val toX = run.player.x + run.player.vx * FLIGHT_S + if (slag) 0f else 5f
        run.shots += Shot.lob(if (slag) Shot.Load.SLAG else Shot.Load.KEG, x, y - 5.5f, minOf(toX, wallX + speed * FLIGHT_S - 1.5f), FLIGHT_S, run.track)
        run.events += Event(Effect.LOB, x, y - 5)
    }

    /** Hit by its own keg. */
    fun stun() { stunned = STUN_S }
    override fun shakenOff() { stunned = 0f; clock = 1.8f }

    companion object {
        const val BODY_HALF = 3.4f
        private const val FLIGHT_S = 1.1f
        private const val STUN_S = 3.3f
    }
}
