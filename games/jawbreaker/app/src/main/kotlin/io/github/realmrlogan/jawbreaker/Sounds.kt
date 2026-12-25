package io.github.realmrlogan.jawbreaker

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import io.github.realmrlogan.jawbreaker.run.Effect
import io.github.realmrlogan.jawbreaker.run.Event
import io.github.realmrlogan.jawbreaker.run.Phase

/** Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen. */
class Sounds(context: Context, muted: Boolean) {
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()

    private val effects = mapOf(
        Effect.BITE to R.raw.bite, Effect.HURT to R.raw.hurt, Effect.EATEN to R.raw.eaten, Effect.BOOM to R.raw.boom,
        Effect.BOLT to R.raw.bolt, Effect.FLIP to R.raw.flip, Effect.WRECKED to R.raw.lose, Effect.CHASER to R.raw.chaser,
        Effect.MINE to R.raw.mine, Effect.CLANG to R.raw.clang, Effect.RAISE to R.raw.press_up, Effect.SLAM to R.raw.slam,
        Effect.PISTON to R.raw.piston, Effect.BOSS_DOWN to R.raw.boom, Effect.FINISH to R.raw.win,
    ).mapValues { (_, id) -> pool.load(context, id, 1) }
    private val buy = pool.load(context, R.raw.buy, 1)
    private val boost = pool.load(context, R.raw.boost, 1)
    private val engine = pool.load(context, R.raw.engine, 1)
    private var engineStream = 0
    private var wasBoosting = false

    var muted = muted
        set(value) { field = value; if (value) stopEngine() }

    fun play(event: Event) = play(effects.getValue(event.effect), if (event.effect == Effect.BOLT) 0.35f else 0.8f)
    fun bought() = play(buy, 0.8f)

    private fun play(sound: Int, volume: Float) { if (!muted) pool.play(sound, volume, volume, 1, 0, 1f) }

    /** Keeps the engine note in step with the run; call it every frame. */
    fun engine(phase: Phase, speed: Float, gas: Boolean, boosting: Boolean) {
        if (muted || phase != Phase.PLAYING) { stopEngine(); return }
        if (boosting && !wasBoosting) play(boost, 0.6f)
        wasBoosting = boosting
        if (engineStream == 0) engineStream = pool.play(engine, 0.2f, 0.2f, 0, -1, 1f) // 0 until it has loaded
        if (engineStream == 0) return
        pool.setRate(engineStream, (0.7f + speed / 16f + if (boosting) 0.25f else 0f).coerceIn(0.5f, 2f))
        val volume = if (gas) 0.28f else 0.16f
        pool.setVolume(engineStream, volume, volume)
    }

    private fun stopEngine() {
        if (engineStream != 0) pool.stop(engineStream)
        engineStream = 0
        wasBoosting = false
    }

    fun release() = pool.release()
}
