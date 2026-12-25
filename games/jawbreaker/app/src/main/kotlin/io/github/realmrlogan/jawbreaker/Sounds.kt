package io.github.realmrlogan.jawbreaker

import android.content.Context
import io.github.realmrlogan.gamekit.gameSounds
import io.github.realmrlogan.jawbreaker.run.Effect
import io.github.realmrlogan.jawbreaker.run.Event
import io.github.realmrlogan.jawbreaker.run.Phase
import java.util.concurrent.Executors
import kotlin.math.abs

private const val AGAIN_NS = 45_000_000L // the same sound twice within this is heard as one

/**
 * Plays the game's sounds. Nothing depends on hearing them: each has a match on the screen.
 * Starting a sound can take longer than a frame when many play at once, so it never happens on the thread that draws.
 */
class Sounds(context: Context, muted: Boolean) {
    private val pool = gameSounds(streams = 8)
    private val worker = Executors.newSingleThreadExecutor()
    private val started = LongArray(Effect.entries.size)

    private val effects = mapOf(
        Effect.BITE to R.raw.bite, Effect.HURT to R.raw.hurt, Effect.EATEN to R.raw.eaten, Effect.BOOM to R.raw.boom,
        Effect.BOLT to R.raw.bolt, Effect.FLIP to R.raw.flip, Effect.WRECKED to R.raw.lose, Effect.MISSED to R.raw.lose, Effect.CHASER to R.raw.chaser,
        Effect.MINE to R.raw.mine, Effect.CLANG to R.raw.clang, Effect.RAISE to R.raw.press_up, Effect.SLAM to R.raw.slam,
        Effect.PART to R.raw.piston, Effect.BOSS_DOWN to R.raw.boom, Effect.FINISH to R.raw.win,
        Effect.BURN to R.raw.burn, Effect.SPLASH to R.raw.splash, Effect.LOB to R.raw.lob, Effect.STEAM to R.raw.steam,
        Effect.HORN to R.raw.horn, Effect.CLANG_BACK to R.raw.clang,
        Effect.GEAR to R.raw.gear, Effect.SHOCK to R.raw.shock, Effect.SHIELD to R.raw.shield, Effect.SPRING to R.raw.spring,
        Effect.GATE to R.raw.eaten, Effect.SHRED to R.raw.piston,
        Effect.PLATED to R.raw.clang, Effect.CHILL to R.raw.freeze, Effect.ZAP to R.raw.zap, Effect.SAW to R.raw.saw, Effect.FIX to R.raw.fix,
        Effect.SNOW to R.raw.splash, Effect.THORNS to R.raw.bite,
        Effect.CRASH to R.raw.slam, Effect.POWER to R.raw.fix, Effect.REVIVE to R.raw.fix, Effect.LOOP to R.raw.flip, Effect.CREAK to R.raw.press_up,
        Effect.RAMPAGE to R.raw.horn, Effect.RIVAL to R.raw.chaser,
    ).mapValues { (_, id) -> pool.load(context, id, 1) }
    private val buy = pool.load(context, R.raw.buy, 1)
    private val boost = pool.load(context, R.raw.boost, 1)
    private val engine = pool.load(context, R.raw.engine, 1)
    private var engineStream = 0 // only the worker touches it
    private var wasBoosting = false

    var muted = muted
        set(value) { field = value; if (value) hush() }

    fun play(event: Event) {
        val i = event.effect.ordinal; val now = System.nanoTime()
        if (now - started[i] < AGAIN_NS) return
        started[i] = now
        play(effects.getValue(event.effect), if (event.effect == Effect.BOLT) 0.35f else 0.8f)
    }
    fun bought() = play(buy, 0.8f)

    private fun play(sound: Int, volume: Float) { if (!muted) later { pool.play(sound, volume, volume, 1, 0, 1f) } }

    /** Keeps the engine note in step with the run; call it every frame. Only a change that can be heard is passed on. */
    fun engine(phase: Phase, speed: Float, gas: Boolean, boosting: Boolean) {
        if (muted || phase != Phase.PLAYING) { if (running) hush(); return }
        if (boosting && !wasBoosting) play(boost, 0.6f)
        wasBoosting = boosting
        val rate = (0.7f + speed / 16f + if (boosting) 0.25f else 0f).coerceIn(0.5f, 2f)
        val volume = if (gas) 0.28f else 0.16f
        if (running && abs(rate - lastRate) < 0.03f && volume == lastVolume) return
        running = true; lastRate = rate; lastVolume = volume
        later {
            if (engineStream == 0) engineStream = pool.play(engine, volume, volume, 0, -1, rate) // 0 until it has loaded
            else { pool.setRate(engineStream, rate); pool.setVolume(engineStream, volume, volume) }
        }
    }
    private var running = false; private var lastRate = 0f; private var lastVolume = 0f

    private fun hush() {
        running = false; wasBoosting = false
        later { if (engineStream != 0) pool.stop(engineStream); engineStream = 0 }
    }

    private fun later(work: () -> Unit) { if (!worker.isShutdown) worker.execute(work) }

    fun release() { later { pool.release() }; worker.shutdown() }
}
