package io.github.realmrlogan.skidderwink.screens

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import io.github.realmrlogan.gamekit.gl.GameSurface
import io.github.realmrlogan.skidderwink.play.Happening
import io.github.realmrlogan.skidderwink.play.News
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.scene.Picture
import io.github.realmrlogan.skidderwink.scene.Shot
import io.github.realmrlogan.skidderwink.scene.TableRenderer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap

/** Where the 3D happens. Runs [game] on its own drawing thread. */
@SuppressLint("ViewConstructor") // only ever made in code
class TableView(c: Context, private val game: Game) : GameSurface(c) {
    private val table = TableRenderer({ name -> c.assets.open("models/$name.glb").use { it.readBytes() } }, ::picture)

    init { start() }

    /** Triangles in the last picture, shadows and all, for the debug read-out. */
    val triangles get() = table.triangles

    /** Pictures of tables that will be needed soon, by their names. */
    private val soon = ConcurrentHashMap<String, Picture>()

    /** Reads the picture of [p] ahead of time, on any thread. */
    fun prepare(p: Place) { val name = p.name.lowercase(); soon.clear(); soon[name] = read(name) }

    private fun picture(name: String) = soon.remove(name) ?: read(name)

    private fun read(name: String): Picture {
        val how = BitmapFactory.Options().apply { inPremultiplied = false } // the road's clear parts have a colour too
        val b = context.assets.open("pictures/$name.webp").use { BitmapFactory.decodeStream(it, null, how)!! }
        val bytes = ByteBuffer.allocateDirect(b.width * b.height * 4).order(ByteOrder.nativeOrder())
        b.copyPixelsToBuffer(bytes)
        bytes.flip()
        return Picture(b.width, b.height, bytes).also { b.recycle() }
    }

    override fun createScene() = table.create()
    override fun resizeScene(w: Int, h: Int) = table.resize(w, h)
    override fun resizeView(w: Float, h: Float) = synchronized(game) { game.camera.resize(w, h) }

    override fun frame(dt: Float) = synchronized(game) {
        game.step(dt)
        if (game.shot == Shot.GARAGE) return@synchronized table.drawGarage(game.fitting!!, game.camera, dt)
        val race = game.race
        for (i in race.news.indices) { show(race.news[i]); if (game.playing) game.heard += race.news[i] }
        race.news.clear()
        table.draw(race, game.table, game.rides, game.camera, if (game.paused || game.countdown > 0f) 0f else dt)
    }

    private fun show(n: News) {
        val c = game.race.cars.getOrNull(n.car) ?: return
        val color = game.rides[n.car].coat.first
        when (n.what) {
            Happening.ZIP -> table.burst(game.race, c, 5, 0xFFD23F, 5f, star = true)
            Happening.FLY -> table.burst(game.race, c, 8, 0xF4F1EA, 5f, star = false)
            Happening.CRASH -> { table.burst(game.race, c, 7, 0xFFD23F, 8f, star = true); table.burst(game.race, c, 5, 0xF4F1EA, 5f, star = false) }
            Happening.BACK -> table.burst(game.race, c, 6, color, 5f, star = true)
            Happening.LAND -> table.burst(game.race, c, 4, 0xF4F1EA, 4f, star = false)
            Happening.SPLASH -> table.burst(game.race, c, 6, 0xFFFFFF, 6f, star = false)
            Happening.WIN -> table.confetti(game.race)
            else -> {}
        }
    }
}
