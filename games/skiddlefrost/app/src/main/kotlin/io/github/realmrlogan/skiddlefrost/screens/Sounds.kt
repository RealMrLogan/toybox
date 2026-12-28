package io.github.realmrlogan.skiddlefrost.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.skiddlefrost.play.Event
import io.github.realmrlogan.skiddlefrost.play.What
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 10)
    private val tap = pool.load(assets, "tap"); private val star = pool.load(assets, "star"); private val undo = pool.load(assets, "undo"); private val stick = pool.load(assets, "stick"); private val prize = pool.load(assets, "prize")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].name.lowercase().replace("_", "")) }
    /** A finger on wet glass, runners on ice, and the wind in Teasel's ears: they go on and on, as loud as asked for. */
    private val finger = Loop(pool.load(assets, "finger")); private val slide = Loop(pool.load(assets, "slide")); private val wind = Loop(pool.load(assets, "wind"))
    /** Marshmallows in a row climb a scale. */
    private var row = 0; private var rest = 0f

    /** Call it once a frame, with how loud each loop should be. */
    fun step(dt: Float, drawing: Float, sliding: Float, flying: Float) {
        rest = max(0f, rest - dt); if (rest == 0f) row = 0
        finger.to(drawing, dt); slide.to(sliding, dt); wind.to(flying, dt)
    }

    fun play(e: Event) = when (e.what) {
        What.LAND -> if (e.n < 3) Unit else play(ofEvent[e.what.ordinal], min(1f, 0.2f + e.n / 14f), 1f)
        What.MALLOW -> { rest = 4f; play(ofEvent[e.what.ordinal], 1f, note(row++)) }
        else -> play(ofEvent[e.what.ordinal], 1f, 1f)
    }

    private fun note(step: Int): Float { val k = step.coerceIn(0, 10); return (0.8f * 2f.pow((FIVE[k % 5] + 12 * (k / 5)) / 12f)).coerceIn(0.5f, 2f) }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)
    fun undo() = play(undo, 0.8f, 1f)
    fun stick() = play(stick, 0.9f, 1f)
    fun prize() = play(prize, 1f, 1f)

    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun quiet() { finger.stop(); slide.stop(); wind.stop() }
    fun pause() { quiet(); pool.autoPause() }
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private inner class Loop(private val sound: Int) {
        private var stream = 0; private var now = 0f; private var told = 0f
        fun to(volume: Float, dt: Float) {
            now += ((if (muted) 0f else volume) - now) * min(1f, dt * 9f)
            if (now < 0.02f) { stop(); return }
            if (stream == 0) { stream = pool.play(sound, now, now, 2, -1, 1f); told = now } else if (abs(now - told) > 0.03f) { pool.setVolume(stream, now, now); told = now }
        }
        fun stop() { if (stream != 0) pool.stop(stream); stream = 0 }
    }

    private companion object { val FIVE = intArrayOf(0, 2, 4, 7, 9) }
}
