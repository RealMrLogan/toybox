package io.github.realmrlogan.jawbreaker.run

/**
 * The last boss: a power station on wheels behind a live shield. Lightning strikes where the player is heading. Every
 * strike runs its battery down, and when that is flat the shield fails. Ramming the shield on boost drains it faster,
 * but once it is damaged that boost is also needed against ball lightning.
 */
class Dynamo(startX: Float, track: Track) : Boss(startX, track, heartArmour = 2100f, bolts = 1500) {
    private var clock = 2.5f
    /** Strikes left in the battery. */
    var charge = FULL; private set
    /** Seconds until the shield is back. */
    var flat = 0f; private set
    var recoil = 0f; private set

    override val open get() = flat > 0f
    override val wallX get() = x - BODY_HALF
    override val broken = "Fuse blown!"
    override val downed = "Lights out, Dynamo!"

    override fun act(dt: Float, run: Run) {
        val p = run.player
        val gap = wallX - run.jawTip
        val cruise = p.spec.topSpeed * 0.75f
        flat = maxOf(0f, flat - dt)
        recoil = maxOf(0f, recoil - dt * 3)
        roll(dt, when {
            open -> 2f
            gap > 9f -> 4f
            gap > 6f -> cruise * 0.85f
            else -> cruise * 1.1f
        })
        if (open) return
        if (run.boosting && gap < 0.6f) { // rammed
            run.events += Event(Effect.SLAM, wallX, y - 1.5f)
            charge = maxOf(0, charge - RAM_DRAINS)
            p.vx = -4f; p.vy = -3f // thrown back, so each ram needs a new run-up
            if (charge == 0) { fail(run); return }
        }
        clock -= dt
        if (clock > 0f) return
        if (charge == 0) { fail(run); return }
        charge--
        recoil = 1f
        clock = EVERY_S[HEARTS - hearts]
        if (hearts < HEARTS && charge % 2 == 1) { // damaged, it lets ball lightning roll out too
            run.shots += Shot(Shot.Load.SPARK, wallX - 0.8f, y - 1.2f, -SPARK_SPEED, 0f)
            run.events += Event(Effect.LOB, wallX, y - 2)
            return
        }
        // One bolt more in the row for each part it has lost.
        for (i in 0..HEARTS - hearts) {
            strike(run, p.x + p.vx * Shot.BOLT_S + ROW_GAP * i, 0.12f * i)
        }
        if (hearts < HEARTS) strike(run, p.x + p.vx * BRAKED, 0f) // where one who brakes ends up: now it takes a burst of speed
        run.events += Event(Effect.RAISE, x, y - 5)
    }

    private fun strike(run: Run, at: Float, later: Float) {
        run.shots += Shot(Shot.Load.BOLT, at, run.track.groundY(at), 0f, 0f).apply { age = -later }
    }

    private fun fail(run: Run) {
        flat = FLAT_S; charge = FULL; clock = 1.2f
        run.events += Event(Effect.ZAP, wallX, y - 2)
    }

    override fun shakenOff() { flat = 0f; charge = FULL; clock = 1.5f }

    companion object {
        const val BODY_HALF = 3.8f
        const val FULL = 5
        private const val RAM_DRAINS = 2
        private const val FLAT_S = 3.2f
        private const val SPARK_SPEED = 3.5f
        private const val BRAKED = 0.4f
        private const val ROW_GAP = 5f
        // By how many parts are gone.
        private val EVERY_S = floatArrayOf(1.8f, 1.4f, 1.1f)
    }
}
