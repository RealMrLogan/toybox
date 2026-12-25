package io.github.realmrlogan.scamper.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.scamper.play.Event

private const val COIN_RUN_MS = 700L // coins picked up this close together climb in pitch
private const val COIN_STEPS = 8

/** Plays what happens in a run. */
class Sounds(assets: AssetManager) {
    var muted = false

    private val pool = gameSounds()

    private val sounds = Event.entries.associateWith { e ->
        pool.load(assets, when (e) {
            Event.LANE -> "turn"
            Event.BUMP -> "bump"
            Event.JUMP -> "jump"
            Event.BOUNCE -> "bounce"
            Event.LAND -> "land"
            Event.SLIDE -> "slide"
            Event.COIN -> "coin"
            Event.PICKUP -> "power"
            Event.POP -> "pop"
            Event.HIT -> "hit"
            Event.FALL -> "fall"
            Event.SMASH -> "smash"
            Event.FINISH -> "win"
            Event.OUT -> "over"
        })
    }

    private var lastCoin = 0L
    private var coinsInARow = 0

    /** Plays and empties [events]. */
    fun play(events: MutableList<Event>) {
        for (e in events) {
            var rate = 1f
            if (e == Event.COIN) {
                val now = System.currentTimeMillis()
                coinsInARow = if (now - lastCoin < COIN_RUN_MS) minOf(coinsInARow + 1, COIN_STEPS) else 0
                lastCoin = now
                rate = 1f + coinsInARow * 0.05f
            }
            if (!muted) pool.play(sounds.getValue(e), 1f, 1f, 1, 0, rate)
        }
        events.clear()
    }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
