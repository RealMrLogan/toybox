package io.github.realmrlogan.jawbreaker.run

import kotlin.math.atan
import kotlin.random.Random

const val DT = 1f / 120

/** Plays a whole run by [decide]-ing the controls every step. Now and then the driver lets go for a moment, at times set by [seed]. */
fun play(track: Int, spec: Spec = specOf(Kind.BREAKER), seed: Int = 0, decide: Run.() -> Unit) =
    Run(Scrapyard.track(track), spec).also { it.drive(seed, decide) }

fun Run.drive(seed: Int, decide: Run.() -> Unit, limitS: Float = 240f) {
    val run = this
    val random = Random(seed)
    var idle = 0
    run.start()
    while (!run.over && run.time < limitS) {
        run.decide()
        if (random.nextInt(240) == 0) idle = 24
        if (idle-- > 0) run.controls.apply { gas = false; brake = false; boost = false }
        run.step(DT)
        run.events.clear()
    }
}

/** Twelve slightly different runs, so a test doesn't hang on one lucky bounce. */
fun playMany(track: Int, spec: Spec = specOf(Kind.BREAKER), decide: Run.() -> Unit) = List(12) { play(track, spec, it, decide) }

/** Holds the gas and does nothing else. */
val gasOnly: Run.() -> Unit = { controls.gas = true }

/** Lets chasers past, bites what is in front, mines what is behind, and keeps level in the air. */
val goodDriver: Run.() -> Unit = {
    val behind = enemies.any { it.kind != Kind.HAULER && player.x - it.x in 0.5f..4.6f }
    val ahead = enemies.any { it.x - player.x in 1f..9f }
    if (player.airborne) {
        val lean = player.angle - atan(track.slope(player.x)) + player.spin * 0.4f
        controls.gas = lean > 0.1f; controls.brake = lean < -0.1f
    } else {
        controls.brake = behind && !ahead && player.vx > 5f
        controls.gas = !controls.brake
    }
    controls.boost = ahead && !player.airborne
    if (enemies.any { player.x - it.x in 2.5f..4f } && mines.isEmpty()) dropMine()
    boss?.let { b ->
        val gap = b.pressX - Crusher.PRESS_HALF - player.worldX(player.spec.jawX, 0f)
        if (b.state == Crusher.State.STUCK) { controls.gas = true; controls.brake = false; controls.boost = gap < 6f }
        else if (gap < 3f) { controls.gas = false; controls.brake = true; controls.boost = false }
    }
}
