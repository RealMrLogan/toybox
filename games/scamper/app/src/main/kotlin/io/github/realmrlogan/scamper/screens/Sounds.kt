package io.github.realmrlogan.scamper.screens

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import io.github.realmrlogan.scamper.play.Event

private const val COIN_RUN_MS = 700L // coins picked up this close together climb in pitch
private const val COIN_STEPS = 8

/** Plays what happens in a run. */
class Sounds(assets: AssetManager) {
    var muted = false

    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()

    private fun load(assets: AssetManager, name: String) = assets.openFd("sounds/$name.wav").use { pool.load(it, 1) }
    private val sounds = Event.entries.associateWith { e ->
        load(assets, when (e) {
            Event.LANE -> "turn"
            Event.BUMP -> "bump"
            Event.JUMP -> "jump"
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
