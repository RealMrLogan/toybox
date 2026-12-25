package io.github.realmrlogan.moonmelt.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.moonmelt.play.Event
import io.github.realmrlogan.moonmelt.play.What
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val tap = pool.load(assets, "tap")
    private val star = pool.load(assets, "star")
    private val ofEvent = IntArray(What.entries.size) { i ->
        when (What.entries[i]) {
            What.DROP -> "drop"; What.LAND -> "land"; What.MELT -> "melt"; What.STREAK -> "streak"; What.THAW -> "thaw"; What.BURN -> "burn"; What.PRISM -> "prism"
            What.BREATH_FULL -> "breath"; What.BLOW -> "blow"; What.MOONBURST -> "moonburst"; What.WARNING -> "warning"; What.GOAL -> "goal"; What.OVER -> "over"
        }.let { pool.load(assets, it) }
    }
    private var quiet = 0f

    /** Lets clinks through again. Call it once a frame. */
    fun step(dt: Float) { quiet = max(0f, quiet - dt) }

    fun play(e: Event) {
        val s = ofEvent[e.what.ordinal]
        when (e.what) {
            // Small glass rings high, big glass low, and a streak climbs a five-note scale.
            What.MELT -> play(s, 0.9f, note(9 - e.glim.ordinal + 2 * (e.n - 1)))
            What.STREAK -> play(s, min(1f, 0.45f + 0.1f * e.n), note(min(9, e.n)) * 0.8f)
            What.LAND -> { // not every clink, or a full jar would rattle
                if (quiet > 0f) return
                quiet = 0.05f
                play(s, min(0.8f, (e.size - 2f) / 16f), 1.55f - 0.09f * e.glim.ordinal)
            }
            else -> play(s, 1f, 1f)
        }
    }

    private fun note(step: Int): Float { val k = step.coerceIn(0, 12); return (0.62f * 2f.pow((FIVE[k % 5] + 12 * (k / 5)) / 12f)).coerceIn(0.5f, 2f) }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)

    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val FIVE = intArrayOf(0, 2, 4, 7, 9) }
}
