package io.github.realmrlogan.waddlemore.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.waddlemore.play.Event
import io.github.realmrlogan.waddlemore.play.What
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 10)
    private val tap = pool.load(assets, "tap")
    private val star = pool.load(assets, "star")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].name.lowercase().replace("_", "")) }
    /** The last time each was played, so that a crowd doesn't make a din. */
    private val last = FloatArray(What.entries.size) { -9f }
    private var time = 0f

    /** Call it once a frame. */
    fun step(dt: Float) { time += dt }

    fun play(e: Event) {
        val i = e.what.ordinal; if (time - last[i] < (if (e.what == What.TICK) 0.035f else 0.05f)) return
        last[i] = time
        play(ofEvent[i], if (e.what == What.TICK) 0.7f else 1f, when (e.what) {
            What.TICK -> note((e.n - 1) % 10) // one note for each duck, so ten climb two octaves
            What.TEN -> note((e.n - 1) % 10)
            else -> 1f
        })
    }

    private fun note(step: Int) = (0.75f * 2f.pow((FIVE[step % 5] + 12 * (step / 5)) / 12f)).coerceIn(0.5f, 2f)

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)
    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val FIVE = intArrayOf(0, 2, 4, 7, 9) }
}
