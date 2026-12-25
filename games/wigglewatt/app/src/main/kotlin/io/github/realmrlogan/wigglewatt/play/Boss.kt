package io.github.realmrlogan.wigglewatt.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val WAGON = 2.1f     // between the wagons of the Night Express
private const val PAST = 240       // steps of its way that it remembers
private const val STEP_PAST = 0.25f
const val BOLTS = 60

/** The one in charge of a district. Only a ring drawn right round it does anything, and not while it's [guarded]. */
class Boss(val kind: BossKind, private val arena: Arena) {
    var x = 0f; var y = -arena.level.size * 0.45f
    var heading = 1f
    var hits = kind.hits
    /** Seconds that nothing can hurt it, after a hit. */
    var safe = 2f
    var dizzy = 0f
    /** How far it is puffed up, its arms are out, or its mouth is open. From 0 to 1. */
    var puff = 0f
    var out = false; var since = 0f
    var spin = 0f; var speed = 0f
    /** Goes round and round: what it is doing now. */
    private var clock = 0f; private var did = false; private var dashes = 0
    val phase get() = if (kind != BossKind.DIM) 0 else if (hits > 6) 0 else if (hits > 3) 1 else 2
    /** From 0 to 1, as it gets hurt. */
    private val anger get() = 1f - hits.toFloat() / kind.hits + if (arena.level.rush) 0.3f else 0f
    val r get() = kind.r * if (kind == BossKind.FIZZ || kind == BossKind.DIM && phase == 0) 1f + puff * 0.95f else 1f
    val guarded get() = safe > 0f || puff > 0.35f && (kind == BossKind.FIZZ || kind == BossKind.DIM && phase == 0)

    /** The wagons follow just where the engine went. */
    private val px = FloatArray(PAST); private val py = FloatArray(PAST); private var past = 0; private var stepped = 0f
    val wagons get() = if (kind == BossKind.EXPRESS && coupled) 2 + hits else 0
    /** Now and then the Night Express has to stop for steam, and its wagons roll away. That's the time to ring it. */
    private var coupled = true
    fun wagonX(i: Int) = px[at(i)]; fun wagonY(i: Int) = py[at(i)]
    private fun at(i: Int) = ((past - ((i + 1) * WAGON / STEP_PAST).toInt()) % PAST + PAST) % PAST
    /** Copies of The Big Dim. Their eyes don't glow. */
    val copyX = FloatArray(2); val copyY = FloatArray(2); val copyThere = BooleanArray(2)

    /** Arms of light, for Madame Whirl and for the end. */
    val arms get() = if (kind == BossKind.WHIRL) (if (hits > 3) 2 else 3) else if (kind == BossKind.DIM && phase == 2) 2 else 0
    val armLong get() = kind.r + 4.2f * puff

    init { px.fill(x); py.fill(y) }

    fun step(dt: Float) {
        since += dt
        if (out) return
        safe = max(0f, safe - dt); dizzy = max(0f, dizzy - dt)
        spin = wrap(spin + dt * (1.0f + anger * 0.7f))
        if (dizzy > 0f) { puff = max(0f, puff - dt * 3); speed = 0f; return }
        clock += dt
        val p = arena.player; val seen = p.alive && p.away <= 0f; val far = if (seen) hypot(p.x - x, p.y - y) else 99f; val toPlayer = if (seen) kotlin.math.atan2(p.y - y, p.x - x) else kotlin.math.atan2(-y, -x)
        when (kind) {
            BossKind.SLURP -> { // wanders after you, then breathes in
                val t = clock % (7.5f - 2f * anger); val breathing = t < 2.6f
                if (breathing && !did) { did = true; arena.events.add(What.INHALE, x, y) }; if (!breathing) did = false
                puff = toward(puff, if (breathing) 1f else 0f, dt * 3)
                go(toPlayer, if (breathing) 1.2f else 3.6f + 1.6f * anger, 1.6f, dt)
                if (breathing) arena.pull(x, y, 12f, 3.3f + 1.4f * anger, dt)
            }
            BossKind.TILT -> dashing(toPlayer, 12.5f + 4f * anger, 2 + (anger * 3).toInt(), 4.0f - 0.9f * anger, dt)
            BossKind.FIZZ -> { puffing(6.2f - 2f * anger, 2.4f, 9 + (anger * 6).toInt(), dt); go(toPlayer, if (puff > 0.1f) 1.5f else 4.2f + 1.5f * anger, 2f, dt) }
            BossKind.WHIRL -> { val t = clock % 8f; puff = toward(puff, if (t < 4.4f + 1.2f * anger) 1f else 0f, dt * 1.6f); go(toPlayer, 3.1f + 1.7f * anger, 1.8f, dt) }
            BossKind.EXPRESS -> {
                val t = clock % (10.5f - 2f * anger); val rest = t > 5.8f
                if (rest && coupled) { coupled = false; arena.events.add(What.PUFF, x, y) }
                if (!rest && !coupled) { coupled = true; px.fill(x); py.fill(y) }
                if (t < dt) arena.events.add(What.TRAIN, x, y)
                puff = toward(puff, if (rest) 1f else 0f, dt * 3)
                go(if (far < 5f && t > 2f) heading + 0.5f else toPlayer, if (rest) 1.2f else if (t < 1.6f) 8.2f + 2.4f * anger else 4.9f + 1.4f * anger, 1.5f + 0.7f * anger, dt)
            }
            BossKind.DIM -> when (phase) {
                0 -> { puffing(6f, 2.0f, 10, dt); go(toPlayer, if (puff > 0.1f) 1.6f else 5f, 2.2f, dt) }
                1 -> { dashing(toPlayer, 14f, 2, 3.4f, dt); copies() }
                else -> { val t = clock % 7.4f; puff = toward(puff, if (t < 4f) 1f else 0f, dt * 2f); go(toPlayer, 3.4f + 0.7f * (3 - hits), 2.3f, dt); if (t > 4f && !did) { did = true; fan(7) }; if (t < 1f) did = false }
            }
        }
        val most = arena.level.size - r - 0.3f; val d = hypot(x, y)
        if (d > most) { x *= most / d; y *= most / d; val out = (x * cos(heading) + y * sin(heading)) / most; if (out > 0) { heading = wrap(heading + PI.toFloat() - 2 * wrap(heading - kotlin.math.atan2(y, x))); if (kind == BossKind.TILT) arena.events.add(What.BUMP, x, y) } }
        stepped += speed * dt
        while (stepped >= STEP_PAST) { stepped -= STEP_PAST; past = (past + 1) % PAST; px[past] = x; py[past] = y }
    }

    private fun toward(v: Float, to: Float, by: Float) = if (v < to) min(to, v + by) else max(to, v - by)
    private fun go(way: Float, fast: Float, turn: Float, dt: Float) {
        val d = wrap(way - heading); heading = wrap(heading + d.coerceIn(-turn * dt, turn * dt)); speed = fast
        x += cos(heading) * fast * dt; y += sin(heading) * fast * dt
    }

    /** Rushes in straight lines, then stands still for a while and gets its breath back. */
    private fun dashing(way: Float, fast: Float, most: Int, rest: Float, dt: Float) {
        if (speed > 0.5f) { speed = max(0f, speed - dt * 9f); x += cos(heading) * speed * dt; y += sin(heading) * speed * dt; if (speed == 0f) clock = 0f; return }
        speed = 0f
        val wait = if (dashes == 0) rest else 0.45f
        puff = min(1f, clock / wait) // it shakes more and more
        if (clock >= wait) { dashes = (dashes + 1) % most; heading = way; speed = fast; puff = 0f; arena.events.add(What.DASH, x, y) } else heading = wrap(heading + wrap(way - heading) * min(1f, dt * 5))
    }

    private fun puffing(every: Float, hold: Float, n: Int, dt: Float) {
        val t = clock % every; val on = t > every - hold
        if (on && !did) { did = true; arena.events.add(What.PUFF, x, y); fan(n) }; if (!on) did = false
        puff = toward(puff, if (on) 1f else 0f, dt * 4)
    }
    private fun fan(n: Int) { for (i in 0 until n) arena.bolt(x, y, spin + i * 2 * PI.toFloat() / n, 6.2f + 2f * anger) }

    private fun copies() {
        for (i in 0..1) if (copyThere[i]) { val a = 2.1f * (i + 1); val s = arena.level.size * 0.62f; copyX[i] = toMiddle(x * cos(a) - y * sin(a), s); copyY[i] = toMiddle(x * sin(a) + y * cos(a), s) }
    }
    private fun toMiddle(v: Float, s: Float) = v.coerceIn(-s, s)

    /** Whether something with radius [reach] at (qx, qy) runs into it or anything that belongs to it, now or in [soon] seconds if it goes on like this. */
    fun touches(qx: Float, qy: Float, reach: Float, soon: Float = 0f): Boolean {
        if (out) return false
        val x = x + cos(heading) * speed * soon; val y = y + sin(heading) * speed * soon
        if (hypot(qx - x, qy - y) < r * 0.85f + reach) return true
        for (i in 0 until wagons) if (hypot(qx - wagonX(i), qy - wagonY(i)) < 0.95f + reach) return true
        for (i in 0..1) if (copyThere[i] && hypot(qx - copyX[i], qy - copyY[i]) < r * 0.85f + reach) return true
        if (arms > 0 && puff > 0.15f) {
            val dx = qx - x; val dy = qy - y
            for (i in 0 until arms) { val a = spin + soon + i * 2 * PI.toFloat() / arms; val u = dx * cos(a) + dy * sin(a); val v = dy * cos(a) - dx * sin(a); if (u > 0 && u < armLong && abs(v) < reach * 0.6f + 0.2f) return true }
        }
        return false
    }

    /** A ring has closed round it. Says whether that hurt. */
    fun hit(): Boolean {
        if (guarded || out) return false
        hits--; safe = 3.2f; dizzy = 1.5f; clock = 0f; did = false; dashes = 0; speed = 0f; since = 0f
        if (hits == 0) out = true
        copyThere.fill(kind == BossKind.DIM && phase == 1 && !out)
        return true
    }
}
