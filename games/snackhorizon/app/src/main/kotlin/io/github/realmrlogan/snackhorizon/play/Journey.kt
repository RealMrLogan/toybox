package io.github.realmrlogan.snackhorizon.play

import kotlin.random.Random

const val ARRIVE_S = 1.5f // the big zoom out, second half: the view pulls back out of the hole into the new stage

/**
 * One go at the game: rounds, stage after stage, until the clock runs out or there is nowhere bigger to go.
 * [help] says how much extra time a stage gets.
 */
class Journey(from: Stage, val mode: Mode, private val rnd: Random = Random.Default, private val help: (Stage) -> Float = { 0f }) {
    var round = Round(from, mode, rnd, help = help(from)); private set
    val stage get() = round.stage

    /** 0..1 of the way into a stage reached by outgrowing the last one; 1 where the journey began. */
    var arrival = 1f; private set
    var won = false; private set
    val over get() = won || round.phase == Phase.TIME_UP

    private var swallowedBefore = 0
    private var rivalsBefore = 0
    val swallowed get() = swallowedBefore + round.swallowed
    val rivalsSwallowed get() = rivalsBefore + round.rivalsSwallowed

    /** Stardust earned so far: a little for everything, more for the big moments. */
    val dust get() = dustBefore + dustOf(round)
    private var dustBefore = 0

    private fun dustOf(r: Round) = r.swallowed / 10 + 5 * r.rivalsSwallowed + r.dustFound + 10 * Integer.bitCount(r.stars)

    private var steerX = 0f
    private var steerZ = 0f

    /** Kept between stages, so a thumb held down through the zoom out still steers. */
    fun steer(x: Float, z: Float) {
        steerX = x; steerZ = z
        if (arrival >= 1f) round.steer(x, z)
    }

    fun step(dt: Float) {
        if (arrival < 1f) {
            arrival = minOf(1f, arrival + dt / ARRIVE_S)
            if (arrival == 1f) round.steer(steerX, steerZ)
        }
        round.step(dt)
        if (round.phase == Phase.OUTGROWN && !won) {
            val next = stage.next
            if (next == null) { won = true; return }
            dustBefore = dust
            swallowedBefore = swallowed
            rivalsBefore = rivalsSwallowed
            round = Round(next, mode, rnd, help = help(next))
            arrival = 0f
        }
    }
}
