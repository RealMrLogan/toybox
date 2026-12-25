package io.github.realmrlogan.snackhorizon.screens

import android.annotation.SuppressLint
import android.content.Context
import io.github.realmrlogan.gamekit.gl.GameSurface
import io.github.realmrlogan.snackhorizon.scene.StageRenderer

/** Where the 3D happens. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class StageView(c: Context, private val game: Game) : GameSurface(c) {
    private val stage = StageRenderer { name -> c.assets.open("models/$name.glb").use { it.readBytes() } }

    init { start() }

    override fun createScene() = stage.create()
    override fun resizeScene(w: Int, h: Int) = stage.resize(w, h)
    override fun resizeView(w: Float, h: Float) = synchronized(game) { game.camera.resize(w, h) }

    override fun frame(dt: Float) = synchronized(game) {
        game.step(dt)
        stage.draw(game.journey, game.camera, game.skin, if (game.paused) 0f else dt)
    }
}
