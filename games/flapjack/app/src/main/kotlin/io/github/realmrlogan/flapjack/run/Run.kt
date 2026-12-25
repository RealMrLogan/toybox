package io.github.realmrlogan.flapjack.run

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin
import kotlin.random.Random

// All tuning is in screen heights (H) so it plays the same on every resolution.
private const val GRAVITY = 2.6f
private const val FLAP = -0.75f
private const val SPEED = 0.35f
private const val PIPE_W = 0.15f
private const val RADIUS = 0.028f
private const val COIN_R = 0.022f
private const val GROUND = 0.88f

// A run starts roomy and tightens evenly, pillar by pillar, until EASE_PIPES have gone by; then it stays put.
private const val GAP_START = 0.36f     // opening to fly through
private const val GAP_END = 0.27f
private const val SPACING_START = 0.8f  // from one pillar to the next
private const val SPACING_END = 0.6f
const val EASE_PIPES = 30

/** From [start] at a run's first pillar to [end] at pillar number [EASE_PIPES] and every one after it. */
private fun eased(start: Float, end: Float, pipe: Int) = start + (end - start) * minOf(1f, pipe / EASE_PIPES.toFloat())

// Look only, never gameplay: the wing beat after each tap, and the hat drifting up off the head while falling.
const val FLAP_S = 0.22f          // one wing beat
const val WING_BEAT_DEG = 55f     // how far the wing swings up at the top of the beat
private const val HAT_FALL_SPEED = 0.9f // falling speed (in H per second) at which the hat floats fully
private const val HAT_EASE = 10f        // per second: how quickly the hat follows
private const val TILT_EASE = 14f       // per second: how quickly the tilt follows the speed (no snapping on a tap)

// Bonus coins: most coins are worth 1; now and then one is worth 2 or 3, drawn bigger so kids spot it.
private const val COIN_3_CHANCE = 0.05f
private const val COIN_2_CHANCE = 0.12f

/** Value of a newly spawned coin, from a uniform [roll] in 0..1. */
fun coinValueFor(roll: Float) = when {
    roll < COIN_3_CHANCE -> 3
    roll < COIN_3_CHANCE + COIN_2_CHANCE -> 2
    else -> 1
}

/** Size of a coin worth [value] relative to a 1-coin; drawn and hit size alike, so a pickup matches what kids see. */
fun coinScale(value: Int) = 1f + 0.2f * (value - 1)

const val BURST_S = 0.4f
const val RESTART_DELAY_S = 0.6f // so a panic tap right after dying doesn't skip the result

enum class Phase { READY, PLAYING, PAUSED, DEAD } // PAUSED: mid-run, waiting for a tap to carry on

/**
 * One run of the game: pure simulation in pixels, no Android types, no allocations after construction.
 * Pipes live in recycled slots; slot i also owns the coin that sits halfway to the next pipe.
 */
class Run(val w: Float, val h: Float, private val rnd: Random = Random.Default) {
    val radius = RADIUS * h
    val pipeW = PIPE_W * h
    val groundY = GROUND * h
    val coinR = COIN_R * h

    /** Enough slots, even at the tightest spacing, that a recycled pipe always reappears off the right edge of 20:9 landscape phones. */
    val n = ceil(w / (SPACING_END * h)).toInt() + 2
    val px = FloatArray(n)
    val gapTop = FloatArray(n)
    val gap = FloatArray(n)
    val spacing = FloatArray(n) // from this pipe to the next
    val coinY = FloatArray(n)
    val coinTaken = BooleanArray(n)
    val coinValue = IntArray(n)
    private val passed = BooleanArray(n)
    private var spawned = 0 // pipes made this run; sets how tight the next one is

    val birdX = w * 0.3f
    var birdY = 0f; private set
    var vel = 0f; private set // px/s, + is down; the view tilts by it
    var phase = Phase.READY; private set
    var score = 0; private set
    var coins = 0; private set
    private var paid = 0 // coins already handed to the wallet
    var sinceDeath = 0f; private set
    var sinceFlap = FLAP_S; private set // seconds since the last tap; FLAP_S or more = wing at rest
    var hatLift = 0f; private set       // 0..1: how far the hat floats off the head
    var tiltDeg = 0f; private set       // nose up is negative; eases towards the speed-based angle

    /** Wing angle for this moment of the beat: up and back down once per tap. */
    val wingLiftDeg get() = if (sinceFlap < FLAP_S) WING_BEAT_DEG * sin(PI.toFloat() * sinceFlap / FLAP_S) else 0f
    val hit = FloatArray(2) // where the run ended, for the burst effect

    val canRestart get() = phase == Phase.DEAD && sinceDeath >= RESTART_DELAY_S

    init { reset() }

    fun coinX(i: Int) = px[i] + (pipeW + spacing[i]) / 2
    fun coinRadius(i: Int) = coinR * coinScale(coinValue[i])

    fun tap() {
        when (phase) {
            Phase.DEAD -> if (canRestart) reset()
            else -> { phase = Phase.PLAYING; vel = FLAP * h; sinceFlap = 0f }
        }
    }

    /** Holds a live run still (app left, shade pulled down); the next tap carries on. */
    fun pause() { if (phase == Phase.PLAYING) phase = Phase.PAUSED }

    /** Coins earned since the last call, so leaving mid-run keeps them and nothing is paid twice. */
    fun takeUnpaid(): Int = (coins - paid).also { paid = coins }

    /**
     * Carries [old] on at this run's size (rotation, split screen), paused. Everything is scaled by height,
     * like the tuning; pipes keep their distance from the character and their order.
     */
    fun continueFrom(old: Run) {
        if (old.phase == Phase.READY) return
        val k = h / old.h
        phase = if (old.phase == Phase.DEAD) Phase.DEAD else Phase.PAUSED
        score = old.score; coins = old.coins; paid = old.paid; sinceDeath = old.sinceDeath
        birdY = old.birdY * k; vel = old.vel * k; hatLift = old.hatLift; tiltDeg = old.tiltDeg
        hit[0] = birdX + (old.hit[0] - old.birdX) * k; hit[1] = old.hit[1] * k
        val order = (0 until old.n).sortedBy { old.px[it] } // allocates, but only on a resize
        val m = minOf(n, old.n)
        for (j in 0 until m) {
            val i = order[j]
            px[j] = birdX + (old.px[i] - old.birdX) * k
            gapTop[j] = old.gapTop[i] * k; gap[j] = old.gap[i] * k; spacing[j] = old.spacing[i] * k
            coinY[j] = old.coinY[i] * k
            coinTaken[j] = old.coinTaken[i]; coinValue[j] = old.coinValue[i]; passed[j] = old.passed[i]
        }
        spawned = old.spawned - (old.n - m) // pipes that didn't fit here come round again
        for (j in m until n) respawnAfterPrevious(j)
    }

    fun step(dt: Float) {
        if (phase == Phase.DEAD) { sinceDeath += dt; return }
        if (phase != Phase.PLAYING) return

        sinceFlap = minOf(sinceFlap + dt, FLAP_S)
        // The hat lags behind when falling from the top of a hop, and settles back when rising.
        val hatTarget = (vel / (HAT_FALL_SPEED * h)).coerceIn(0f, 1f)
        hatLift += (hatTarget - hatLift) * minOf(1f, HAT_EASE * dt)
        // Nose up when rising: a flap (-0.75h/s) aims for ~-25°, a long fall tips towards 60°.
        val tiltTarget = (vel / h * 40f).coerceIn(-25f, 60f)
        tiltDeg += (tiltTarget - tiltDeg) * minOf(1f, TILT_EASE * dt)

        vel += GRAVITY * h * dt
        birdY = maxOf(radius, birdY + vel * dt)
        if (birdY + radius >= groundY) {
            birdY = groundY - radius
            hit[0] = birdX; hit[1] = groundY
            die()
            return
        }
        for (i in 0 until n) px[i] -= SPEED * h * dt // all of them first: a recycled pipe is placed after another
        for (i in 0 until n) {
            if (px[i] + spacing[i] < 0) respawnAfterPrevious(i) // pipe and its coin both off-screen
            if (!coinTaken[i] && overlaps(birdX, birdY, radius, coinX(i), coinY[i], coinRadius(i))) { coinTaken[i] = true; coins += coinValue[i] }
            if (hits(birdX, birdY, radius, px[i], pipeW, gapTop[i], gapTop[i] + gap[i])) {
                contact(birdX, birdY, px[i], pipeW, gapTop[i], gapTop[i] + gap[i], hit)
                die()
                return
            }
            if (!passed[i] && px[i] + pipeW < birdX) { passed[i] = true; score++ } // after the hit test: a crash isn't a pass
        }
    }

    private fun die() {
        phase = Phase.DEAD // frozen in place: step() no longer moves anything
        sinceDeath = 0f
    }

    private fun reset() {
        phase = Phase.READY; score = 0; coins = 0; paid = 0; sinceDeath = 0f
        birdY = h * 0.45f; vel = 0f; sinceFlap = FLAP_S; hatLift = 0f; tiltDeg = 0f
        spawned = 0
        respawn(0, w + h * 0.3f)
        for (i in 1 until n) respawnAfterPrevious(i)
    }

    /** Slots are always in screen order, wrapping round, so the pipe before slot [i] is the farthest one. */
    private fun respawnAfterPrevious(i: Int) {
        val last = (i + n - 1) % n
        respawn(i, px[last] + spacing[last])
    }

    private fun respawn(i: Int, x: Float) {
        px[i] = x; passed[i] = false; coinTaken[i] = false
        val open = eased(GAP_START, GAP_END, spawned)
        gap[i] = open * h
        spacing[i] = eased(SPACING_START, SPACING_END, spawned) * h
        spawned++
        gapTop[i] = h * (0.12f + rnd.nextFloat() * (GROUND - 0.24f - open))
        coinY[i] = h * (0.2f + rnd.nextFloat() * (GROUND - 0.4f))
        coinValue[i] = coinValueFor(rnd.nextFloat())
    }
}
