package io.github.realmrlogan.skidderwink.play

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

const val FASTEST = 21f
const val BRAKES = 21f                // how quickly a car slows down when nobody holds
const val GRIP = 27f                  // speed x speed / radius that a car can take
const val MILK_GRIP = 0.5f            // of that, on spilt milk
private const val PUSH = 17f
private const val GRAVITY = 24f
private const val SLOPE = 11f         // less than gravity, so that bridges and loops are felt but don't stop anybody
private const val SKID = 3.0f         // how quickly too much speed turns into sliding
private const val CATCH = 2.6f        // and how quickly that ends
private const val EDGE = 0.72f        // of the grip: from here on a bend winds up a zip
private const val LEAST_ZIP = 0.3f    // seconds near the edge
const val ZIP_MORE = 1.24f    // how much faster a zip goes
private const val LONGEST_ZIP = 1.2f
const val JUMP_SPEED = 9.5f          // slower than this falls into the gap
private const val LOOP_SPEED = 5.5f   // slower than this comes down from a loop
private const val OFF_S = 1.25f       // from leaving the slot until it's back in
private const val SAFE_S = 1.2f       // blinking after that

enum class Happening { GO, TICK, ZIP, FLY, CRASH, BACK, JUMP, LAND, LOOP, LAP, LAST_LAP, FINISH, WIN, SWAP, SPLASH }

/** A car in its slot, or in the air after it left it. [lane] is where it started: a swap takes it to the other side. */
class Car(val track: Track, val number: Int, private val home: Int) {
    var lane = home; private set
    /** Along the middle of the road, from the end of the first bend. */
    var s = track.line - 1.3f; private set
    /** From the starting line, with every lap. */
    var gone = -1.3f; private set
    var speed = 0f; private set
    /** From 0 to 1, when it flies off. */
    var slip = 0f; private set
    /** How much of its grip the car is using. */
    var load = 0f; private set
    /** How far its tail hangs out, in radians: more than 0 swings to the right. */
    var tail = 0f; private set
    /** Seconds near the edge, waiting for the end of the bend. */
    var wound = 0f; private set
    var zip = 0f; private set
    /** Seconds since it left the slot, or less than 0 while it's in it. */
    var off = -1f; private set
    var safe = 0f; private set
    /** How often it has flown off. */
    var falls = 0; private set
    /** Makes it easier for whoever keeps flying off. */
    var help = 1f
    var holding = false
    val ready get() = off < 0f
    var lap = 0; private set
    /** The time at the line after the last lap, or less than 0. */
    var done = -1f
    var lapFrom = 0f
    var bestLap = 0f

    // Where it is while it's off, and how it turns there.
    var x = 0f; private set
    var y = 0f; private set
    var z = 0f; private set
    var yaw = 0f; private set
    var roll = 0f; private set
    private var vx = 0f; private var vy = 0f; private var vz = 0f
    private var spin = 0f; private var tumble = 0f
    private var backAt = 0f

    val laps get() = track.plan.laps

    fun step(dt: Float, race: Race) {
        safe = maxOf(0f, safe - dt)
        if (off >= 0f) return fly(dt, race)
        val t = track; val i = t.index(s)
        zip = maxOf(0f, zip - dt)
        val most = if (zip > 0f) FASTEST * ZIP_MORE else FASTEST
        if (t.solid[i]) {
            if (holding) { if (speed < most) speed = min(most, speed + (PUSH * (1.15f - 0.9f * speed / most) + if (zip > 0f) 14f else 0f) * dt) else speed = maxOf(most, speed - 12f * dt) }
            else speed = maxOf(0f, speed - BRAKES * dt)
            speed = maxOf(0f, speed - SLOPE * t.aheadY[i] * dt)
            if (holding && speed < 2f) speed = 2f // never stuck on a ramp
        }
        val b = t.laneBend(i, lane)
        val milk = b != 0f && t.milky(s)
        load = speed * speed * abs(b) / (GRIP * help * if (milk) MILK_GRIP else 1f)
        slip = if (load > 1f) slip + (load - 1f) * SKID * dt else maxOf(0f, slip - CATCH * dt)
        val lean = -sign(b) * min(1f, load) * 0.34f - sign(b) * slip * 0.75f
        tail += (lean - tail) * min(1f, 11f * dt)
        if (b != 0f) { if (load > EDGE) wound = min(LONGEST_ZIP, wound + dt) else wound = maxOf(0f, wound - 0.8f * dt) }
        else if (wound > 0f) { if (wound > LEAST_ZIP) { zip = maxOf(zip, 0.35f + wound * 0.7f); race.tell(Happening.ZIP, this) }; wound = 0f }
        if (slip >= 1f) return leave(race, Happening.FLY)

        val was = s
        val along = speed * dt / (1f - t.bend[i] * t.side(lane))
        s += along; gone += along
        for (k in t.spots.indices) {
            val p = t.spots[k]
            when (p.thing) {
                Thing.SWAP -> if (was < p.to && s >= p.to) lane = t.lanes - 1 - lane else if (was < p.from && s >= p.from) race.tell(Happening.SWAP, this)
                Thing.JUMP -> {
                    if (was < p.lip && s >= p.lip) { if (speed < JUMP_SPEED) { backAt = p.to; return leave(race, Happening.CRASH, 0.3f) }; race.tell(Happening.JUMP, this) }
                    if (was < p.land && s >= p.land) race.tell(Happening.LAND, this)
                }
                Thing.LOOP -> {
                    if (was < p.from + 4.5f && s >= p.from + 4.5f) race.tell(Happening.LOOP, this)
                    if (s > p.from && s < p.to && t.upY[t.index(s)] < 0.2f && speed < LOOP_SPEED) { backAt = p.to; return leave(race, Happening.CRASH, 0.2f) }
                }
                Thing.PAW, Thing.TRAIN -> if (safe <= 0f && s > p.mid - 1.1f && s < p.mid + 0.6f && race.shut(p, race.time)) { backAt = p.to + 1f; return leave(race, Happening.CRASH, -0.5f) }
                Thing.MILK -> if (was < p.from && s >= p.from) race.tell(Happening.SPLASH, this)
            }
        }
        if (s >= t.whole) s -= t.whole
        val now = (gone / t.whole).toInt()
        if (gone >= 0f && now > lap) { lap = now; race.lapped(this) }
    }

    /** Out of the slot, keeping [keep] of its speed. */
    private fun leave(race: Race, how: Happening, keep: Float = 0.75f) {
        val i = track.index(s); val d = track.offset(lane, s); val t = track
        x = t.x[i] + t.rightX[i] * d; y = t.y[i] + t.rightY[i] * d + 0.05f; z = t.z[i] + t.rightZ[i] * d
        val out = -sign(t.bend[i]) * 3.5f
        vx = t.aheadX[i] * speed * keep + t.rightX[i] * out + t.upX[i] * 2f
        vy = if (t.upY[i] > 0.5f) 8f else -1f
        vz = t.aheadZ[i] * speed * keep + t.rightZ[i] * out + t.upZ[i] * 2f
        spin = (if (tail < 0f) -1 else 1) * (6f + 3f * slip); tumble = if (how == Happening.FLY) 7f else 10f
        yaw = 0f; roll = 0f
        off = 0f; falls++
        if (how == Happening.FLY) backAt = s
        slip = 0f; wound = 0f; zip = 0f; load = 0f; speed = 0f
        race.tell(how, this)
    }

    private fun fly(dt: Float, race: Race) {
        off += dt
        vy -= GRAVITY * dt
        x += vx * dt; y += vy * dt; z += vz * dt
        yaw += spin * dt; roll += tumble * dt
        if (y < 0f && vy < 0f) { y = 0f; vy = if (vy < -4f) -vy * 0.36f else 0f; vx *= 0.6f; vz *= 0.6f; spin *= 0.55f; tumble = if (vy == 0f) 0f else tumble * 0.5f; if (vy == 0f) roll = 0f }
        if (off < OFF_S) return
        off = -1f; safe = SAFE_S; tail = 0f
        var on = backAt - s; if (on < -track.whole / 2) on += track.whole
        for (w in track.swaps) if (s < w.to && s + on >= w.to) lane = track.lanes - 1 - lane
        s = track.wrap(s + on); gone += on
        race.tell(Happening.BACK, this)
    }

    /** How fast it would have to go to use up its grip here. For the tests and the rivals. */
    fun limit(ahead: Float): Float = track.limits[lane][track.index(s + ahead)]

    companion object { fun top(r: Float) = sqrt(GRIP * r) }
}
