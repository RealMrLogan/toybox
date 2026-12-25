package io.github.realmrlogan.wigglewatt.screens

import io.github.realmrlogan.wigglewatt.play.Arena
import io.github.realmrlogan.wigglewatt.play.District
import io.github.realmrlogan.wigglewatt.play.Level
import io.github.realmrlogan.wigglewatt.play.Phase
import io.github.realmrlogan.wigglewatt.play.STEP_S
import io.github.realmrlogan.wigglewatt.play.Skin
import io.github.realmrlogan.wigglewatt.play.What
import io.github.realmrlogan.wigglewatt.scene.Camera

const val BEAT_S = 0.55f
private const val COUNT_FROM = 3

/** What is being shown: a round, or rivals by themselves behind the menus. The drawing thread steps it and the main thread reads and steers it, so both hold this object's lock while they touch it. */
class Game {
    var arena = show(District.NOODLE); private set
    val camera = Camera()
    var paused = false
    /** Counts down to nothing before the round moves again. */
    var countdown = 0f; private set
    /** The last ring worth telling about: how much was in it, and how long ago. */
    var ringed = 0; private set
    var ringedSince = 9f; private set
    /** Set when another arena has come, until that has been drawn. */
    var fresh = true
    private var owed = 0f

    val playing get() = !arena.show
    val live get() = playing && !paused && countdown <= 0f && arena.phase == Phase.PLAYING

    private fun show(d: District) = Arena(Level(0, "endless 0 size 24 wit .25 nibbler 3 dasher 2 cutter 1 coiler 1" + when (d) { District.ARCADE -> " bumpers 4"; District.HARBOUR -> " belts 3"; District.FAIR -> " spinners 2"; District.STATION -> " trains 1"; else -> "" }, district = d), 7, show = true)

    fun home(d: District) { set(show(d)); repeat(500) { arena.step(); arena.events.clear() } } // so that they're long already
    fun start(l: Level, skin: Skin, seed: Int, tries: Int) { set(Arena(l, seed, skin, tries)); countdown = 0.01f }
    private fun set(a: Arena) { arena = a; paused = false; countdown = 0f; fresh = true; camera.cut = true; owed = 0f; ringedSince = 9f; camera.shake = 0f }

    /** Goes on after a pause, with a moment to get ready. */
    fun carryOn() { paused = false; countdown = COUNT_FROM * BEAT_S }

    /** Returns how much time went by in the arena. */
    fun step(dt: Float): Float {
        if (paused) return 0f
        if (countdown > 0f) { countdown -= dt; return 0f }
        owed += dt
        while (owed >= STEP_S) { owed -= STEP_S; arena.step() }
        ringedSince += dt
        val e = arena.events
        for (i in 0 until e.count) if (e.what[i] == What.RING && e.n[i] >= 3) { ringed = e.n[i]; ringedSince = 0f }
        camera.follow(arena, dt)
        return dt
    }
}
