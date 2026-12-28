package io.github.realmrlogan.fibbercake.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load

/** Short sounds, by name. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 8)
    private val ids = NAMES.associateWith { pool.load(assets, it) }
    fun play(name: String, volume: Float = .8f, rate: Float = 1f) { if (!muted) ids[name]?.let { pool.play(it, volume, volume, 1, 0, rate) } }
    fun tap() = play("tap", .6f)
    fun star(n: Int) = play("star", .8f, 1f + n * .12f)
    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()

    companion object { val NAMES = listOf("tap", "star", "cut", "clunk", "swish", "whoosh", "fit", "snug", "nope", "munch", "happy", "won", "lost", "lift") }
}
