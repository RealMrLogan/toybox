package io.github.realmrlogan.hopstitch.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.hopstitch.play.Event

private const val FORGET_MS = 1200L // after this long without a hop, the little tune starts again

/** Semitones above the lowest: one note for each hop, so a good crossing plays a tune. */
private val TUNE = intArrayOf(0, 4, 7, 4, 9, 7, 12, 9, 7, 4, 7, 2, 4, 0, 2, -3)

/** Plays what happens in a run. */
class Sounds(assets: AssetManager) {
    var muted = false

    private val pool = gameSounds()
    private val sounds = Event.entries.map { pool.load(assets, it.name.lowercase()) }
    private val rates = FloatArray(TUNE.size) { Math.pow(2.0, TUNE[it] / 12.0).toFloat() }
    private var lastHop = 0L
    private var note = 0

    /** Plays and empties [events]. */
    fun play(events: MutableList<Event>) {
        for (i in events.indices) {
            val e = events[i]
            var rate = 1f
            if (e == Event.HOP) {
                val now = System.currentTimeMillis()
                note = if (now - lastHop < FORGET_MS) (note + 1) % TUNE.size else 0
                lastHop = now
                rate = rates[note]
            }
            if (!muted) pool.play(sounds[e.ordinal], 1f, 1f, 1, 0, rate)
        }
        events.clear()
    }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
