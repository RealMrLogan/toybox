package io.github.realmrlogan.scamper.screens

import android.annotation.SuppressLint
import android.content.Context
import io.github.realmrlogan.gamekit.gl.GameSurface
import io.github.realmrlogan.scamper.scene.TrailRenderer

/** Where the 3D happens. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class TrailView(c: Context, private val game: Game) : GameSurface(c) {
    private val trail = TrailRenderer { name -> c.assets.open("models/$name.glb").use { it.readBytes() } }

    init { start() }

    override fun createScene() = trail.create()
    override fun resizeScene(w: Int, h: Int) = trail.resize(w, h)
    override fun resizeView(w: Float, h: Float) = synchronized(game) { game.camera.resize(w, h) }

    override fun frame(dt: Float) = synchronized(game) {
        game.step(dt)
        trail.draw(game.run, game.camera, game.shot, game.best, if (game.playing && !game.live) 0f else dt, game.hat)
    }
}
