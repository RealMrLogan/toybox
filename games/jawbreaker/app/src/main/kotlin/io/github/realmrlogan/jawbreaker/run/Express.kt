package io.github.realmrlogan.jawbreaker.run

/**
 * The Rail Depot's boss: an engine that runs away with three wagons, one for each part to bite off. Its last wagon
 * drops barrels that hop back along the track. It is always worth a bite, but it can only be caught when it runs short of steam.
 */
class Express(startX: Float, track: Track) : Boss(startX, track, heartArmour = 680f, bolts = 300) {
    private var clock = 5f
    private var barrel = 2f
    /** Out of steam: slow enough to catch. */
    var tired = false; private set

    override val open get() = true
    /** The back of the last wagon that is left. */
    override val wallX get() = x - ENGINE_BACK - hearts * WAGON
    override val second = Shot.Load.ROCK
    override val broken = "Wagon eaten!"
    override val downed = "End of the line!"

    override fun act(dt: Float, run: Run) {
        val gap = wallX - run.jawTip
        val top = run.player.spec.topSpeed
        clock -= dt
        roll(dt, when {
            tired -> top * 0.45f
            gap > 13f -> top * 0.7f
            gap < 7f -> top * 1.35f
            else -> top
        })
        if (clock <= 0f) {
            tired = !tired
            clock = if (tired) TIRED_S else RUN_S
            run.events += Event(if (tired) Effect.STEAM else Effect.HORN, x, y - 3)
        }
        barrel -= dt
        if (tired || barrel > 0f) return
        barrel = BARREL_S
        run.shots += Shot(Shot.Load.BARREL, wallX - 0.4f, y - 2.4f, speed * 0.35f, -4f)
        run.events += Event(Effect.LOB, wallX, y - 2)
    }

    /** Losing a wagon makes it lighter, so it gets away. */
    override fun shakenOff() { tired = false; clock = RUN_S }

    companion object {
        const val WAGON = 5.6f
        const val ENGINE_BACK = 3.4f
        private const val RUN_S = 5f
        private const val TIRED_S = 4f
        private const val BARREL_S = 1.5f
    }
}
