package io.github.realmrlogan.snackhorizon.screens

import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.SoundPool
import io.github.realmrlogan.snackhorizon.play.Journey
import io.github.realmrlogan.snackhorizon.play.Phase
import io.github.realmrlogan.snackhorizon.play.Round
import kotlin.math.ceil

private const val POP_GAP_MS = 45L // a crowd falling in is a rattle, not a roar
private const val HURRY_S = 10

/** Watches a journey, once a frame, and plays what it hears. */
class Sounds(assets: AssetManager) {
    var muted = false

    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()

    private fun load(assets: AssetManager, name: String) = assets.openFd("sounds/$name.wav").use { pool.load(it, 1) }
    private val pop = load(assets, "pop")
    private val gulp = load(assets, "gulp")
    private val grow = load(assets, "grow")
    private val whoosh = load(assets, "whoosh")
    private val swallowed = load(assets, "swallowed")
    private val power = load(assets, "power")
    private val tick = load(assets, "tick")
    private val over = load(assets, "over")
    private val win = load(assets, "win")

    // What the round looked like last frame.
    private var round: Round? = null
    private var mass = 0
    private var size = 1
    private var inPlay = true
    private var powers = 0
    private var second = 0
    private var phase = Phase.READY
    private var lastPop = 0L

    fun listen(journey: Journey) {
        val r = journey.round
        val me = r.player
        val now = ceil(r.left).toInt()
        if (r === round) {
            val gained = me.mass - mass
            if (me.size > size) play(grow)
            else if (gained >= 16) play(gulp, rate = if (gained >= 60) 0.75f else 1f)
            else if (gained > 0 && System.currentTimeMillis() - lastPop > POP_GAP_MS) {
                lastPop = System.currentTimeMillis()
                // Bigger bites sound deeper; the wobble keeps a row of them from droning.
                play(pop, volume = 0.6f, rate = 1.35f - 0.05f * minOf(gained, 14) + (me.mass % 5) * 0.04f)
            }
            if (inPlay && !me.inPlay) play(swallowed)
            if (r.powersTaken > powers) play(power)
            if (r.timed && r.phase == Phase.PLAYING && now != second && now in 1..HURRY_S) play(tick)
            if (r.phase != phase) when (r.phase) {
                Phase.COLLAPSING -> play(whoosh)
                Phase.TIME_UP -> play(over)
                Phase.OUTGROWN -> if (journey.won) play(win)
                else -> {}
            }
        }
        round = r
        mass = me.mass; size = me.size; inPlay = me.inPlay; powers = r.powersTaken; second = now; phase = r.phase
    }

    private fun play(sound: Int, volume: Float = 1f, rate: Float = 1f) {
        if (!muted) pool.play(sound, volume, volume, 1, 0, rate)
    }

    fun pause() = pool.autoPause()
    fun resume() = pool.autoResume()
    fun release() = pool.release()
}
