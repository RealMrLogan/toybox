package io.github.realmrlogan.parlantern.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.parlantern.scene.file

enum class Sound { TAP, PICK, DROP, TILE, BACK, GOOD, FIRST, WRONG, COIN, STEP, HINT, BELL, STAR, BUY, OPEN, CLOSE }

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds()
    private val ids = IntArray(Sound.entries.size) { pool.load(assets, Sound.entries[it].file) }
    /** [up] is how many notes higher. */
    fun play(s: Sound, volume: Float = 1f, up: Int = 0) { if (!muted) pool.play(ids[s.ordinal], volume, volume, 1, 0, RATES[up.coerceIn(0, RATES.size - 1)]) }
    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
    private companion object { val RATES = floatArrayOf(1f, 1.122f, 1.26f, 1.498f, 1.682f, 2f) }
}
