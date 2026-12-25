package io.github.realmrlogan.wigglewatt.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.wigglewatt.play.Events
import io.github.realmrlogan.wigglewatt.play.What
import kotlin.math.pow

val What.sound get() = name.lowercase().replace("_", "")

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    @Volatile var muted = false
    private val pool = gameSounds(streams = 8)
    private val tap = pool.load(assets, "tap"); private val star = pool.load(assets, "star")
    private val ofEvent = IntArray(What.entries.size) { pool.load(assets, What.entries[it].sound) }
    private val rests = FloatArray(What.entries.size)
    /** Sparks eaten one after another climb a scale. */
    private var streak = 0; private var since = 9f

    fun step(dt: Float) { since += dt; if (since > 0.6f) streak = 0; for (i in rests.indices) rests[i] -= dt }

    /** Only what's near enough to matter: a rival that pops far away is quiet. */
    fun play(e: Events, x: Float, y: Float) {
        for (i in 0 until e.count) {
            val w = e.what[i]; val k = w.ordinal; if (rests[k] > 0f) continue
            rests[k] = if (w == What.SPARK || w == What.BIG) 0.055f else 0.12f
            when (w) {
                What.SPARK, What.BIG -> { since = 0f; streak++; play(ofEvent[k], 0.7f, 2f.pow(SCALE[(streak / 2).coerceAtMost(SCALE.size - 1)] / 12f)) }
                What.RING -> play(ofEvent[k], if (e.n[i] > 0) 1f else 0.5f, 1f)
                What.POP, What.BUMP, What.TRAIN, What.WARN -> { val d = if (w == What.POP || w == What.BUMP) kotlin.math.hypot(e.x[i] - x, e.y[i] - y) else 0f; if (d < 26f) play(ofEvent[k], (1f - d / 26f) * 0.8f, 1f) }
                else -> play(ofEvent[k], 1f, 1f)
            }
        }
    }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)
    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    private companion object { val SCALE = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24) }
}
