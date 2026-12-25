package io.github.realmrlogan.wigglewatt.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** A picture of glass on the ground, dark until someone draws a ring round it. [kind] is which of its district's four. */
class Sign(val x: Float, val y: Float, val r: Float, val kind: Int) {
    var lit = false; var since = 0f
    /** How long a wiggler has to be to reach round it. */
    val needs get() = (2 * PI * (r + 0.7f)).toFloat()
}

/** Throws back whatever runs into it. */
class Bumper(val x: Float, val y: Float) { var hit = 0f; companion object { const val R = 1.35f } }

/** A strip of ground that slides along, and takes heads with it. */
class Belt(val x: Float, val y: Float, val long: Float, val wide: Float, val angle: Float) {
    val dx = cos(angle); val dy = sin(angle)
    fun holds(px: Float, py: Float): Boolean { val u = (px - x) * dx + (py - y) * dy; val v = (py - y) * dx - (px - x) * dy; return abs(u) < long / 2 && abs(v) < wide / 2 }
    companion object { const val SPEED = 3.4f }
}

/** Bars of hot light that turn round a post. */
class Spinner(val x: Float, val y: Float, val arm: Float, val arms: Int, val speed: Float, var angle: Float) {
    fun touches(px: Float, py: Float, r: Float): Boolean {
        val dx = px - x; val dy = py - y; val d = hypot(dx, dy)
        if (d > arm + r) return false
        if (d < HUB + r) return true
        for (i in 0 until arms) {
            val a = angle + i * 2 * PI.toFloat() / arms; val u = dx * cos(a) + dy * sin(a); val v = dy * cos(a) - dx * sin(a)
            if (u > 0 && u < arm && abs(v) < r * 0.6f + 0.18f) return true
        }
        return false
    }
    companion object { const val HUB = 0.55f }
}

/** A line of rails right across, with a train now and then. It rings before it comes. */
class Track(val at: Float, val upright: Boolean, private val half: Float, private val every: Float, private val early: Float) {
    var front = 0f; var way = 1; var warning = false; var running = false
    private var turn = -1
    fun step(time: Float, events: Events) {
        val t = (time + early) % every; val n = ((time + early) / every).toInt()
        val was = warning; warning = t > every - WARN_S || running
        if (warning && !was) events.add(What.WARN, if (upright) at else 0f, if (upright) 0f else at)
        if (n != turn) { if (turn >= 0) { running = true; way = if (n % 2 == 0) 1 else -1; events.add(What.TRAIN, if (upright) at else 0f, if (upright) 0f else at) }; turn = n }
        front = -half - 2 + t * SPEED
        if (front - LONG > half + 2) running = false
    }
    /** Whether the train is at (x, y), or will be in [soon] seconds. */
    fun hits(x: Float, y: Float, r: Float, soon: Float = 0f): Boolean {
        if (!running) return false
        val across = (if (upright) x else y) - at; if (abs(across) > WIDE / 2 + r) return false
        val along = (if (upright) y else x) * way
        return along < front + r + soon * SPEED && along > front - LONG - r
    }
    companion object { const val WARN_S = 2.2f; const val SPEED = 24f; const val LONG = 17f; const val WIDE = 2.4f }
}

/** A paper-light moth that keeps away from noses. Only a ring holds it. */
class Moth(var x: Float, var y: Float) { var heading = 0f; var caught = false; var since = 0f; var flap = 0f }

enum class BulbKind { MAGNET, RUBBER, SURGE }
/** Something to pick up that helps for a while. */
class Bulb { var kind = BulbKind.MAGNET; var x = 0f; var y = 0f; var there = false; var wait = 3f }

/** Sets out what stands about in a round, always the same way for the same round. */
class Plan(level: Level, random: Random) {
    private val taken = ArrayList<FloatArray>()
    private val size = level.size
    val tracks = List(level.count("trains")) { i -> Track(if (i == 2) 0f else size * (if (i == 0) 0.34f else -0.30f), i == 1, size, 13f + 3 * i, 4f * i) }
    val spinners = place(level.count("spinners"), random, 5.2f) { x, y, i -> Spinner(x, y, 4.2f + 0.5f * (i % 3), 2 + i % 2, (if (i % 2 == 0) 1 else -1) * (0.8f + 0.15f * (i % 3)), random.nextFloat() * 6) }
    val bumpers = place(level.count("bumpers"), random, 2.4f) { x, y, _ -> Bumper(x, y) }
    val signs = place(if (level.goal == Goal.SIGNS) level.target else 0, random, 4.6f) { x, y, i -> Sign(x, y, 1.7f + 2.6f * i / (level.target - 1).coerceAtLeast(1) * (0.55f + 0.05f * level.district.ordinal), i % 4) }
    val belts = place(level.count("belts"), random, 4.2f) { x, y, i -> Belt(x, y, 9f + i % 3, 3.6f, (i % 4) * (PI / 2).toFloat() + 0.4f * (i % 2)) }

    private fun <T> place(n: Int, random: Random, room: Float, make: (Float, Float, Int) -> T): List<T> {
        val made = ArrayList<T>()
        var tries = 0; var need = room
        while (made.size < n) {
            if (++tries % 300 == 0) need *= 0.9f
            val a = random.nextFloat() * 2 * PI.toFloat(); val d = kotlin.math.sqrt(random.nextFloat()) * (size - need - 1.5f); val x = cos(a) * d; val y = sin(a) * d
            if (hypot(x, y) < need + 3 || taken.any { hypot(it[0] - x, it[1] - y) < need + it[2] } || tracks.any { abs((if (it.upright) x else y) - it.at) < need + 1 }) continue
            taken += floatArrayOf(x, y, need); made += make(x, y, made.size)
        }
        return made
    }
}
