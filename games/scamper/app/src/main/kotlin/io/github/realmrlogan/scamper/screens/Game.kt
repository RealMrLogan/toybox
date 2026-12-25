package io.github.realmrlogan.scamper.screens

import io.github.realmrlogan.scamper.play.Route
import io.github.realmrlogan.scamper.play.Run
import io.github.realmrlogan.scamper.play.Runner
import io.github.realmrlogan.scamper.play.Trail
import io.github.realmrlogan.scamper.scene.Camera
import io.github.realmrlogan.scamper.scene.Shot

/**
 * The run being shown. The drawing thread steps it and the main thread reads and steers it,
 * so both hold this object's lock while they touch it.
 */
class Game {
    var run = Run(Route(Trail.ALL[0]), Runner.FOX); private set
    val camera = Camera()
    var shot = Shot.PORTRAIT; private set
    var paused = false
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
    fun start(trail: Trail?, runner: Runner, gentle: Boolean, seed: Int) {
        run = Run(Route(trail), runner, gentle, seed)
        shot = Shot.CHASE
        paused = false
    }

    fun step(dt: Float) {
        if (playing && !paused) run.step(dt)
        camera.follow(run, shot, dt)
    }
}
