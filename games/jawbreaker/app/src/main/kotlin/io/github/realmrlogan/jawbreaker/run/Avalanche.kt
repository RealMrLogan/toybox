package io.github.realmrlogan.jawbreaker.run

/**
 * The Deep Freeze's boss: a snow cat as big as a house. It rolls snowballs back down the road, which only a boosting
 * jaw can smash. After each volley its engine freezes for a while. That is the moment to bite.
 */
class Avalanche(startX: Float, track: Track) : Boss(startX, track, heartArmour = 1400f, bolts = 1100) {
    private var clock = 2.5f
    private var thrown = 0
    /** Seconds until its engine turns again. */
    var frozen = 0f; private set
    var recoil = 0f; private set

    override val open get() = frozen > 0f
    override val wallX get() = x - BODY_HALF
    override val broken = "Engine block cracked!"
    override val downed = "The Avalanche is melted!"

    override fun act(dt: Float, run: Run) {
        val gap = wallX - run.jawTip
        val cruise = run.player.spec.topSpeed * 0.74f
        frozen = maxOf(0f, frozen - dt)
        recoil = maxOf(0f, recoil - dt * 3)
        roll(dt, when {
            open -> 1.5f
            gap > 15f -> 3.5f
            gap > 10f -> cruise * 0.8f
            else -> cruise * 1.15f
        })
        if (open) return
        clock -= dt
        if (clock > 0f) return
        val volley = VOLLEY[HEARTS - hearts]
        if (thrown == volley) {
            thrown = 0; clock = 1.4f; frozen = FROZEN_S
            run.events += Event(Effect.CHILL, x, y - 3)
            return
        }
        thrown++
        recoil = 1f
        clock = if (thrown == volley) 1.5f else EVERY_S[HEARTS - hearts]
        run.shots += Shot(Shot.Load.SNOWBALL, wallX - 0.8f, y - 1.2f, -ROLL_SPEED, 0f)
        run.events += Event(Effect.LOB, wallX, y - 2)
    }

    override fun shakenOff() { frozen = 0f; thrown = 0; clock = 1.6f }

    companion object {
        const val BODY_HALF = 3.6f
        private const val FROZEN_S = 3.4f
        private const val ROLL_SPEED = 3f
        // By how many parts are gone.
        private val VOLLEY = intArrayOf(2, 3, 4)
        private val EVERY_S = floatArrayOf(1.6f, 1.3f, 1f)
    }
}
