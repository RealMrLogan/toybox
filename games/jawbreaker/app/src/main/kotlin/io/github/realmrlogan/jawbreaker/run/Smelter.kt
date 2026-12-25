package io.github.realmrlogan.jawbreaker.run

/**
 * The Foundry's boss: a blast furnace on tracks. It lobs molten metal at where the player is heading, so a change
 * of speed dodges it. After a few throws it has to open its door to cool down. That is the moment to bite.
 */
class Smelter(startX: Float, track: Track) : Boss(startX, track, heartArmour = 520f, bolts = 200) {
    private var throwsLeft = THROWS
    private var clock = 2.5f
    override var open = false; private set
    /** 0 = shut, 1 = wide open. */
    var door = 0f; private set
    /** 1 just after a throw, fading to 0. */
    var recoil = 0f; private set

    override val wallX get() = x - BODY_HALF
    override val second = Shot.Load.BARREL
    override val broken = "Furnace cracked!"
    override val downed = "Smelted the Smelter!"

    override fun act(dt: Float, run: Run) {
        val gap = wallX - run.jawTip
        clock -= dt
        door += ((if (open) 1f else 0f) - door) * minOf(1f, 7 * dt)
        recoil = maxOf(0f, recoil - dt * 3)
        val cruise = run.player.spec.topSpeed * 0.72f
        roll(dt, when {
            open -> 2f
            gap > 12f -> 4f
            gap > 7f -> cruise * 0.85f
            else -> cruise
        })
        if (clock > 0f) return
        if (open) { shut(); return }
        if (throwsLeft == 0) {
            open = true; clock = OPEN_S
            run.events += Event(Effect.STEAM, wallX, y - 2)
            return
        }
        throwsLeft--
        clock = if (throwsLeft == 0) FLIGHT_S + 0.5f else BETWEEN_S
        recoil = 1f
        val toX = minOf(run.player.x + run.player.vx * FLIGHT_S, wallX + speed * FLIGHT_S - 1.5f)
        run.shots += Shot.lob(Shot.Load.SLAG, x - 0.4f, y - 6f, toX, FLIGHT_S, run.track)
        run.events += Event(Effect.LOB, x, y - 6)
    }

    private fun shut() { open = false; throwsLeft = THROWS; clock = 1.4f }
    override fun shakenOff() = shut()

    companion object {
        const val BODY_HALF = 3.1f
        private const val THROWS = 3
        private const val FLIGHT_S = 1.15f
        private const val BETWEEN_S = 1.1f
        private const val OPEN_S = 3.8f
    }
}
