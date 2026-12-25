package io.github.realmrlogan.tanglewick.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.tanglewick.play.Event

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val ofEvent = IntArray(Event.entries.size) { pool.load(assets, Event.entries[it].name.lowercase()) }
    private val tap = pool.load(assets, "tap"); private val buy = pool.load(assets, "buy"); private val no = pool.load(assets, "no")
    private var run = 0; private var last = 0L

    fun play(e: Event) {
        var rate = 1f
        if (e == Event.COIN) { // coins picked up one after another climb the scale
            val now = System.nanoTime(); run = if (now - last < 700_000_000) (run + 1).coerceAtMost(12) else 0; last = now
            rate = 1f + STEPS[run % 5] + if (run >= 10) 1f else if (run >= 5) 0.5f else 0f
        }
        play(ofEvent[e.ordinal], if (e == Event.COIN || e == Event.SINK) 0.6f else 1f, rate.coerceAtMost(2f))
    }

    fun tap() = play(tap, 0.8f, 1f)
    fun buy() = play(buy, 1f, 1f)
    fun no() = play(no, 0.8f, 1f)

    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
    private companion object { val STEPS = floatArrayOf(0f, 0.12f, 0.25f, 0.335f, 0.5f) }
}
