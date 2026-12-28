package io.github.realmrlogan.skidderwink.screens

import android.content.res.AssetManager
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.gamekit.load
import io.github.realmrlogan.skidderwink.play.Car
import io.github.realmrlogan.skidderwink.play.FASTEST
import io.github.realmrlogan.skidderwink.play.Happening
import io.github.realmrlogan.skidderwink.play.News

private const val RIVALS = 0.3f         // how loud what happens to a rival is
private const val MOTOR = 0.34f

/** Plays what happens in a race, and the motors of the players' cars. */
class Sounds(assets: AssetManager) {
    var muted = false
        set(value) { field = value; if (value) still() }

    private val pool = gameSounds(8)
    private val sounds = Happening.entries.map { pool.load(assets, it.name.lowercase()) }
    private val motor = pool.load(assets, "motor")
    private val running = IntArray(2)

    /** Plays and empties [news]. What happens to the first [people] cars is louder. */
    fun play(news: MutableList<News>, people: Int) {
        for (i in news.indices) {
            val n = news[i]; val loud = if (n.car < people) 1f else RIVALS
            if (!muted) pool.play(sounds[n.what.ordinal], loud, loud, if (n.car < people) 1 else 0, 0, 1f)
        }
        news.clear()
    }

    /** The whirr of a player's motor, higher the faster it goes. Call it for every picture. */
    fun drive(player: Int, c: Car, on: Boolean) {
        if (muted || !on || !c.ready || c.speed < 0.5f) { if (running[player] != 0) pool.setVolume(running[player], 0f, 0f); return }
        val rate = 0.55f + 1.15f * c.speed / FASTEST; val loud = MOTOR * (if (c.holding) 1f else 0.45f)
        if (running[player] == 0) running[player] = pool.play(motor, loud, loud, 2, -1, rate) // 0 until it's loaded
        else { pool.setRate(running[player], rate.coerceIn(0.5f, 2f)); pool.setVolume(running[player], loud, loud) }
    }

    /** Stops the motors. */
    fun still() { for (i in running.indices) { if (running[i] != 0) pool.stop(running[i]); running[i] = 0 } }

    fun pause() { still(); pool.autoPause() }
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
