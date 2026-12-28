package io.github.realmrlogan.skidderwink.screens

import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.News
import io.github.realmrlogan.skidderwink.play.Race
import io.github.realmrlogan.skidderwink.play.Ride
import io.github.realmrlogan.skidderwink.play.Rival
import io.github.realmrlogan.skidderwink.play.Track
import io.github.realmrlogan.skidderwink.play.rivals
import io.github.realmrlogan.skidderwink.scene.Camera
import io.github.realmrlogan.skidderwink.scene.Shot
import kotlin.math.ceil

private const val COUNT_FROM = 3
const val BEAT_S = 0.5f
private const val STEP_S = 1 / 120f     // the rules never take a longer step
private const val SHOW_NERVE = 0.9f     // how the player's car drives behind the title

/**
 * What is being shown: a race, the race behind the title that nobody plays, or a car in the garage.
 * The drawing thread steps it and the main thread reads and steers it, so both hold this object's lock while they touch it.
 */
class Game {
    var event = Event.ALL[0]; private set
    var race = Race(Track(event.plan)); private set
    /** What the cars of [race] look like, in their order. */
    var rides = emptyList<Ride>(); private set
    var people = 1; private set
    /** The car on the turntable. */
    var fitting: Ride? = null
    val camera = Camera()
    var shot = Shot.TITLE; private set
    var paused = false
    /** Counts down to nothing before the race goes on after a pause. */
    var countdown = 0f; private set
    /** What happened since the sounds were last played. */
    val heard = ArrayList<News>()

    val playing get() = shot == Shot.RACE || shot == Shot.TABLE
    /** Whether the race is moving, so that touches count. */
    val live get() = playing && !paused && countdown <= 0f

    /** Shows a race on [e] behind a menu, with the player's car in it. */
    fun home(e: Event, mine: Ride) { race(e, listOf(mine)); show(Shot.TITLE) }

    fun garage(r: Ride) { fitting = r; show(Shot.GARAGE) }

    fun start(e: Event, mine: List<Ride>, seed: Int) {
        race(e, mine, seed)
        show(if (mine.size == 1) Shot.RACE else Shot.TABLE)
    }

    private fun race(e: Event, mine: List<Ride>, seed: Int = 1) {
        event = e; people = mine.size
        val track = if (race.track.plan === e.plan) race.track else Track(e.plan)
        race = Race(track, people, e.skill, seed)
        rides = mine + rivals(mine, e.index + seed)
    }

    private fun show(s: Shot) {
        shot = s
        paused = false
        countdown = 0f
        camera.toSide = 0f; camera.toTop = 0f
        heard.clear()
    }

    fun hold(player: Int, on: Boolean) = race.hold(player, on && live)

    fun pause() {
        paused = true
        for (i in 0 until people) race.hold(i, false)
    }

    /** Goes on after a pause, with a moment to get ready. Before the start the lights are enough. */
    fun carryOn() {
        paused = false
        countdown = if (race.running) COUNT_FROM * BEAT_S else 0f
    }

    fun step(dt: Float) {
        if (shot != Shot.GARAGE) {
            if (countdown > 0f) { if (!paused) countdown -= dt } else if (!paused && dt > 0f) {
                val n = ceil(dt / STEP_S).toInt()
                for (i in 0 until n) { if (shot == Shot.TITLE) race.cars[0].let { race.hold(0, Rival.drive(race, it, SHOW_NERVE)) }; race.step(dt / n) }
            }
            if (shot == Shot.TITLE && race.over) race(event, listOf(rides[0]))
        }
        val t = race.track; val c = race.cars[0]; val i = t.index(c.s)
        camera.follow(shot, if (c.ready) t.x[i] else c.x, if (c.ready) t.z[i] else c.z, dt)
    }
}
