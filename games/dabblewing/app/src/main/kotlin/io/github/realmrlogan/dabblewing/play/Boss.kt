package io.github.realmrlogan.dabblewing.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Saved by its place in the list, so only add at the end. [high] is how far over the ground it flies, [speed] how fast it runs at first, [every] the seconds between its throws. */
enum class BossKind(val title: String, val hits: Int, val speed: Float, val high: Float, val sway: Float, val every: Float, val throws: List<FoeKind>) {
    THUMB("Thumbprint", 4, 10.5f, 1.4f, 0f, 3.6f, listOf(FoeKind.BLOT)),
    JAR("Murky Jar", 5, 11f, 1.5f, 0f, 3.0f, listOf(FoeKind.PUDDLE)),
    RING("Coffee Ring", 6, 11.5f, 2.2f, 2.2f, 3.0f, listOf(FoeKind.PUFF, FoeKind.BLOT)),
    CRUMPLE("The Crumple", 6, 12f, 4.2f, 2.6f, 2.8f, listOf(FoeKind.PUFF, FoeKind.ZAP)),
    WHITEOUT("Whiteout", 7, 12.6f, 1.8f, 0f, 2.4f, listOf(FoeKind.PUDDLE, FoeKind.BLOT, FoeKind.PUFF)),
    GREY("Old Grey", 7, 12.6f, 6.0f, 2.2f, 2.0f, listOf(FoeKind.ZAP, FoeKind.PUFF, FoeKind.ZAP, FoeKind.BLOT)),
}

const val BOSS_R = 2.2f
private const val LEAP_S = 1.5f   // it gets away this long after a hit, and can't be hit
private const val AHEAD = 30f     // and this far
private const val WAITS = 45f     // it slows down rather than get further away than this
private const val TIRES_S = 9.5f  // out of breath after running this long,
private const val RESTS_S = 3.2f  // and for this long
private const val LOW = 2f        // tired ones come down to here

/** Runs ahead of Dab over the hills. Catch it up from any side to hit it. */
class Boss(val kind: BossKind, moon: Boolean, tries: Int) {
    private val random = Random(kind.ordinal + 5)
    val whole = max(2, kind.hits + (if (moon) 1 else 0) - min(4, tries / 2))
    /** Lost tries bring its first rest sooner. */
    private val tires = max(4f, TIRES_S + (if (moon) 1.5f else 0f) - 0.5f * tries)
    private val quick = kind.speed + if (moon) 1.3f else 0f
    private val rests = RESTS_S + 0.15f * min(tries, 12)
    var hits = whole; private set
    var x = 62f; private set
    var y = 14f; private set
    var time = 0f; private set
    var sinceHit = 9f; private set
    private var next = 4f
    private var turn = 0
    val beaten get() = hits == 0
    /** Since it last leapt ahead: after a hit, or because Dab went past it. */
    var sinceLeap = 9f; private set
    val safe get() = sinceLeap < LEAP_S

    /** Out of breath: slow, and low enough for anyone. */
    val tired get() = !beaten && sinceLeap > tires

    fun step(dt: Float, hills: Hills, dabX: Float, throws: (FoeKind, Float) -> Unit) {
        time += dt; sinceHit += dt; sinceLeap += dt
        if (beaten) { x += 6f * dt; y += (9f - 26f * sinceHit) * dt; return }
        val ahead = x - dabX; if (ahead < -5f && !safe) sinceLeap = 0f
        if (sinceLeap > tires + rests) sinceLeap = LEAP_S // breath back, and off again
        val pace = if (safe) max(quick, (AHEAD - ahead) / (LEAP_S - sinceLeap + 0.2f) + quick) else (quick + 0.35f * (whole - hits)) * (if (tired) 0.3f else if (ahead > WAITS) 0.5f else if (ahead > WAITS * 0.6f) 0.85f else 1f)
        x += min(pace, 60f) * dt
        val g = hills.ground(x).let { if (it == NOWHERE) hills.bed(x) else it }
        val want = g + (if (tired) LOW else kind.high + kind.sway * sin(time * 1.7f)) + if (safe) 5f * sin(3.1416f * sinceLeap / LEAP_S) else if (kind.sway == 0f) 0.9f * abs(sin(time * 5f)) else 0f
        y += (want - y) * min(1f, dt * 9f)
        next -= dt
        if (next <= 0f && !safe && !tired && ahead > 9f) { next = (kind.every + random.nextFloat()) * (0.7f + 0.3f * hits / whole); throws(kind.throws[turn++ % kind.throws.size], x - 3f) }
    }

    fun hit() { hits--; sinceHit = 0f; sinceLeap = 0f }
}
