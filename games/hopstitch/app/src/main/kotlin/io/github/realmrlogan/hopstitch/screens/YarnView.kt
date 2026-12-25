package io.github.realmrlogan.hopstitch.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import io.github.realmrlogan.gamekit.gl.GameSurface
import io.github.realmrlogan.hopstitch.play.Event
import io.github.realmrlogan.hopstitch.play.Run
import io.github.realmrlogan.hopstitch.scene.BUTTONS
import io.github.realmrlogan.hopstitch.scene.Picture
import io.github.realmrlogan.hopstitch.scene.YarnRenderer
import io.github.realmrlogan.hopstitch.scene.lookOf
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val CREAM = 0xFBF1DE
private const val WATER = 0xBDEBFA

/** Where the 3D happens. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class YarnView(c: Context, private val game: Game) : GameSurface(c) {
    private val yarn = YarnRenderer({ name -> c.assets.open("models/$name.glb").use { it.readBytes() } }, ::picture)

    init { start() }

    /** Triangles in the last picture, shadows and all, for the debug read-out. */
    val triangles get() = yarn.triangles

    private fun picture(name: String): Picture {
        val b = context.assets.open("art/$name.webp").use { BitmapFactory.decodeStream(it) }
        val bytes = ByteBuffer.allocateDirect(b.width * b.height * 4).order(ByteOrder.nativeOrder())
        b.copyPixelsToBuffer(bytes)
        bytes.flip()
        return Picture(b.width, b.height, bytes).also { b.recycle() }
    }

    override fun createScene() = yarn.create()
    override fun resizeScene(w: Int, h: Int) = yarn.resize(w, h)
    override fun resizeView(w: Float, h: Float) = synchronized(game) { game.camera.resize(w, h) }

    override fun frame(dt: Float) = synchronized(game) {
        if (game.cut) yarn.cut()
        game.step(dt)
        game.cut = false
        yarn.wear(game.jumper)
        if (!game.playing) return@synchronized yarn.draw(game.meadow, game.camera, dt)
        val run = game.run
        for (i in run.events.indices) { fluff(run, run.events[i]); game.heard += run.events[i] }
        run.events.clear()
        yarn.draw(run, game.camera, if (game.paused || game.countdown > 0f) 0f else dt)
    }

    /** Tufts of wool, flying off whatever happened. */
    private fun fluff(run: Run, e: Event) {
        val x = run.purl.x
        val row = run.purl.z
        when (e) {
            Event.HOP -> yarn.fluff(2, x, row, lookOf(run.rows[run.purl.spot.row].blanket).fringe, 0.7f)
            Event.BUTTON -> yarn.fluff(7, x, row, BUTTONS[run.buttons % BUTTONS.size], 1.6f)
            Event.FOUND -> yarn.fluff(9, x, row, 0xF48FB1, 1.8f)
            Event.NEST -> yarn.fluff(12, x, row, CREAM, 2f)
            Event.BUMP -> yarn.fluff(12, x, row, game.jumper.main.color, 2.4f)
            Event.SPLASH -> yarn.fluff(14, x, row, WATER, 2.2f)
            Event.DROP -> yarn.fluff(6, x, row, CREAM, 1.4f)
            Event.LOST_KNIT -> yarn.fluff(6, x, row - 1f, CREAM, 2f)
            Event.HOME -> yarn.fluff(24, x, row, 0xF6C445, 3f)
            else -> {}
        }
    }
}
