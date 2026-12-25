package io.github.realmrlogan.jawbreaker.run

import kotlin.math.atan
import kotlin.random.Random

const val DT = 1f / 120

/** Plays a whole run by [decide]-ing the controls every step. Now and then the driver lets go for a moment, at times set by [seed]. */
fun play(track: Int, spec: Spec = specOf(Kind.BREAKER), seed: Int = 0, decide: Run.() -> Unit) =
    Run(Worlds.track(track), spec).also { it.drive(seed, decide) }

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
    val behind = enemies.any { !it.kind.leads && player.x - it.x in 0.5f..4.6f }
    val ahead = enemies.any { it.x - player.x in 1f..9f }
    if (player.airborne) {
        val lean = player.angle - atan(track.slope(player.x)) + player.spin * 0.4f
        controls.gas = lean > 0.1f; controls.brake = lean < -0.1f
    } else {
        controls.brake = behind && !ahead && player.vx > 5f
        controls.gas = !controls.brake
    }
    controls.boost = ahead && !player.airborne
    if (enemies.any { player.x - it.x in 2.5f..4f } && mines.isEmpty()) useGadget()
    if (waitsForHazard()) { controls.gas = false; controls.brake = player.vx > 0.5f; controls.boost = false }
    boss?.let(::meet)
}

/** Pays ordinary attention: reacts three times a second, and one time in four only holds the gas. */
fun ordinaryDriver(seed: Int): Run.() -> Unit {
    val luck = Random(seed); var next = 0f
    return {
        if (time < next - 1) next = 0f // a new run
        if (time >= next) {
            next = time + 0.33f
            if (luck.nextInt(4) == 0) { controls.gas = true; controls.brake = false; controls.boost = false } else goodDriver()
        }
    }
}

private fun Run.waitsForHazard(): Boolean {
    if (player.airborne) return false
    val v = maxOf(player.vx, 4f)
    val room = v * v / 20 + 2.5f
    for (f in track.fixtures) {
        if (f.rig == Rig.VENT) continue
        val gap = f.x - f.rig.half - jawTip
        if (gap !in 0f..room) continue
        val arrive = gap / v; val leave = (gap + 2 * f.rig.half + 4.5f) / v
        if ((0..6).any { f.stage(time + arrive + (leave - arrive) * it / 6) == Fixture.Stage.ACT }) return true
    }
    if (drums.any { it.charge && it.x - jawTip in -1f..room + 3 }) return true
    return shots.any { s -> // something is about to land where this speed leads
        (s.load == Shot.Load.SLAG && s.vy > -4f || s.load == Shot.Load.BOLT) && !s.landed && s.mark - player.x in -1f..v * 0.9f + 1
    }
}

private fun Run.meet(b: Boss) {
    val gap = b.wallX - jawTip
    val snowball = shots.any { (it.load == Shot.Load.SNOWBALL || it.load == Shot.Load.SPARK) && it.x - jawTip in -0.5f..4f }
    when {
        snowball -> { controls.gas = true; controls.brake = false; controls.boost = true }
        b is Dynamo && !b.open && gap < 7f && boost > 0.4f && !waitsForHazard() -> { controls.gas = true; controls.brake = false; controls.boost = true }
        b is Express -> { controls.gas = !controls.brake; controls.boost = b.tired || gap < 5f }
        b.open -> { controls.gas = true; controls.brake = false; controls.boost = gap < 6f }
        b is Crusher && b.pressX - Crusher.PRESS_HALF - jawTip < 3f || gap < 3f -> { controls.gas = false; controls.brake = true; controls.boost = false }
    }
}
