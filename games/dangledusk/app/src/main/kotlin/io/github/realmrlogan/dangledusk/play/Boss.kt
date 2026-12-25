package io.github.realmrlogan.dangledusk.play

import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** How big a boss is to a sandbag. */
const val BOSS_R = 0.95f
private const val DAZED = 1.5f       // after a hit nothing can hurt it for so long
private const val RELIGHT = 2f       // seconds that a hit gives back to the candle
private const val GUST = 3f            // seconds that a sandbag which hits nothing takes off it
private const val HURRY = 0.6f       // how much faster it gets on the way to its last hit

/** Someone who has the spark and wants to put the lamp out. It goes to and fro along a path until enough sandbags have hit it, or the candle is down. */
class Boss(val kind: BossKind, private val path: FloatArray, val most: Int, val burn: Float) {
    var hp = most; private set
    var x = path[0]; private set
    var y = path[1]; private set
    /** Which way it looks. */
    var way = 1f; private set
    var candle = burn; private set
    var dazed = 0f; private set
    /** Under its parasol, or behind the scenery: sandbags bounce off. */
    var safe = false; private set
    /** 0 when it's out of sight, 1 when it's all there. Only the ones that hide use it. */
    var seen = 1f; private set
    /** A hop or a dash, from 0 to 1, for drawing. */
    var leap = 0f; private set
    var clock = 0f; private set
    private var along = 0f; private var forth = 1; private var window = 0
    private val spans = path.size / 2 - 1
    private val long = (0 until spans).map { span(it) }.sum()
    private fun span(i: Int) = hypot(path[i * 2 + 2] - path[i * 2], path[i * 2 + 3] - path[i * 2 + 1])
    val beaten get() = hp <= 0
    val parasol get() = style == BossKind.JACKAL && dazed <= 0f
    val hides get() = style == BossKind.CUCKOO
    val windows get() = path

    /** A [Boss] of its own that goes on from the same moment. */
    fun copy() = Boss(kind, path, most, burn).also { b -> b.hp = hp; b.x = x; b.y = y; b.way = way; b.candle = candle; b.dazed = dazed; b.safe = safe; b.seen = seen; b.leap = leap; b.clock = clock; b.along = along; b.forth = forth; b.window = window }

    /** The Great Snuffer goes about like the others in turn. */
    private val style get() = if (kind != BossKind.SNUFFER) kind else when { hp * 3 > most * 2 -> BossKind.JACKAL; hp * 3 > most -> BossKind.CUCKOO; else -> BossKind.STOAT }

    fun step(dt: Float) {
        if (beaten) return
        candle -= dt
        if (dazed > 0f) { dazed -= dt; seen = 1f; safe = false; leap = 0f; return }
        val quick = (if (kind == BossKind.SNUFFER) 1.15f else 1f) + HURRY * (most - hp) / most
        val before = (clock * quick).toInt(); clock += dt; safe = false; seen = 1f; leap = 0f
        when (style) {
            // Hops: looks about, then a jump.
            BossKind.MAGPIE -> { val k = clock * quick % 1.3f; if (k > 0.6f) { leap = (k - 0.6f) / 0.7f; go(dt * 2.6f * quick) }; at(sin(leap * PI.toFloat()) * 0.7f) }
            // Lies low, then dashes.
            BossKind.STOAT -> { val k = clock * quick % 2.1f; if (k > 1.35f) { leap = (k - 1.35f) / 0.75f; go(dt * 7f * quick) }; at(0f) }
            // Never stops, up and down on the waves.
            BossKind.ANGLER -> { go(dt * 2.1f * quick); at(sin(clock * 1.9f) * 0.8f) }
            // Walks on under a parasol, and folds it now and then to look at the sky.
            BossKind.JACKAL -> { val k = clock * quick % 4f; safe = k < 2.1f; go(dt * (if (safe) 2f else 1f) * quick); at(0f) }
            // Behind the windows, and out at another one each time.
            BossKind.CUCKOO -> {
                val k = clock * quick % 3f; seen = (minOf(k - 0.7f, 3f - k) / 0.25f).coerceIn(0f, 1f); safe = seen < 0.5f
                if (((clock) * quick / 3f).toInt() != ((clock - dt) * quick / 3f).toInt() || before == 0 && clock <= dt) { window = (window + 2 + (clock * 7).toInt() % 2) % (spans + 1) }
                x = path[window * 2]; y = path[window * 2 + 1]; way = if (x < WIDE / 2) 1f else -1f
            }
            BossKind.SNUFFER -> Unit
        }
    }

    private fun go(d: Float) { along += d * forth; if (along > long) { along = long; forth = -1 } else if (along < 0f) { along = 0f; forth = 1 } }
    private fun at(up: Float) {
        var left = along; var i = 0; while (i < spans - 1 && left > span(i)) { left -= span(i); i++ }
        val k = left / span(i); x = path[i * 2] + (path[i * 2 + 2] - path[i * 2]) * k; y = path[i * 2 + 1] + (path[i * 2 + 3] - path[i * 2 + 1]) * k + up
        way = if ((path[i * 2 + 2] - path[i * 2]) * forth >= 0) 1f else -1f
    }

    /** A sandbag fell past everything, and the wind of it makes the candle burn low. */
    fun gust() { if (!beaten) candle -= GUST }

    /** True if it felt that. */
    fun hit(): Boolean { if (safe || dazed > 0f || beaten) return false; hp--; dazed = DAZED; candle = (candle + RELIGHT).coerceAtMost(burn); clock = 0f; return true }
}
