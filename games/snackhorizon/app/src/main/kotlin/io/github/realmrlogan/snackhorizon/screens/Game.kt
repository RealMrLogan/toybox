package io.github.realmrlogan.snackhorizon.screens

import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.Mode
import io.github.realmrlogan.snackhorizon.play.Skin
import io.github.realmrlogan.snackhorizon.play.Stage
import io.github.realmrlogan.snackhorizon.scene.Camera

/**
 * The journey being shown. The drawing thread steps it and the main thread reads and steers it,
 * so both hold this object's lock while they touch it.
 */
class Game {
    var journey = Journey(Stage.TOWN, Mode.DEMO); private set
    val camera = Camera()
    var skin = Skin.EMBER
    var paused = false
    private var snap = true
    val demo get() = journey.mode == Mode.DEMO

    fun start(from: Stage, mode: Mode, help: (Stage) -> Float = { 0f }) {
        journey = Journey(from, mode, help = help)
        paused = false
        snap = true
    }

    fun step(dt: Float) {
        if (!paused) journey.step(dt)
        camera.follow(journey, dt, snap)
        snap = false
    }
}
