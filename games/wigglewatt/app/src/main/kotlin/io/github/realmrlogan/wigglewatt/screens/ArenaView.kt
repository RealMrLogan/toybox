package io.github.realmrlogan.wigglewatt.screens

import android.annotation.SuppressLint
import android.content.Context
import io.github.realmrlogan.gamekit.gl.GameSurface
import io.github.realmrlogan.wigglewatt.play.District
import io.github.realmrlogan.wigglewatt.scene.MOODS
import io.github.realmrlogan.wigglewatt.scene.Painter
import io.github.realmrlogan.wigglewatt.scene.Renderer

/** Where the tubes glow. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class ArenaView(c: Context, private val game: Game, private val pictures: Pictures, private val sounds: Sounds) : GameSurface(c) {
    private val renderer = Renderer()
    private val painter by lazy { Painter(pictures.common.sheet, pictures.of(District.NOODLE).sheet) }
    private var at: District? = null

    init { start() }

    override fun createScene() { renderer.create(Pictures.bytes(pictures.common.bitmap)); at = null }
    override fun resizeScene(w: Int, h: Int) = renderer.resize(w, h)
    override fun resizeView(w: Float, h: Float) = synchronized(game) { game.camera.resize(w, h); game.camera.cut = true }

    override fun frame(dt: Float) {
        synchronized(game) {
            val d = game.arena.level.district
            if (d != at) { val drawn = pictures.of(d); renderer.enter(Pictures.bytes(drawn.bitmap), pictures.ground(d)); painter.enter(drawn.sheet); at = d }
            advance(game, painter, sounds, dt)
        }
        // Only this thread changes these, so nobody has to wait for the graphics chip.
        val a = game.arena; renderer.draw(painter, game.camera, a.level.size, MOODS[a.level.district.ordinal].dusk, a.darkness)
    }

    companion object {
        /** One frame of the game, up to where the graphics chip takes over. */
        fun advance(game: Game, painter: Painter, sounds: Sounds, dt: Float) {
            if (game.fresh) { painter.bits.clear(); game.fresh = false }
            val went = game.step(dt); val a = game.arena
            if (a.events.count > 0) {
                val shake = painter.bits.see(a.events, a); if (!a.show) { game.camera.shake = maxOf(game.camera.shake, shake); sounds.play(a.events, game.camera.x, game.camera.y) }
                a.events.clear()
            }
            if (game.camera.cut) game.camera.follow(a, 0f)
            sounds.step(went); painter.step(went); painter.draw(a, game.camera)
        }
    }
}
