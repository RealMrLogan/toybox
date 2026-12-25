package io.github.realmrlogan.jawbreaker.run

import kotlin.math.abs
import kotlin.math.sin

/**
 * The Moonworks' boss: a mining saucer that hovers over the track, out of reach of the ground. The springs along its track
 * throw the player up to it. It drops rocks, one more at a time for each engine it loses, and climbs a little higher.
 */
class Overlord(startX: Float, track: Track) : Boss(startX, track, heartArmour = 560f, bolts = 1000) {
    private var clock = 3f
    private var time = 0f
    /** Metres over the ground. */
    var high = 5f; private set
    var recoil = 0f; private set

    override val open get() = true
    override val wallX get() = Float.MAX_VALUE // drives right under it
    override val broken = "Engine down!"
    override val downed = "The Overlord is scrap!"

    val middleY get() = y - high

    override fun act(dt: Float, run: Run) {
        val p = run.player
        time += dt
        recoil = maxOf(0f, recoil - dt * 3)
        val lead = x - p.x
        // Hangs a little ahead of the player, and slows down to let one who has fallen behind catch up.
        roll(dt, (p.vx + (LEAD - lead) * 1.6f).coerceIn(-2f, p.spec.topSpeed * 1.8f))
        high += (HOVER[HEARTS - hearts] + 0.9f * sin(time * 0.9f) - high) * minOf(1f, 2 * dt)
        clock -= dt
        if (clock > 0f) return
        clock = EVERY_S[HEARTS - hearts]
        recoil = 1f
        // One rock more for each engine it has lost, falling in a row with gaps to dodge into.
        val toX = p.x + p.vx * FLIGHT_S
        for (i in 0..HEARTS - hearts) run.shots += Shot.lob(Shot.Load.ROCK, x, middleY + 1, toX + ROW_GAP * i, FLIGHT_S + 0.15f * i, run.track)
        run.events += Event(Effect.LOB, x, middleY)
    }

    override fun touchedBy(run: Run): Boolean {
        val p = run.player
        return abs(run.jawTip - x) < HALF + 0.6f && abs(p.worldY(p.spec.jawX, 0f) - middleY) < 1.9f
    }

    override fun shakenOff() { clock = 1.5f }

    companion object {
        const val HALF = 3f
        private const val LEAD = 3.5f
        private const val FLIGHT_S = 1f
        private const val ROW_GAP = 5.5f
        // By how many engines are gone.
        private val HOVER = floatArrayOf(4.7f, 5f, 5.3f)
        private val EVERY_S = floatArrayOf(2.2f, 2f, 1.8f)
    }
}
