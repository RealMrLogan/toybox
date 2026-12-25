package io.github.realmrlogan.pinchpot.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.pinchpot.play.Event
import io.github.realmrlogan.pinchpot.play.What

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(assets: AssetManager) {
    var muted = false
    private val pool = gameSounds(streams = 10)
    private val tap = pool.load(assets, "tap"); private val star = pool.load(assets, "star")
    private val split = pool.load(assets, "split")
    private val ofEvent = IntArray(What.entries.size) { i ->
        when (What.entries[i]) {
            What.PLACE -> "place"; What.MIX -> "mix"; What.PEEL -> "peel"; What.FLICK -> "flick"; What.LOB -> "lob"; What.SPLAT -> "splat"; What.HIT -> "hit"; What.CLINK -> "clink"
            What.CRACK, What.CRUST -> "crack"; What.PUNCH -> "punch"; What.PUFF -> "puff"; What.ROLL -> "roll"; What.LUMP -> "lump"; What.PICK -> "pick"; What.BEATEN -> "beaten"
            What.EATEN -> "eaten"; What.MALLET -> "mallet"; What.MALLET_READY -> "ready"; What.PIN -> "pin"; What.HOP -> "hop"; What.WAVE -> "wave"; What.BIG_WAVE -> "bigwave"
            What.BOSS -> "boss"; What.BLOB -> "blob"; What.WAKE, What.MEND -> "wake"; What.TIDE -> "tide"; What.HEAT -> "heat"; What.TURN -> "turn"; What.WON -> "won"; What.LOST -> "lost"; What.NO -> "no"
            What.SPLIT -> null
        }?.let { pool.load(assets, it) } ?: 0
    }
    /** The least time between two of the same, or a full table would rattle. */
    private val rest = FloatArray(What.entries.size) { when (What.entries[it]) { What.FLICK -> 0.09f; What.HIT, What.CLINK -> 0.08f; What.PUNCH, What.BEATEN, What.LUMP -> 0.06f; else -> 0.02f } }
    private val quiet = FloatArray(What.entries.size); private var turn = 0

    /** Lets sounds through again. Call it once a frame. */
    fun step(dt: Float) { for (i in quiet.indices) if (quiet[i] > 0f) quiet[i] -= dt }

    fun play(e: Event) {
        val i = e.what.ordinal
        if (quiet[i] > 0f || e.what == What.BOSS && e.n != 0) return
        quiet[i] = rest[i]; turn = (turn + 1) % 5
        // A little higher or lower each time, as if by hand.
        play(if (e.what == What.SPLIT) split else ofEvent[i], if (e.what == What.HIT || e.what == What.FLICK) 0.6f else 1f, when (e.what) { What.WON, What.LOST, What.MALLET_READY, What.WAVE, What.BIG_WAVE, What.BOSS -> 1f; else -> 0.92f + 0.04f * turn })
    }

    fun star(n: Int) = play(star, 1f, 1f + n * 0.12f)
    fun tap() = play(tap, 0.8f, 1f)
    private fun play(sound: Int, volume: Float, rate: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, rate) }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
