package io.github.realmrlogan.snackhorizon.play

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// All the tuning. Distances are in stage units: a person in the town is 1.5 tall and a road is 6 wide.
const val STAGE_S = 90f
const val SHOWDOWN_S = 120f
private const val GRAVITY = 26f
private const val BASE_SPEED = 7f
private const val SPEED_PER_RADIUS = 1.1f
private const val STEER_EASE = 12f        // per second: how quickly the hole follows the thumb
private const val SWIRL = 5f              // radians per second round the hole while falling
private const val BIGGER = 1.12f          // how much bigger a hole must be to swallow another
private const val OUT_S = 3f
private const val SAFE_S = 2.5f           // nobody can swallow a hole that has just come back
private const val HOLE_MASS = 10
private const val FLEE_SPEED = 3.4f       // well under any hole's
private const val FLEE_FROM = 3.5f        // how near a hole has to come
private const val DASH_SPEED = 6f
private const val DASH_S = 0.7f           // a wound-up toy runs this long,
private const val REST_S = 1.5f           // then waits this long for its spring
private const val RAIN_EVERY_S = 9f
private const val RAIN_AMOUNT = 16
private const val RAIN_SPREAD = 6f
private const val RAIN_HEIGHT = 15f
private const val TURN = 0.028f           // radians per second, for stages that turn
const val WAVE_EVERY_S = 5f
const val WAVE_S = 0.9f                   // how long a wave takes to spread
const val WAVE_REACH = 10f
private const val WAVE_PUSH = 13f
private const val MAGNET_REACH = 2.6f     // in hole radii
private const val MAGNET_PULL = 9f
private const val BOOST_SPEED = 1.5f
private const val COLLAPSE_S = 2.4f
private const val COLLAPSE_RADIUS = 150f  // covers the whole view

/** Hole radius at each size, and the mass needed to reach it. A thing of size n fits a hole of size n or more. */
val RADII = floatArrayOf(1.0f, 1.5f, 2.2f, 3.1f, 4.2f, 5.4f)
val NEEDED = intArrayOf(0, 12, 45, 120, 260, 480)

/** Mass at which the player has outgrown the stage. */
const val OUTGROWN = 700

/** Size 1..6 for a mass. */
fun sizeFor(mass: Int): Int {
    var i = 1
    while (i < NEEDED.size && mass >= NEEDED[i]) i++
    return i
}

/** JOURNEY has rivals and a clock; DRIFT has neither; SHOWDOWN is one stage for the most mass; DEMO plays itself behind the menu. */
enum class Mode { JOURNEY, DRIFT, SHOWDOWN, DEMO }

/** READY: the clock waits for the first drag. COLLAPSING: the outgrown stage is falling in; then OUTGROWN. */
enum class Phase { READY, PLAYING, COLLAPSING, OUTGROWN, TIME_UP }

class Hole internal constructor(val name: String, val color: Int, internal val bot: Bot?) {
    var x = 0f
    var z = 0f
    internal var vx = 0f
    internal var vz = 0f
    var mass = 0; internal set
    var size = 1; internal set
    var radius = RADII[0]; internal set // eases towards the radius of [size]
    var out = 0f; internal set          // seconds until it comes back; 0 = in play
    var safe = 0f; internal set
    var sinceGrowth = 9f; internal set

    var sinceBite = 9f; internal set

    val inPlay get() = out <= 0f
    fun fits(kind: Kind) = kind.size <= size
    fun canSwallow(o: Hole) = o !== this && inPlay && o.inPlay && o.safe <= 0f && RADII[size - 1] > RADII[o.size - 1] * BIGGER

    /** 0..1 of the way to the next size, or out of the stage. */
    val progress: Float get() {
        val from = NEEDED[size - 1]
        val to = if (size < NEEDED.size) NEEDED[size] else OUTGROWN
        return ((mass - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    }
}

/** A "+5" floating up where the player swallowed something. Recycled. */
class Pop { var x = 0f; var z = 0f; var amount = 0; var age = POP_S }
const val POP_S = 0.8f
private const val POP_JOIN_S = 0.12f // things swallowed this close together share one number

const val PLAYER_COLOR = 0xFFB347
private val RIVALS = arrayOf("Pip" to 0x4FA8FF, "Dot" to 0xFF6FB0, "Moss" to 0x5BE08A, "Plum" to 0xB48CFF)

/**
 * One stage from tiny to outgrown: pure simulation, no Android types, no allocations while stepping.
 * [help] is extra time on the clock for a player who keeps running out of it. On [autopilot] the player's hole steers itself: behind the menu, and in balance tests.
 */
class Round(
    val stage: Stage, val mode: Mode, private val rnd: Random = Random.Default,
    private val autopilot: Boolean = mode == Mode.DEMO, private val help: Float = 0f,
) {
    val things = buildStage(stage, rnd)
    val player = Hole("You", PLAYER_COLOR, if (autopilot) Bot(rnd, 0.8f) else null)
    val holes: List<Hole> = buildList {
        add(player)
        if (mode != Mode.DRIFT) RIVALS.take(if (stage == Stage.TOWN) 3 else 4).forEachIndexed { i, (name, color) ->
            add(Hole(name, color, Bot(rnd, 0.55f + 0.05f * i + 0.02f * stage.level))) // slowcoaches first; later stages are harder
        }
    }
    val pops = Array(10) { Pop() }
    private var nextPop = 0

    var phase = if (autopilot) Phase.PLAYING else Phase.READY; private set
    var left = if (mode == Mode.SHOWDOWN) SHOWDOWN_S else STAGE_S + help; private set
    val timed get() = mode == Mode.JOURNEY || mode == Mode.SHOWDOWN

    val pickups = Pickups(rnd, Power.entries.filter { it != Power.CLOCK || mode == Mode.JOURNEY })
    var magnet = 0f; private set // seconds left
    var boost = 0f; private set
    var lastPower: Power? = null; private set
    var sincePower = 9f; private set
    var powersTaken = 0; private set
    var dustFound = 0; private set
    var wave = 0f; private set // seconds since the last wave went out, for things that push
    var sinceRain = 9f; private set
    private var nextRain = RAIN_EVERY_S
    private val solid = things.filter { it.kind.size >= 3 } // what running things can't run through
    private val pushers = things.filter { it.kind.pushes }
    var swallowed = 0; private set       // things the player has swallowed here
    var rivalsSwallowed = 0; private set
    var tasted = 0; private set          // the kinds the player has bitten here, as bits by [Kind.spot]
    var stuck = 0f; private set          // seconds the player has been over something too big
    private var collapse = 0f

    private var steerX = 0f
    private var steerZ = 0f

    init { holes.forEachIndexed { i, h -> h.x = STARTS[i].first * PITCH; h.z = STARTS[i].second * PITCH } }

    /** 1 = the most mass. */
    val place get() = 1 + holes.count { it.mass > player.mass }

    /** The stars earned here, once the stage is outgrown. */
    val stars: Int get() {
        if (phase != Phase.COLLAPSING && phase != Phase.OUTGROWN) return 0
        if (mode == Mode.DRIFT) return Star.OUTGREW
        return Star.OUTGREW or (if (left - help >= QUICK_S) Star.QUICK else 0) or (if (rivalsSwallowed > 0) Star.BIG_BITE else 0)
    }

    /** 0..1 of the way out of the stage. */
    val wayOut get() = (player.mass / OUTGROWN.toFloat()).coerceAtMost(1f)

    /** A hole that could swallow the player is close. */
    val danger get() = holes.any { it.canSwallow(player) && hypot(it.x - player.x, it.z - player.z) < it.radius + 9f }

    /** Where the thumb points: each part -1..1, +z towards the viewer. */
    fun steer(x: Float, z: Float) {
        val m = maxOf(1f, hypot(x, z))
        steerX = x / m; steerZ = z / m
        if (phase == Phase.READY && (x != 0f || z != 0f)) phase = Phase.PLAYING
    }

    fun step(dt: Float) {
        for (at in pops.indices) { val p = pops[at]; if (p.age < POP_S) p.age += dt }
        sincePower += dt
        sinceRain += dt
        for (at in things.indices) { val t = things[at]; if (t.state == State.STANDING) t.travel(dt) }
        if (stage.turns) turn(dt)
        when (phase) {
            Phase.PLAYING -> play(dt)
            Phase.COLLAPSING -> collapse(dt)
            else -> {}
        }
        for (at in things.indices) { val t = things[at]; if (t.state == State.LANDING) land(t, dt) }
        for (at in things.indices) { val t = things[at]; if (t.state == State.FALLING) fall(t, dt) } // carries on after the bell
    }

    /** The whole stage circles its middle, all at one rate, so nothing ever bumps. */
    private fun turn(dt: Float) {
        val c = cos(TURN * dt); val s = sin(TURN * dt)
        for (at in things.indices) { val t = things[at]
            if (t.state != State.STANDING) continue
            val x = t.x * c + t.z * s
            t.z = t.z * c - t.x * s
            t.x = x
            t.yaw += TURN * dt
        }
    }

    private fun play(dt: Float) {
        magnet = maxOf(0f, magnet - dt)
        boost = maxOf(0f, boost - dt)
        if (mode != Mode.DEMO) pickups.step(player, dt)?.let(::take)
        if (pushers.isNotEmpty()) push(dt)
        if (stage.rains) rain(dt)
        for (at in holes.indices) { val h = holes[at]; move(h, dt) }
        for (at in holes.indices) { val h = holes[at]; for (to in holes.indices) { val o = holes[to]; if (h.canSwallow(o) && hypot(h.x - o.x, h.z - o.z) < h.radius * 0.85f) swallow(h, o) } }
        blocked = false
        for (at in things.indices) { val t = things[at]; if (t.state != State.STANDING) continue
            if (t.kind.moves == Moves.FLEES) flee(t, dt)
            if (t.kind.moves == Moves.DASHES) dash(t, dt)
            stand(t, dt)
        }
        stuck = if (blocked) stuck + dt else 0f
        if (mode == Mode.DEMO) return
        if (mode != Mode.SHOWDOWN && player.mass >= OUTGROWN) { phase = Phase.COLLAPSING; return }
        if (timed) {
            left = maxOf(0f, left - dt)
            if (left == 0f) phase = Phase.TIME_UP
        }
    }

    internal fun take(p: Power) {
        lastPower = p
        sincePower = 0f
        powersTaken++
        when (p) {
            Power.BOOST -> boost = p.seconds
            Power.MAGNET -> magnet = p.seconds
            Power.CLOCK -> left += CLOCK_S
            Power.STARDUST -> dustFound += DUST_PER_PICKUP
        }
    }

    /** Every few seconds each pusher sends out a wave, which shoves holes too small to swallow it. */
    private fun push(dt: Float) {
        wave += dt
        if (wave >= WAVE_EVERY_S) wave = 0f
        if (wave > WAVE_S) return
        val front = WAVE_REACH * wave / WAVE_S
        for (from in pushers.indices) for (at in holes.indices) {
            val t = pushers[from]; val h = holes[at]
            if (t.state != State.STANDING || !h.inPlay || h.fits(t.kind)) continue
            val dx = h.x - t.x; val dz = h.z - t.z
            val d = hypot(dx, dz)
            if (d > front || d < 0.1f) continue
            val shove = WAVE_PUSH * (1 - d / WAVE_REACH) * dt
            h.x += dx / d * shove; h.z += dz / d * shove
        }
    }

    /** Runs from the nearest hole that could swallow it, unless something solid is in the way. */
    private fun flee(t: Thing, dt: Float) {
        var from: Hole? = null
        var near = FLEE_FROM
        for (at in holes.indices) { val h = holes[at]
            if (!h.inPlay || !h.fits(t.kind)) continue
            val gap = hypot(h.x - t.x, h.z - t.z) - h.radius
            if (gap < near) { near = gap; from = h }
        }
        if (from == null) return
        val d = hypot(t.x - from.x, t.z - from.z).coerceAtLeast(0.1f)
        val x = t.x + (t.x - from.x) / d * FLEE_SPEED * dt
        val z = t.z + (t.z - from.z) / d * FLEE_SPEED * dt
        t.yaw = atan2(t.x - from.x, t.z - from.z)
        if (clear(t, x, z)) { t.x = x; t.z = z }
    }

    private fun clear(t: Thing, x: Float, z: Float): Boolean {
        if (outside(x) || outside(z)) return false
        for (o in solid) if (o !== t && o.state == State.STANDING && hypot(o.x - x, o.z - z) < o.kind.radius + t.kind.radius) return false
        return true
    }

    /** Runs straight ahead in short bursts, and turns to face somewhere new while it rests. */
    private fun dash(t: Thing, dt: Float) {
        t.wound -= dt
        if (t.wound <= -REST_S) {
            t.wound = DASH_S * (0.6f + 0.8f * rnd.nextFloat())
            return
        }
        if (t.wound <= 0f) {
            t.yaw += t.turn * dt / REST_S
            return
        }
        val x = t.x + sin(t.yaw) * DASH_SPEED * dt
        val z = t.z + cos(t.yaw) * DASH_SPEED * dt
        if (clear(t, x, z)) { t.x = x; t.z = z } else t.wound = 0f
        if (t.wound <= dt) t.turn = (rnd.nextFloat() * 2 - 1) * 2.6f
    }

    /** Every few seconds some of the small things already swallowed come down again, together, near the player. */
    private fun rain(dt: Float) {
        nextRain -= dt
        if (nextRain > 0f || !player.inPlay) return
        nextRain = RAIN_EVERY_S
        val edge = MAP_HALF - RAIN_SPREAD - 2f
        val angle = rnd.nextFloat() * 6.2832f
        val away = 10f + player.radius
        val x = (player.x + cos(angle) * away).coerceIn(-edge, edge)
        val z = (player.z + sin(angle) * away).coerceIn(-edge, edge)
        var fallen = 0
        val from = rnd.nextInt(things.size) // so it isn't the same ones every time
        for (i in things.indices) {
            val t = things[(from + i) % things.size]
            if (t.state != State.GONE || t.kind.size > 2) continue
            val tx = x + (rnd.nextFloat() * 2 - 1) * RAIN_SPREAD
            val tz = z + (rnd.nextFloat() * 2 - 1) * RAIN_SPREAD
            if (!clear(t, tx, tz)) continue
            if (things.any { it.state != State.GONE && it !== t && hypot(it.x - tx, it.z - tz) < it.kind.radius + t.kind.radius }) continue
            t.drop(tx, tz, RAIN_HEIGHT + rnd.nextFloat() * 8f)
            if (++fallen == RAIN_AMOUNT) break
        }
        if (fallen > 0) sinceRain = 0f
    }

    private fun land(t: Thing, dt: Float) {
        t.fallSpeed += GRAVITY * dt
        t.y -= t.fallSpeed * dt
        if (t.y <= 0f) { t.y = 0f; t.fallSpeed = 0f; t.state = State.STANDING }
    }
    private var blocked = false

    /** The big zoom out, first half: the hole swells until it has taken the whole view, and everything drops in. */
    private fun collapse(dt: Float) {
        collapse += dt
        player.sinceGrowth += dt
        val k = (collapse / COLLAPSE_S).coerceAtMost(1f)
        player.radius = RADII.last() + (COLLAPSE_RADIUS - RADII.last()) * k * k * k
        for (at in holes.indices) { val o = holes[at]; if (o !== player && o.inPlay && hypot(o.x - player.x, o.z - player.z) < player.radius) o.out = OUT_S }
        for (at in things.indices) { val t = things[at]
            if (t.state != State.STANDING) continue
            t.wobble += (1f - t.wobble) * minOf(1f, 6f * dt)
            if (hypot(t.x - player.x, t.z - player.z) < player.radius) { drop(t, player); swallowed++ }
        }
        if (k == 1f) phase = Phase.OUTGROWN
    }

    private fun move(h: Hole, dt: Float) {
        h.sinceGrowth += dt
        h.sinceBite += dt
        h.safe -= dt
        h.radius += (RADII[h.size - 1] - h.radius) * minOf(1f, 7f * dt)
        if (!h.inPlay) {
            h.out -= dt
            if (h.inPlay) comeBack(h)
            return
        }
        var wantX = steerX
        var wantZ = steerZ
        val bot = h.bot
        if (bot != null) { bot.think(h, this, dt); wantX = bot.x; wantZ = bot.z }
        val speed = (BASE_SPEED + SPEED_PER_RADIUS * RADII[h.size - 1]) * if (h === player && boost > 0f) BOOST_SPEED else 1f
        val k = minOf(1f, STEER_EASE * dt)
        h.vx += (wantX * speed - h.vx) * k
        h.vz += (wantZ * speed - h.vz) * k
        h.x = (h.x + h.vx * dt).coerceIn(-MAP_HALF, MAP_HALF)
        h.z = (h.z + h.vz * dt).coerceIn(-MAP_HALF, MAP_HALF)
    }

    /** A standing thing drops into the biggest hole it is over, leans over an edge, or shakes if it can't fit. */
    private fun stand(t: Thing, dt: Float) {
        val r = t.kind.radius
        var into: Hole? = null
        var lean = 0f
        var shake = 0f
        for (at in holes.indices) { val h = holes[at]
            if (!h.inPlay) continue
            val dx = h.x - t.x
            val dz = h.z - t.z
            val d2 = dx * dx + dz * dz
            if (magnet > 0f && h === player && h.fits(t.kind)) {
                val pull = h.radius * MAGNET_REACH + r
                if (d2 < pull * pull && d2 > 0.01f) {
                    val d = sqrt(d2)
                    t.leaveLoop()
                    t.x += dx / d * MAGNET_PULL * dt; t.z += dz / d * MAGNET_PULL * dt
                }
            }
            val reach = h.radius + r
            if (d2 > reach * reach) continue
            val d = sqrt(d2)
            if (!h.fits(t.kind)) { if (d < h.radius + r * 0.4f) { shake = 1f; if (h === player) blocked = true }; continue }
            if (d < h.radius - r * 0.25f) {
                if (into == null || h.radius > into.radius) into = h
            } else if (d > 0f) {
                lean = 0.3f * (1 - (d - (h.radius - r * 0.25f)) / (r * 1.25f))
                t.leanX = dx / d; t.leanZ = dz / d
            }
        }
        t.wobble += (shake - t.wobble) * minOf(1f, 8f * dt)
        t.lean += (lean - t.lean) * minOf(1f, 14f * dt)
        if (into != null) {
            drop(t, into)
            gain(into, t.kind.mass, t.x, t.z)
            if (into === player) { swallowed++; tasted = tasted or (1 shl t.kind.spot) }
        }
    }

    private fun drop(t: Thing, h: Hole) {
        t.state = State.FALLING
        t.into = h
        t.wobble = 0f
        t.offX = t.x - h.x; t.offZ = t.z - h.z
    }

    /** Inside a hole, a thing travels with it, so it can't get stuck half way however fast the hole moves. */
    private fun fall(t: Thing, dt: Float) {
        val h = t.into!!
        t.fallSpeed += GRAVITY * dt
        t.y -= t.fallSpeed * dt
        val angle = SWIRL * dt
        val c = cos(angle); val s = sin(angle)
        val x = t.offX * c - t.offZ * s
        t.offZ = t.offX * s + t.offZ * c
        t.offX = x
        t.yaw -= angle
        val d = hypot(t.offX, t.offZ)
        val room = maxOf(0f, h.radius - t.kind.radius)
        if (d > room) { // slide clear of the edge
            val k = 1 - (1 - room / d) * minOf(1f, 12f * dt)
            t.offX *= k; t.offZ *= k
        }
        if (d > 0.05f) { t.leanX = -t.offX / d; t.leanZ = -t.offZ / d }
        // Tips as far as the hole's width allows, so tall things don't cut through the ground.
        val most = minOf(1.1f, atan2(room * 1.2f + 0.15f, t.kind.height * 0.5f))
        t.lean += (most - t.lean) * minOf(1f, 7f * dt)
        t.x = h.x + t.offX; t.z = h.z + t.offZ
        if (t.y < -(DARK_DEPTH + t.kind.height * 1.5f)) { t.state = State.GONE; t.into = null }
    }

    private fun swallow(h: Hole, o: Hole) {
        gain(h, HOLE_MASS + o.mass / 5, o.x, o.z)
        if (h === player) rivalsSwallowed++
        o.mass -= o.mass / 5
        o.size = sizeFor(o.mass)
        o.out = OUT_S
        o.vx = 0f; o.vz = 0f
    }

    /** Back at the crossroads furthest from everyone else. */
    private fun comeBack(h: Hole) {
        var best = -1f
        for (i in 1 until BLOCKS) for (j in 1 until BLOCKS) {
            val x = (i - BLOCKS / 2f) * PITCH
            val z = (j - BLOCKS / 2f) * PITCH
            var near = Float.MAX_VALUE
            for (at in holes.indices) { val o = holes[at]; if (o !== h && o.inPlay) near = minOf(near, hypot(o.x - x, o.z - z)) }
            if (near > best) { best = near; h.x = x; h.z = z }
        }
        h.out = 0f
        h.safe = SAFE_S
        h.radius = 0.1f // grows back into view
    }

    private fun gain(h: Hole, amount: Int, x: Float, z: Float) {
        // A rival ahead of the player grows at half speed, so one bad start never decides a stage.
        h.mass += if (h !== player && mode != Mode.DEMO && h.size > player.size) (amount + 1) / 2 else amount
        h.sinceBite = 0f
        val size = sizeFor(h.mass)
        if (size > h.size) { h.size = size; h.sinceGrowth = 0f }
        if (h !== player || mode == Mode.DEMO) return
        val last = pops[(nextPop + pops.size - 1) % pops.size]
        if (last.age < POP_JOIN_S) { last.amount += amount; return }
        val p = pops[nextPop]
        nextPop = (nextPop + 1) % pops.size
        p.x = x; p.z = z; p.amount = amount; p.age = 0f
    }
}

/** How far down a falling thing has faded to black. */
const val DARK_DEPTH = 9f

/** Steers a computer-controlled hole: run from bigger holes, chase smaller ones, otherwise go for the best thing nearby. */
internal class Bot(private val rnd: Random, private val pace: Float) {
    var x = 0f; private set
    var z = 0f; private set
    private var wait = 0f
    private var prey: Thing? = null
    private var stray = 0f

    fun think(me: Hole, round: Round, dt: Float) {
        wait -= dt
        val gone = prey?.let { it.state != State.STANDING } ?: true
        if (wait <= 0f || gone) {
            wait = 0.35f + rnd.nextFloat() * 0.4f
            stray = (rnd.nextFloat() - 0.5f) * 0.5f // never quite straight, so rivals don't look like machines
            choose(me, round)
        }
        var dx: Float
        var dz: Float
        val scary = nearest(me, round) { it.canSwallow(me) }
        val snack = nearest(me, round) { me.canSwallow(it) }
        if (scary != null && gap(me, scary) < scary.radius + 6f) {
            dx = me.x - scary.x; dz = me.z - scary.z
            // Slide along an edge of the map instead of running into it.
            if (outside(me.x) && dx * me.x > 0) { dx = 0f; if (dz == 0f) dz = -me.z }
            if (outside(me.z) && dz * me.z > 0) { dz = 0f; if (dx == 0f) dx = -me.x }
        } else if (snack != null && gap(me, snack) < me.radius + 6f) {
            dx = snack.x - me.x; dz = snack.z - me.z
        } else {
            val p = prey ?: return
            dx = p.x - me.x; dz = p.z - me.z
        }
        val angle = atan2(dz, dx) + stray * minOf(1f, hypot(dx, dz) / 8f)
        x = cos(angle) * pace
        z = sin(angle) * pace
    }

    private fun choose(me: Hole, round: Round) {
        var best = 0f
        prey = null
        for (at in round.things.indices) {
            val t = round.things[at]
            if (t.state != State.STANDING || !me.fits(t.kind)) continue
            val worth = t.kind.mass / (hypot(t.x - me.x, t.z - me.z) + 2.5f) * (0.7f + 0.6f * rnd.nextFloat())
            if (worth > best) { best = worth; prey = t }
        }
    }

    private fun gap(a: Hole, b: Hole) = hypot(a.x - b.x, a.z - b.z)

    private inline fun nearest(me: Hole, round: Round, ok: (Hole) -> Boolean): Hole? {
        var best: Hole? = null
        for (at in round.holes.indices) { val h = round.holes[at]; if (ok(h) && (best == null || gap(me, h) < gap(me, best))) best = h }
        return best
    }
}
