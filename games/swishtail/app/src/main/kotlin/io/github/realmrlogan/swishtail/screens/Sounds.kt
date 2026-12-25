package io.github.realmrlogan.swishtail.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.swishtail.play.Event
import io.github.realmrlogan.swishtail.play.What
import kotlin.math.min

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val swish = pool.load(assets, "swish")
    private val stamp = pool.load(assets, "stamp")
    private val tap = pool.load(assets, "tap")
    private val ofEvent = IntArray(What.entries.size) { i ->
        when (What.entries[i]) {
            What.CUT -> "cut"; What.NICK -> "nick"; What.SKID, What.BIG_SKID -> "skid"; What.POP -> "pop"; What.BLOT -> "splat"; What.GLOW -> "glow"
            What.FLOURISH -> "flourish"; What.DRY -> "dry"; What.HALF -> "half"; What.WHOLE -> "whole"; What.BIG_COMES -> "bigcomes"
            What.BIG_HIT -> "bighit"; What.BIG_BURST -> "bigburst"; What.SLIP -> "slip"; What.OVER -> null
        }?.let { pool.load(assets, it) } ?: 0
    }
    private var cuts = 0

    fun play(e: Event) {
        val s = ofEvent[e.what.ordinal]
        if (s == 0) return
        val rate = when (e.what) {
            What.CUT -> 0.9f + (cuts++ * 7 % 5) * 0.06f // never quite the same twice
            What.FLOURISH -> min(1.8f, 0.8f + e.n * 0.08f)
            else -> 1f
        }
        play(s, 1f, rate)
    }

    fun swish() = play(swish, 0.7f, 0.9f + (cuts % 3) * 0.1f)
    fun stamp(n: Int) = play(stamp, 1f, 1f + n * 0.08f)
    fun tap() = play(tap, 0.8f, 1f)

    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
