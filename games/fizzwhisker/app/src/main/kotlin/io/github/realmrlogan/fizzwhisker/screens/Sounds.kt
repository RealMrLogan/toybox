package io.github.realmrlogan.fizzwhisker.screens

import android.content.res.AssetManager
import io.github.realmrlogan.fizzwhisker.play.Event
import io.github.realmrlogan.fizzwhisker.play.What
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import kotlin.math.max
import kotlin.math.pow

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 10)
    private val tap = pool.load(assets, "tap"); private val buy = pool.load(assets, "buy"); private val fizz = pool.load(assets, "fizz")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].name.lowercase().replace("_", "")) }
    /** Caps picked up in a row climb a scale. */
    private var row = 0; private var rest = 0f; private var last = 1f
    private var stream = 0; private var loud = 0f

    /** Call it once a frame. [on] is whether the bottles are fizzing, which goes on for as long as they are. */
    fun step(dt: Float, on: Boolean) {
        rest = max(0f, rest - dt); if (rest == 0f) row = 0; last += dt
        val want = if (on && !muted) 0.34f else 0f; if (want == loud) return
        loud = if (want > loud) (loud + dt * 4).coerceAtMost(want) else (loud - dt * 3).coerceAtLeast(want)
        if (stream == 0 && loud > 0f) stream = pool.play(fizz, loud, loud, 2, -1, 1f)
        else if (stream != 0) { pool.setVolume(stream, loud, loud); if (loud == 0f) { pool.stop(stream); stream = 0 } }
    }
    fun quiet() { if (stream != 0) pool.stop(stream); stream = 0; loud = 0f }

    fun play(e: Event) {
        if (e.what == What.CAP) { rest = 0.5f; if (last > 0.045f) { last = 0f; play(ofEvent[0], 0.6f, note(row++)) } }
        else play(ofEvent[e.what.ordinal], if (e.what in SOFT) 0.5f else 1f, if (e.what == What.BOSS_HIT) 0.9f + e.n * 0.06f else 1f)
    }
    private fun note(step: Int): Float { val k = step % 20; val up = if (k <= 10) k else 20 - k; return (0.75f * 2f.pow((FIVE[up % 5] + 12 * (up / 5)) / 12f)).coerceIn(0.5f, 2f) }

    fun tap() = play(tap, 0.8f, 1f)
    fun buy() = play(buy, 1f, 1f)
    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() { quiet(); pool.autoPause() }
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val FIVE = intArrayOf(0, 2, 4, 7, 9); val SOFT = setOf(What.LAND, What.FOAM, What.FLAP, What.HOP, What.THROW, What.AIM) }
}
