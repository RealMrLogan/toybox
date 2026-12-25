package io.github.realmrlogan.dangledusk.screens

import android.content.res.AssetManager
import io.github.realmrlogan.dangledusk.play.Event
import io.github.realmrlogan.dangledusk.play.What
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val tap = pool.load(assets, "tap")
    private val star = pool.load(assets, "star")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].name.lowercase().replace("_", "")) }
    /** The last time each was played, so that nothing rattles. */
    private val last = FloatArray(What.entries.size) { -9f }
    private var time = 0f

    /** Call it once a frame. */
    fun step(dt: Float) { time += dt }

    fun play(e: Event) {
        val i = e.what.ordinal; if (time - last[i] < 0.09f) return
        last[i] = time
        play(ofEvent[i], 1f, if (e.what == What.FLY) (2f.pow(FIVE[(e.n - 1).coerceAtLeast(0) % 5] / 12f)) else 1f)
    }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)
    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val FIVE = intArrayOf(0, 4, 7, 12, 9) }
}
