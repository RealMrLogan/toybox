package io.github.realmrlogan.hopstitch.screens

import io.github.realmrlogan.hopstitch.play.Event
import io.github.realmrlogan.hopstitch.play.Journey
import io.github.realmrlogan.hopstitch.play.Jumper
import io.github.realmrlogan.hopstitch.play.Meadow
import io.github.realmrlogan.hopstitch.play.Pattern
import io.github.realmrlogan.hopstitch.play.Phase
import io.github.realmrlogan.hopstitch.play.Run
import io.github.realmrlogan.hopstitch.play.Yarn
import io.github.realmrlogan.hopstitch.scene.Camera
import io.github.realmrlogan.hopstitch.scene.Shot

private const val COUNT_FROM = 3
const val BEAT_S = 0.5f
private const val SIDEWAYS = 0.6f   // how much of Purl's way to the side the camera goes along with

/**
 * What is being shown: a run, or the meadow at home. The drawing thread steps it and the main thread reads and steers it,
 * so both hold this object's lock while they touch it.
 */
class Game {
    var run = Run(Journey.ALL[0], Journey.ALL[0].seed); private set
    val meadow = Meadow()
    val camera = Camera()
    var shot = Shot.MEADOW; private set
    var jumper = Jumper(Pattern.STRIPES, Yarn.CHERRY, Yarn.CREAM)
    var paused = false
    /** Counts down to nothing before the run moves again. */
    var countdown = 0f; private set
    /** What happened since the sounds were last played. */
    val heard = ArrayList<Event>()
    /** Set when the picture jumps to somewhere else, until that has been drawn. */
    var cut = true

    val playing get() = shot == Shot.PLAY
    /** Whether the run is moving, so that touches count. */
    val live get() = playing && !paused && countdown <= 0f && (run.phase == Phase.PLAYING || run.phase == Phase.ROLLING)

    /** Goes home, for a menu to be shown over. */
    fun home(family: List<Int>) {
        meadow.fill(family)
        meadow.stand(false)
        show(Shot.MEADOW)
    }

    /** Purl close up, trying something on. */
    fun fitting() {
        meadow.stand(true)
        show(Shot.FITTING)
    }

    /** Sets off on [journey], or on the Long Blanket without one. */
    fun start(journey: Journey?, seed: Int) {
        run = Run(journey, seed)
        show(Shot.PLAY)
    }

    private fun show(s: Shot) {
        shot = s
        paused = false
        countdown = 0f
        camera.toSide = 0f; camera.toTop = 0f
        heard.clear()
        cut = true
    }

    /** Goes on after a pause, with a moment to get ready. */
    fun carryOn() {
        paused = false
        countdown = COUNT_FROM * BEAT_S
    }

    fun step(dt: Float) {
        if (cut) camera.jump()
        if (!playing) {
            meadow.step(dt)
            camera.follow(shot, 0f, meadow.purl.spot.row.toFloat(), dt)
            return
        }
        if (countdown > 0f) { if (!paused) countdown -= dt } else if (!paused) run.step(dt)
        camera.follow(shot, run.purl.x * SIDEWAYS, run.purl.z, dt)
    }
}
