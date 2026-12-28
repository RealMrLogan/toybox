package io.github.realmrlogan.jitterbox.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.jitterbox.play.What

/** The short sounds. They are quieter than the song, and nothing depends on hearing them. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val tap = pool.load(assets, "tap"); private val star = pool.load(assets, "star"); private val skip = pool.load(assets, "skip")
    private val ofWhat = IntArray(What.entries.size) { i -> when (What.entries[i]) { What.AGAIN -> "count"; What.MODE -> "turn"; What.WON -> "win"; else -> What.entries[i].name.lowercase() }.let { pool.load(assets, it) } }
    private val loud = FloatArray(What.entries.size) { i -> when (What.entries[i]) { What.HOP, What.FLIP, What.FLAP -> .4f; What.LAND -> .25f; What.CRASH, What.NOTE, What.WON -> .8f; else -> .55f } }

    fun play(w: What) = play(ofWhat[w.ordinal], loud[w.ordinal])
    fun tap() = play(tap, .7f)
    fun star(n: Int) = play(star, .8f, 1f + n * .12f)
    fun skip() = play(skip, .7f)
    private fun play(sound: Int, volume: Float, rate: Float = 1f) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
