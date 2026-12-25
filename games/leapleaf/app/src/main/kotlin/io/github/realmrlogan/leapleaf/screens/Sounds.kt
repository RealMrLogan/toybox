package io.github.realmrlogan.leapleaf.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.leapleaf.play.Event
import io.github.realmrlogan.leapleaf.play.What
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val tap = pool.load(assets, "tap")
    private val star = pool.load(assets, "star")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].name.lowercase().replace("_", "")) }
    /** Confetti picked up in a row climbs a scale. */
    private var row = 0; private var rest = 0f

    /** Call it once a frame. */
    fun step(dt: Float) { rest = max(0f, rest - dt); if (rest == 0f) row = 0 }

    fun play(e: Event) = play(ofEvent[e.what.ordinal], if (e.what == What.BOUNCE) 0.7f else 1f, when (e.what) {
        What.CONFETTI -> { rest = 0.8f; note(row++) }
        What.CRISP -> note(min(9, e.n - 1))
        else -> 1f
    })

    private fun note(step: Int): Float { val k = step.coerceIn(0, 10); return (0.75f * 2f.pow((FIVE[k % 5] + 12 * (k / 5)) / 12f)).coerceIn(0.5f, 2f) }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)

    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val FIVE = intArrayOf(0, 2, 4, 7, 9) }
}
