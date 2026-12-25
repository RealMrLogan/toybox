package io.github.realmrlogan.scamper.screens

import io.github.realmrlogan.scamper.play.Hat
import io.github.realmrlogan.scamper.play.Route
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.Trail
import io.github.realmrlogan.scamper.scene.Camera
import io.github.realmrlogan.scamper.scene.Shot

private const val COUNT_FROM = 3
const val BEAT_S = 0.6f

/**
 * The run being shown. The drawing thread steps it and the main thread reads and steers it,
 * so both hold this object's lock while they touch it.
 */
class Game {
    var run = Run(Route(Trail.ALL[0]), Runner.FOX); private set
    val camera = Camera()
    var shot = Shot.PORTRAIT; private set
    var paused = false
    /** Counts down to nothing before the run moves again. */
    var countdown = 0f; private set
    var hat: Hat? = null
    /** Whether the run is moving, so that swipes count. */
    val live get() = playing && !paused && countdown <= 0f
    /** The furthest Wild Run so far, in metres, for its marker. */
    var best = 0
    val playing get() = shot == Shot.CHASE

    /** Stands [runner] at the start of [trail], for a menu to be shown over. */
    fun pose(trail: Trail, runner: Runner, shot: Shot) {
        run = Run(Route(trail), runner)
        this.shot = shot
        paused = false
    }

    /** Sets off along [trail], or on a Wild Run without one. */
    fun start(trail: Trail?, runner: Runner, gentle: Boolean, seed: Int, helped: Boolean) {
        run = Run(Route(trail), runner, gentle, seed, helped)
        countdown = 0f
        shot = Shot.CHASE
        paused = false
    }

    /** Goes on after a pause, with a moment to get ready. */
    fun carryOn() {
        paused = false
        countdown = COUNT_FROM * BEAT_S
    }

    fun step(dt: Float) {
        if (live) run.step(dt) else if (playing && !paused) countdown -= dt
        camera.follow(run, shot, dt)
    }
}
