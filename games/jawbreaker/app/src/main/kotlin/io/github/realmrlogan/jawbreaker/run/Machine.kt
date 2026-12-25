package io.github.realmrlogan.jawbreaker.run

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class Kind(val isPlayers: Boolean = false) {
    BREAKER(true), HOPPER(true), DIGGER(true), SHUNTER(true), COMET(true), GOLIATH(true), MAMMOTH(true), VOLT(true),
    NIPPER, RAM, HAULER, MAGNET, TORCH, BUFFER, SAPPER, LEAPER, DRONE, PLOUGH, ZAPPER;

    /** Trundles along in front of the player instead of hunting from behind. */
    val leads get() = this == HAULER || this == SAPPER || this == PLOUGH
}

/** What a machine is made of. Metres and seconds; every machine has mass 1. */
data class Spec(
    val topSpeed: Float,
    val pull: Float,            // engine acceleration
    val armour: Float,
    val bite: Float,            // damage of one bite
    val biteEvery: Float,       // seconds between bites
    val boost: Float = 0f,      // extra acceleration while boosting
    val boostSeconds: Float = 1f, // how long a full tank lasts
    val wheelBase: Float = 2f,
    val wheelR: Float = 0.5f,
    val jawX: Float = 2.1f,     // tip of the jaw
    val tailX: Float = -1.7f,
    val roofY: Float = -1.1f,
    val airSpin: Float = 18f,   // how fast the pedals tip it in the air
    val bolts: Int = 0,         // dropped when eaten
    val grip: Float = 1f,
    val heat: Float = 1f,       // share of the harm that molten metal and fire do to it
    val boostBite: Float = 1.6f, // how much harder it bites while boosting
    val flipBoost: Float = 0.5f, // share of a tank that a flip refills
    val shove: Float = 0f,      // speed its bite throws the prey forward with
    val boostRefill: Float = 1f, // how fast an empty tank fills by itself
    val scoop: Float = 2.6f,    // how near a bolt has to be
    val repair: Float = 8f,     // armour that a meal gives back
    val mealBoost: Float = 0.2f, // share of a tank that a meal refills
    val spikes: Float = 0f,     // armour that a hunter loses by biting it
    val padding: Float = 0f,    // share of the harm that crashes and hazards don't do
    val size: Float = 1f,       // a giant is drawn this much bigger
    // What parts found on a scrap run and keepsakes of a rebuild add.
    val bossBite: Float = 1f,   // how much harder it bites a boss
    val thunder: Float = 0f,    // damage that every meal does to the hunters nearby
    val frenzy: Float = 0f,     // seconds of double bite after a meal
    val flipFix: Float = 0f,    // share of its armour that a flip or a loop mends
    val longer: Float = 1f,     // how much longer canisters work
    val rich: Float = 1f,       // how many more bolts everything pays
    val charges: Int = 0,       // more goes with the gadget
    val spare: Int = 0,         // times it gets up again with half its armour
    val roof: Float = 1f,       // share of the usual harm that landing on its roof does
) {
    /** How far the axles are below its middle. */
    val axle = AXLE_Y * size

    /** The same machine grown to [size]. Its armour and bite are set apart. */
    fun grown(size: Float) = copy(size = size, wheelBase = wheelBase * size, wheelR = wheelR * size, jawX = jawX * size, tailX = tailX * size, roofY = roofY * size)
}

fun specOf(kind: Kind) = when (kind) {
    Kind.BREAKER -> Spec(topSpeed = 13f, pull = 11f, armour = 100f, bite = 18f, biteEvery = 0.45f, boost = 13f, boostSeconds = 2f)
    Kind.HOPPER -> Spec(topSpeed = 14.5f, pull = 14f, armour = 75f, bite = 15f, biteEvery = 0.38f, boost = 15f, boostSeconds = 2f,
        wheelBase = 1.9f, wheelR = 0.58f, jawX = 1.8f, tailX = -1.5f, roofY = -1.1f, airSpin = 26f, flipBoost = 1f)
    Kind.DIGGER -> Spec(topSpeed = 12f, pull = 17f, armour = 120f, bite = 23f, biteEvery = 0.5f, boost = 12f, boostSeconds = 2f,
        wheelBase = 2.1f, wheelR = 0.5f, jawX = 2.2f, tailX = -1.7f, roofY = -1.3f, airSpin = 14f, grip = 2f, heat = 0.35f)
    Kind.SHUNTER -> Spec(topSpeed = 14f, pull = 10f, armour = 140f, bite = 18f, biteEvery = 0.45f, boost = 17f, boostSeconds = 2.2f,
        wheelBase = 2.5f, wheelR = 0.5f, jawX = 2.4f, tailX = -2.1f, roofY = -1.4f, airSpin = 13f, boostBite = 2.4f)
    Kind.COMET -> Spec(topSpeed = 15f, pull = 12f, armour = 80f, bite = 17f, biteEvery = 0.42f, boost = 20f, boostSeconds = 1.6f,
        wheelBase = 2.1f, wheelR = 0.46f, jawX = 2.1f, tailX = -1.8f, roofY = -1f, airSpin = 20f, boostRefill = 3.5f)
    Kind.GOLIATH -> Spec(topSpeed = 12.5f, pull = 12f, armour = 165f, bite = 34f, biteEvery = 0.6f, boost = 12f, boostSeconds = 1.8f,
        wheelBase = 2.7f, wheelR = 0.66f, jawX = 2.7f, tailX = -2.2f, roofY = -1.5f, airSpin = 12f)
    Kind.MAMMOTH -> Spec(topSpeed = 13f, pull = 16f, armour = 150f, bite = 24f, biteEvery = 0.5f, boost = 14f, boostSeconds = 2.2f,
        wheelBase = 2.6f, wheelR = 0.62f, jawX = 2.6f, tailX = -2f, roofY = -1.5f, airSpin = 14f, grip = 4f, spikes = 18f)
    Kind.VOLT -> Spec(topSpeed = 15.5f, pull = 14f, armour = 105f, bite = 21f, biteEvery = 0.4f, boost = 19f, boostSeconds = 1.8f,
        wheelBase = 2.2f, wheelR = 0.5f, jawX = 2.1f, tailX = -1.8f, roofY = -1.1f, airSpin = 21f, mealBoost = 0.6f, boostRefill = 2f)
    Kind.NIPPER -> Spec(topSpeed = 15f, pull = 13f, armour = 34f, bite = 10f, biteEvery = 1f,
        wheelBase = 1.5f, wheelR = 0.42f, jawX = 1.6f, tailX = -1.2f, roofY = -0.8f, bolts = 6)
    Kind.RAM -> Spec(topSpeed = 14f, pull = 10f, armour = 80f, bite = 18f, biteEvery = 1.2f,
        wheelBase = 2.3f, wheelR = 0.6f, jawX = 2.4f, tailX = -2f, roofY = -1.3f, bolts = 14)
    Kind.HAULER -> Spec(topSpeed = 8f, pull = 8f, armour = 110f, bite = 14f, biteEvery = 1.2f,
        wheelBase = 3.2f, wheelR = 0.6f, jawX = 2.6f, tailX = -2.8f, roofY = -1.7f, bolts = 22)
    Kind.MAGNET -> Spec(topSpeed = 14f, pull = 11f, armour = 55f, bite = 9f, biteEvery = 1.2f,
        wheelBase = 2f, wheelR = 0.5f, jawX = 1.9f, tailX = -1.7f, roofY = -1.6f, bolts = 16)
    Kind.TORCH -> Spec(topSpeed = 14f, pull = 11f, armour = 60f, bite = 9f, biteEvery = 1.2f,
        wheelBase = 2f, wheelR = 0.5f, jawX = 1.9f, tailX = -1.7f, roofY = -1.4f, bolts = 20, heat = 0f)
    Kind.BUFFER -> Spec(topSpeed = 15f, pull = 13f, armour = 90f, bite = 8f, biteEvery = 1.8f,
        wheelBase = 2.2f, wheelR = 0.55f, jawX = 2.1f, tailX = -1.9f, roofY = -1.2f, bolts = 20, shove = 8f)
    Kind.SAPPER -> Spec(topSpeed = 9f, pull = 9f, armour = 80f, bite = 10f, biteEvery = 1.2f,
        wheelBase = 2.4f, wheelR = 0.5f, jawX = 2.1f, tailX = -2f, roofY = -1.4f, bolts = 28)
    Kind.LEAPER -> Spec(topSpeed = 15f, pull = 13f, armour = 55f, bite = 13f, biteEvery = 1.2f,
        wheelBase = 1.7f, wheelR = 0.55f, jawX = 1.8f, tailX = -1.4f, roofY = -1f, bolts = 20)
    Kind.DRONE -> Spec(topSpeed = 18f, pull = 14f, armour = 45f, bite = 11f, biteEvery = 1.3f,
        wheelBase = 1.4f, wheelR = 0.3f, jawX = 1.5f, tailX = -1.2f, roofY = -0.8f, bolts = 24)
    Kind.PLOUGH -> Spec(topSpeed = 8.5f, pull = 9f, armour = 70f, bite = 14f, biteEvery = 1.2f,
        wheelBase = 2.8f, wheelR = 0.58f, jawX = 2.4f, tailX = -2.2f, roofY = -1.5f, bolts = 32, grip = 3f)
    Kind.ZAPPER -> Spec(topSpeed = 14.5f, pull = 12f, armour = 60f, bite = 9f, biteEvery = 1.3f,
        wheelBase = 1.9f, wheelR = 0.5f, jawX = 1.9f, tailX = -1.6f, roofY = -1.4f, bolts = 28)
}

private const val GRAVITY = 16f
private const val SPRING = 57f
private const val DAMPING = 7f
private const val MAX_SQUASH = 0.35f
private const val GRIP = 1.6f
private const val OIL_GRIP = 0.2f
private const val ICE_GRIP = 0.12f
private const val CHILLED = 0.55f       // share of its engine that a chilled machine has left
private const val BRAKE = 18f
private const val INERTIA = 1.3f
private const val HULL_SPRING = 160f
private const val HULL_DAMPING = 11f
private const val FULL_FLIP = 5f       // radians: a flip counts a little before a whole turn, as the slopes differ
private const val SELF_RIGHT_AFTER = 1f  // seconds on the roof, or jammed on its tail or nose
private const val AIR_EASE_S = 0.15f    // tipping builds up over this long, so gas held over a crest doesn't flip the machine
private const val LEVEL_PULL = 14f     // how firmly a machine levels itself in the air with no pedal down
private const val LEVEL_DAMP = 6f
const val AXLE_Y = 0.55f
private const val LOOP_SPEED = 9.5f
private const val LOOP_PACE = 12.5f
private const val RIDE_SQUASH = 0.14f    // how far the springs are pressed in while going round

/** One machine: a rigid body on two sprung wheels. Pure simulation, no allocations while stepping. */
class Machine(val kind: Kind, val spec: Spec, var x: Float, track: Track) {
    var y = track.groundY(x) - spec.wheelR - spec.axle + 0.1f
    var vx = 0f
    var vy = 0f
    var angle = 0f // radians, clockwise; negative is nose up
    var spin = 0f
    var armour = spec.armour
    var biteWait = 0f
    /** Seconds the jaw has been on its prey; enemies must hold on for a moment before they bite. */
    var aim = 0f
    /** 1 just after a bite, fading to 0: the view snaps the jaw shut by it. */
    var snap = 0f
    var jawOpen = 0f
    var hurt = 0f
    /** A magnet dragging on the player right now. */
    var pulling = false
    /** A torch about to blow flame, and one that is. */
    var lighting = false
    var firing = false
    /** The upper road it is driving on. */
    var deck: Deck? = null; private set
    /** Seconds until a leaper or a drone does its trick again. */
    var trickWait = 1.2f
    /** Seconds until a pour, a blast or a train can hurt it again. */
    var spared = 0f
    /** Seconds until a sapper drops its next charge. */
    var loadWait = 1.5f
    /** The last saw that cut it, as each cuts only once. */
    var sawn: Shot? = null
    /** Seconds until it has thawed: an icicle hit it. */
    var chill = 0f
    var wheelTurn = 0f; private set
    val squash = FloatArray(2) // rear, front
    var airborne = false; private set
    var flips = 0; private set
    /** How often it has come down on its roof. */
    var crashes = 0; private set
    private var crashed = false
    private var turned = 0f
    private var airTime = 0f
    private var onRoof = 0f
    private var steady = 0f // no tipping just after being set upright, or held gas would throw it straight back over

    val alive get() = armour > 0f
    val speed get() = sqrt(vx * vx + vy * vy)

    /** World position of a point given in the machine's own metres. */
    fun worldX(lx: Float, ly: Float) = x + lx * cos(angle) - ly * sin(angle)
    fun worldY(lx: Float, ly: Float) = y + lx * sin(angle) + ly * cos(angle)

    // What probe() found.
    private var floor = 0f
    private var floorSlope = 0f

    /**
     * Finds what holds up a point of this machine at [px] whose lowest part is at [bottom]. The road that its middle is on counts
     * even when it is pressed deep into it; any other one only when it is plainly underneath, so nobody catches on a road overhead.
     */
    private fun probe(track: Track, px: Float, bottom: Float) {
        floor = track.groundY(px); floorSlope = Float.NaN
        for (d in track.decksNear(px)) {
            if (!d.covers(px)) continue
            val at = d.at(px)
            if (at < floor && (d === deck || bottom - 0.35f < at && at > y + 0.3f)) { floor = at; floorSlope = d.slope }
        }
        if (floorSlope.isNaN()) floorSlope = track.slope(px)
    }

    /** The slope of the road that this machine is on or above, [ahead] metres further on. */
    private fun slopeAhead(track: Track, ahead: Float): Float { probe(track, x + ahead, y + spec.wheelR + spec.axle); return floorSlope }

    /** The upper road under its wheels. It stays on one until it runs off the end or comes down on a higher one. */
    private fun findDeck(track: Track) {
        val under = track.deckUnder(x, y + spec.wheelR + spec.axle - 0.35f)
        val on = deck
        deck = if (on != null && on.covers(x) && (under == null || under.at(x) > on.at(x))) on else under
        if (deck != null && deck!!.at(x) > track.groundY(x)) deck = null // the ground has risen over it
    }

    /** Is my jaw inside [other]? */
    fun reaches(other: Machine): Boolean {
        val dx = worldX(spec.jawX, 0f) - other.x
        val dy = worldY(spec.jawX, 0f) - other.y
        val c = cos(other.angle); val s = sin(other.angle)
        val lx = dx * c + dy * s
        val ly = -dx * s + dy * c
        return lx > other.spec.tailX - 0.25f && lx < other.spec.jawX && ly > other.spec.roofY - 0.5f && ly < 1.4f
    }

    /** [throttle] runs from -1 (brake, then reverse) to 1. In the air it tips the nose instead. */
    fun step(dt: Float, throttle: Float, boosting: Boolean, track: Track) {
        loop?.let { ride(dt, throttle, boosting, track, it); return }
        var ax = 0f
        var ay = GRAVITY * track.gravity
        var torque = 0f
        val c = cos(angle); val s = sin(angle)
        var touching = 0
        findDeck(track)
        val engine = if (chill > 0f) CHILLED else 1f

        for (i in 0..1) {
            val lx = if (i == 0) -spec.wheelBase / 2 else spec.wheelBase / 2
            val ox = lx * c - spec.axle * s
            val oy = lx * s + spec.axle * c
            probe(track, x + ox, y + oy + spec.wheelR)
            val slope = floorSlope
            val norm = sqrt(1 + slope * slope)
            val nx = slope / norm; val ny = -1 / norm // out of the ground
            val tx = 1 / norm; val ty = slope / norm  // along it, to the right
            val depth = spec.wheelR - (floor - (y + oy)) / norm
            squash[i] = depth.coerceIn(0f, MAX_SQUASH)
            if (depth <= 0f) continue
            touching++
            if (depth > MAX_SQUASH) { x += nx * (depth - MAX_SQUASH); y += ny * (depth - MAX_SQUASH) }
            val wvx = vx - spin * oy; val wvy = vy + spin * ox
            val push = maxOf(0f, SPRING * minOf(depth, MAX_SQUASH) - DAMPING * (wvx * nx + wvy * ny))
            val patch = if (deck == null) track.patchAt(x + ox) else null
            val along = wvx * tx + wvy * ty - (patch?.speed ?: 0f)
            val drive = when {
                throttle > 0f -> spec.pull * engine * throttle * maxOf(0f, 1 - along / (spec.topSpeed * engine))
                throttle < 0f && along > 0.5f -> BRAKE * throttle
                throttle < 0f -> spec.pull * 0.6f * throttle * maxOf(0f, 1 + along / 5f)
                else -> -0.4f * along
            } / 2
            val hold = GRIP * spec.grip * push * when (patch?.footing) { Footing.OIL -> OIL_GRIP; Footing.ICE -> ICE_GRIP; else -> 1f }
            val grip = drive.coerceIn(-hold, hold)
            val fx = nx * push + tx * grip; val fy = ny * push + ty * grip
            ax += fx; ay += fy
            // Drive acts through a shortened lever, so gas lifts the nose a little without looping on the spot.
            torque += ox * (ny * push) - oy * (nx * push) + (ox * ty - oy * tx) * grip * 0.35f
            wheelTurn += along / spec.wheelR * dt / 2
        }

        val upsideDown = c < 0.25f
        var scraping = false
        for (i in 0 until 4) { // roof and both ends, so a machine never sinks into the ground
            val lx = when (i) { 0 -> spec.tailX * 0.7f; 1 -> spec.jawX * 0.5f; 2 -> spec.tailX; else -> spec.jawX * 0.9f }
            val ly = if (i < 2) spec.roofY else 0f
            val ox = lx * c - ly * s; val oy = lx * s + ly * c
            probe(track, x + ox, y + oy)
            val depth = y + oy - floor
            if (depth <= 0f) continue
            scraping = true
            val hvx = vx - spin * oy; val hvy = vy + spin * ox
            val push = maxOf(0f, HULL_SPRING * minOf(depth, 0.5f) + HULL_DAMPING * hvy)
            val drag = (-2.5f * hvx).coerceIn(-0.4f * push, 0.4f * push)
            ax += drag; ay -= push
            torque += ox * -push - oy * drag
        }

        if (boosting) {
            val room = maxOf(0f, 1 - (vx * c + vy * s) / (spec.topSpeed * 1.7f))
            ax += c * spec.boost * room; ay += s * spec.boost * room
        }

        airborne = touching == 0 && !scraping
        if (airborne) {
            airTime += dt
            if (steady == 0f) {
                if (throttle != 0f) torque -= throttle * spec.airSpin * INERTIA * minOf(1f, airTime / AIR_EASE_S)
                else torque -= ((angle - atan(slopeAhead(track, vx * 0.3f))) * LEVEL_PULL + spin * LEVEL_DAMP) * INERTIA
            }
            turned += spin * dt
            wheelTurn += throttle * 20f * dt
        } else {
            if (touching > 0 && !upsideDown && abs(turned) > FULL_FLIP) flips++
            turned = 0f
            airTime = 0f
        }

        val jammed = scraping && touching < 2 && speed < 1.5f
        onRoof = if (scraping && upsideDown || jammed) onRoof + dt else 0f
        if (scraping && c < -0.2f && !crashed) { crashed = true; crashes++ }
        if (touching == 2 && !upsideDown) crashed = false
        if (onRoof > SELF_RIGHT_AFTER) selfRight(track)

        vx += ax * dt; vy += ay * dt
        spin += torque / INERTIA * dt
        spin -= spin * minOf(1f, (if (airborne) 0.8f else 2.5f) * dt)
        spin = spin.coerceIn(-8f, 8f)
        x += vx * dt; y += vy * dt; angle += spin * dt
        if (angle > PI) angle -= 2 * PI.toFloat() else if (angle < -PI) angle += 2 * PI.toFloat()

        steady = maxOf(0f, steady - dt)
        if (kind.isPlayers) enterLoop(track, dt)
        tick(dt)
    }

    /** Runs the timers that every machine has. */
    private fun tick(dt: Float) {
        chill = maxOf(0f, chill - dt)
        biteWait = maxOf(0f, biteWait - dt)
        spared = maxOf(0f, spared - dt)
        snap = maxOf(0f, snap - dt * 5)
        hurt = maxOf(0f, hurt - dt * 4)
    }

    /** For a machine that flies: only the timers run. */
    fun hover(dt: Float) {
        wheelTurn += 30 * dt
        tick(dt)
    }

    /** The ring it is driving around, how far round it is in radians, and how fast it goes. */
    var loop: Loop? = null; private set
    private var round = 0f
    private var pace = 0f
    /** Rings driven all the way around. */
    var loops = 0; private set

    /** Only a machine that comes along the ground at speed goes round. Any other just drives through the bottom. */
    private fun enterLoop(track: Track, dt: Float) {
        if (airborne || deck != null || vx < LOOP_SPEED) return
        for (i in track.loops.indices) {
            val l = track.loops[i]
            if (x < l.x || x - vx * dt >= l.x) continue
            loop = l; round = 0f; pace = vx
        }
    }

    /** Around the inside of [l]. Gas keeps it moving; a machine that slows down too much near the top falls off. */
    private fun ride(dt: Float, throttle: Float, boosting: Boolean, track: Track, l: Loop) {
        val reach = l.r - spec.wheelR - spec.axle + RIDE_SQUASH
        if (throttle > 0f || boosting) pace += (maxOf(LOOP_PACE, pace * if (boosting) 1.1f else 1f) - pace) * minOf(1f, 3 * dt)
        else pace -= (GRAVITY * track.gravity * sin(round) + if (throttle < 0f) BRAKE * 0.5f else 0f) * dt
        round += pace / reach * dt
        x = l.x + reach * sin(round)
        y = track.groundY(l.x) - l.r + reach * cos(round)
        angle = if (round > PI) 2 * PI.toFloat() - round else -round
        vx = pace * cos(round); vy = -pace * sin(round)
        spin = 0f; airborne = false; squash.fill(RIDE_SQUASH)
        wheelTurn += pace / spec.wheelR * dt
        val done = round >= 2 * PI
        if (done) { loops++; angle = 0f; vx = pace; vy = 0f; x = l.x + 0.1f; y = track.groundY(x) - spec.wheelR - spec.axle + RIDE_SQUASH }
        if (done || pace < 3f) { loop = null; turned = 0f }
        tick(dt)
    }

    private fun selfRight(track: Track) {
        angle = 0f; spin = 0f; onRoof = 0f; turned = 0f; steady = 0.8f
        probe(track, x, y)
        y = floor - spec.wheelR - spec.axle - 0.8f
        vy = -2f
    }
}
