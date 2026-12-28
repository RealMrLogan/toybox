package io.github.realmrlogan.skidderwink.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// Everything is measured in car widths: a car is about 1 wide and 1.9 long. x goes right, y up, and z towards the player.
const val LANE = 1.25f              // from one slot to the next
const val BORDER = 0.35f            // beside the outermost lanes
const val STEP = 0.25f              // between two samples of the road
private const val RAMP = 7f         // on to a bridge, and off it
private const val BRIDGE = 2.7f     // how high one is
private const val LOOP_R = 2.7f
private const val LOOP_LEAD = 4.5f  // for the road to get out of its own way before a loop, and back after
private const val SWAP = 5f
private const val LIP = 1.1f        // the top of a jump's ramp
private const val JUMP_UP = 3.2f; private const val JUMP_GAP = 3.4f; private const val JUMP_DOWN = 3f
private const val LINE = 6.5f       // from the end of the first bend to the start

/** What a piece of the road can be, apart from straight or round. */
enum class Thing { SWAP, JUMP, LOOP, MILK, PAW, TRAIN }

/** A [thing] on the road between [from] and [to]. [mid] is where a paw or a train crosses. */
class Spot(val thing: Thing, val from: Float, val to: Float) {
    val mid = (from + to) / 2
    /** For [Thing.JUMP]: where the road stops, and starts again. */
    val lip = from + JUMP_UP
    val land = lip + JUMP_GAP
    /** For [Thing.TRAIN]: how far along its rails this crossing is. */
    var along = 0f
    /** So that two paws don't come down together. */
    var beat = 0f
}

/**
 * How a road runs. [corners] are "x z r" with a semicolon between: straight lines, rounded off with radius r.
 * [things] are letters with the number of an edge, and how far along it: "X2:0.3" is a swap on the edge from corner 2 to 3.
 * M is milk, and has the number of a corner. [rails] is where the train crosses: "x7" for along z at x = 7, or "z-3".
 */
class Plan(val name: String, val lanes: Int, val laps: Int, val corners: String, val things: String = "", val rails: String = "")

/**
 * The road as samples every [STEP], all the way round. Each has a place, the ways ahead and up, and how sharply it bends:
 * one over the radius, more than 0 to the right. Bridges are worked out from where the road crosses itself.
 */
class Track(val plan: Plan) {
    val lanes = plan.lanes
    val wide = lanes * LANE + 2 * BORDER
    val size: Int
    val x: FloatArray; val y: FloatArray; val z: FloatArray
    val aheadX: FloatArray; val aheadY: FloatArray; val aheadZ: FloatArray
    val upX: FloatArray; val upY: FloatArray; val upZ: FloatArray
    val rightX: FloatArray; val rightY: FloatArray; val rightZ: FloatArray
    val bend: FloatArray
    /** Whether there is a road, or only air between two ramps. */
    val solid: BooleanArray
    val whole: Float
    val spots: List<Spot>
    val swaps: List<Spot>
    /** Where the road goes over itself. */
    val bridges: List<Float>
    /** Where the race starts and every lap ends. */
    val line = LINE
    /** The train's rails: across x or z, and where. Null without a train. */
    val railsAcrossX: Boolean?
    val railsAt: Float

    /** Whatever is wrong with the plan. Checked by the tests. */
    val faults = ArrayList<String>()

    private class Point(val x: Float, val z: Float, val r: Float)
    /** An edge between two bends, or a bend. A [loop] makes an edge longer. */
    private class Run(val edge: Int, val x: Float, val z: Float, val dx: Float, val dz: Float, val long: Float, val r: Float, val turn: Float, val loop: Float)

    init {
        val q = plan.corners.split(';').map { c -> c.trim().split(' ').map { it.toFloat() }.let { Point(it[0], it[1], it[2]) } }
        val wants = plan.things.split(' ').filter { it.isNotEmpty() }.map { w ->
            val at = w.drop(1).split(':')
            Triple("XJLMP".indexOf(w[0]).let { listOf(Thing.SWAP, Thing.JUMP, Thing.LOOP, Thing.MILK, Thing.PAW)[it] }, at[0].toInt(), at.getOrNull(1)?.toFloat() ?: 0.5f)
        }
        val runs = runs(q, wants.filter { it.first == Thing.LOOP }.associate { it.second to it.third })
        val starts = FloatArray(runs.size + 1)
        for (i in runs.indices) starts[i + 1] = starts[i] + runs[i].long + if (runs[i].loop >= 0f) (2 * PI * LOOP_R).toFloat() else 0f
        size = ceil(starts.last() / STEP).toInt()
        whole = starts.last()
        x = FloatArray(size); y = FloatArray(size); z = FloatArray(size)
        aheadX = FloatArray(size); aheadY = FloatArray(size); aheadZ = FloatArray(size)
        upX = FloatArray(size); upY = FloatArray(size) { 1f }; upZ = FloatArray(size)
        rightX = FloatArray(size); rightY = FloatArray(size); rightZ = FloatArray(size)
        bend = FloatArray(size)
        solid = BooleanArray(size) { true }

        var at = 0
        for (i in 0 until size) {
            val s = i * whole / size
            while (s >= starts[at + 1]) at++
            place(i, runs[at], s - starts[at])
        }

        val found = ArrayList<Spot>()
        for ((thing, k, f) in wants) {
            val run = runs.indexOfFirst { it.edge == k && (it.r > 0f) == (thing == Thing.MILK) }
            val from = starts[run]; val long = runs[run].long
            val mid = from + long * f
            found += when (thing) {
                Thing.MILK -> Spot(thing, from - 0.6f, from + long + 0.6f)
                Thing.LOOP -> Spot(thing, mid - LOOP_LEAD, mid + LOOP_LEAD + (2 * PI * LOOP_R).toFloat())
                Thing.SWAP -> Spot(thing, mid - SWAP / 2, mid + SWAP / 2)
                Thing.JUMP -> (JUMP_UP + JUMP_GAP + JUMP_DOWN).let { Spot(thing, mid - it / 2, mid + it / 2) }
                else -> Spot(thing, mid - 1.2f, mid + 1.2f)
            }
            found.last().beat = found.size * 1.7f
            if (thing != Thing.MILK && (found.last().from < from - 0.1f || found.last().to > starts[run + 1] + 0.1f)) faults += "$thing on edge $k is too long for it"
        }
        for (j in found) if (j.thing == Thing.JUMP) for (i in 0 until size) {
            val s = i * whole / size
            if (s < j.from || s > j.to) continue
            y[i] = when {
                s < j.lip -> LIP * ((s - j.from) / JUMP_UP).let { it * it }
                s < j.land -> { val t = (s - j.lip) / JUMP_GAP; solid[i] = false; LIP + 2.0f * t * (1 - t) }
                else -> LIP * ((j.to - s) / JUMP_DOWN).let { it * it * (3 - 2 * it) }
            }
        }
        bridges = bridges()
        val flat = wide / 2 + 0.8f
        // Two bridges with no room to come down in between are one long one.
        for (a in bridges) for (b in bridges) if (a != b && (b - a + whole) % whole < 2 * (flat + RAMP) + 1f) for (i in 0 until size) if ((i * whole / size - a + whole) % whole < (b - a + whole) % whole) y[i] = BRIDGE
        for (b in bridges) {
            for (i in 0 until size) {
                val d = apart(i * whole / size, b)
                if (d < flat + RAMP) y[i] = maxOf(y[i], BRIDGE * ease(1 - (d - flat) / RAMP))
            }
            for (f in found) if (f.thing != Thing.MILK && f.from - 0.2f < b + flat + RAMP && f.to + 0.2f > b - flat - RAMP) faults += "${f.thing} is on the bridge at $b"
        }
        railsAcrossX = plan.rails.firstOrNull()?.let { it == 'x' }
        railsAt = if (railsAcrossX == null) 0f else plan.rails.drop(1).toFloat()
        if (railsAcrossX != null) crossings(found)
        frames()
        found.sortBy { it.from }
        spots = found
        swaps = found.filter { it.thing == Thing.SWAP }
        for (i in 1 until spots.size) if (spots[i].from < spots[i - 1].to + 0.3f) faults += "${spots[i - 1].thing} and ${spots[i].thing} overlap at ${spots[i].from}"
        for (f in spots) if (f.thing != Thing.MILK && f.from < line + 1f) faults += "${f.thing} is on the start"
    }

    private fun runs(q: List<Point>, loops: Map<Int, Float>): List<Run> {
        val n = q.size
        val out = ArrayList<Run>()
        fun way(i: Int): FloatArray { val a = q[i % n]; val b = q[(i + 1) % n]; val l = hypot(b.x - a.x, b.z - a.z); return floatArrayOf((b.x - a.x) / l, (b.z - a.z) / l, l) }
        fun turn(i: Int): Float { val a = way(i + n - 1); val b = way(i); return sign(a[0] * b[1] - a[1] * b[0]) * acos((a[0] * b[0] + a[1] * b[1]).coerceIn(-1f, 1f)) }
        fun cut(i: Int) = q[i % n].r * tan(abs(turn(i % n)) / 2)
        for (i in 0 until n) {
            val w = way(i)
            val free = w[2] - cut(i) - cut(i + 1)
            if (free < 0f) faults += "edge $i is too short"
            out += Run(i, q[i].x + w[0] * cut(i), q[i].z + w[1] * cut(i), w[0], w[1], free, 0f, 0f, loops[i] ?: -1f)
            val j = (i + 1) % n
            val t = turn(j)
            out += Run(j, q[j].x - w[0] * cut(j), q[j].z - w[1] * cut(j), w[0], w[1], q[j].r * abs(t), q[j].r, t, -1f)
        }
        return out
    }

    /** Sample [i] is [s] along [run]. */
    private fun place(i: Int, run: Run, s: Float) {
        if (run.r > 0f) {
            val side = sign(run.turn); val a = s / run.r
            // Right of the way ahead (dx, dz) is (-dz, dx).
            x[i] = run.x + run.dx * run.r * sin(a) - run.dz * side * run.r * (1 - cos(a))
            z[i] = run.z + run.dz * run.r * sin(a) + run.dx * side * run.r * (1 - cos(a))
            bend[i] = side / run.r
            return
        }
        var u = s; var aside = 0f
        if (run.loop >= 0f) {
            val p = run.long * run.loop; val round = (2 * PI * LOOP_R).toFloat(); val half = (wide + 0.5f) / 2
            when {
                s < p -> aside = -half * ease((s - p + LOOP_LEAD) / LOOP_LEAD)
                s < p + round -> {
                    val a = (s - p) / LOOP_R
                    aside = half * (2 * ease((s - p) / round) - 1)
                    u = p + LOOP_R * sin(a)
                    y[i] = LOOP_R * (1 - cos(a))
                    upX[i] = -sin(a) * run.dx; upY[i] = cos(a); upZ[i] = -sin(a) * run.dz
                }
                else -> { u = s - round; aside = half * ease(1 - (u - p) / LOOP_LEAD) }
            }
        }
        x[i] = run.x + run.dx * u - run.dz * aside
        z[i] = run.z + run.dz * u + run.dx * aside
    }

    /** The ways ahead, up and to the right, once every sample is in its place. */
    private fun frames() {
        for (i in 0 until size) {
            val a = (i + size - 1) % size; val b = (i + 1) % size
            var ax = x[b] - x[a]; var ay = y[b] - y[a]; var az = z[b] - z[a]
            val l = sqrt(ax * ax + ay * ay + az * az); ax /= l; ay /= l; az /= l
            val ux = upX[i]; val uy = upY[i]; val uz = upZ[i]
            var rx = ay * uz - az * uy; var ry = az * ux - ax * uz; var rz = ax * uy - ay * ux
            val m = sqrt(rx * rx + ry * ry + rz * rz); rx /= m; ry /= m; rz /= m
            aheadX[i] = ax; aheadY[i] = ay; aheadZ[i] = az
            rightX[i] = rx; rightY[i] = ry; rightZ[i] = rz
            upX[i] = ry * az - rz * ay; upY[i] = rz * ax - rx * az; upZ[i] = rx * ay - ry * ax
        }
    }

    /** How far it is from [a] to [b] along the road, whichever way is shorter. */
    fun apart(a: Float, b: Float): Float { val d = abs(a - b) % whole; return min(d, whole - d) }

    /** Finds where the road crosses itself, and picks which pass goes over so that no ramp is where another one goes under. */
    private fun bridges(): List<Float> {
        val meets = ArrayList<FloatArray>()
        val inLoop = BooleanArray(size) { y[it] > 0.01f && solid[it] && upY[it] < 0.999f }
        val near = (wide + 0.25f).let { it * it }
        val step = 2
        val close = ArrayList<FloatArray>()
        for (i in 0 until size step step) for (j in i + 1 until size step 1) {
            if (inLoop[i] || inLoop[j]) continue
            val dx = x[i] - x[j]; val dz = z[i] - z[j]; val d = dx * dx + dz * dz
            if (d >= near) continue
            val a = i * whole / size; val b = j * whole / size
            if (apart(a, b) >= wide * 2f) close += floatArrayOf(d, a, b)
        }
        close.sortBy { it[0] }
        for (c in close) {
            if (meets.any { apart(it[1], c[1]) < wide * 2.8f && apart(it[2], c[2]) < wide * 2.8f || apart(it[1], c[2]) < wide * 2.8f && apart(it[2], c[1]) < wide * 2.8f }) continue
            // The two ends of a loop pass right beside each other, and that's how it should be.
            if (apart(c[1], c[2]) < 2 * PI * LOOP_R + 2 * LOOP_LEAD + 1 && (0 until size).any { inLoop[it] && between(it * whole / size, c[1], c[2]) }) continue
            if (c[0] > 0.6f) faults += "the road runs into itself at ${c[1]} and ${c[2]}, ${sqrt(c[0])} apart"
            meets += c
        }
        val flat = wide / 2 + 0.8f
        for (pick in 0 until (1 shl meets.size)) {
            val over = meets.mapIndexed { k, m -> m[1 + (pick shr k and 1)] }
            val under = meets.mapIndexed { k, m -> m[2 - (pick shr k and 1)] }
            if (over.all { o -> under.all { u -> apart(o, u) > flat + RAMP + wide / 2 } && apart(o, line) > flat + RAMP + 2f }) return over
        }
        faults += "no way to build the ${meets.size} bridges"
        return meets.map { it[2] }
    }

    private fun between(s: Float, a: Float, b: Float): Boolean { val lo = min(a, b); val hi = maxOf(a, b); return if (hi - lo < whole / 2) s in lo..hi else s <= lo || s >= hi }

    /** Every place where the road crosses the rails on the ground gets a [Spot]. Under a bridge the train goes through. */
    private fun crossings(found: ArrayList<Spot>) {
        val p = if (railsAcrossX!!) x else z; val along = if (railsAcrossX) z else x
        for (i in 0 until size) {
            val j = (i + 1) % size
            if ((p[i] - railsAt) * (p[j] - railsAt) > 0f || p[i] == railsAt) continue
            if (y[i] > BRIDGE - 0.1f) continue
            val s = i * whole / size
            if (y[i] > 0.05f) faults += "the train meets a ramp at $s"
            if (abs(p[j] - p[i]) < 0.75f * STEP) faults += "the train crosses at too flat an angle at $s"
            found += Spot(Thing.TRAIN, s - 1.4f, s + 1.4f).also { it.along = along[i] }
        }
        if (found.none { it.thing == Thing.TRAIN }) faults += "no level crossing"
    }

    // ---- Lanes

    /** How far lane [k] is to the right of the middle. */
    fun side(k: Int) = (k - (lanes - 1) / 2f) * LANE

    /** How far from the middle a car is at [s] if it's in lane [k] before any swap there. */
    fun offset(k: Int, s: Float): Float {
        val d = side(k)
        for (i in swaps.indices) { val w = swaps[i]; if (s > w.from && s < w.to) return d * (1 - 2 * ease((s - w.from) / (w.to - w.from))) }
        return d
    }

    fun index(s: Float): Int { var i = (s / whole * size).toInt() % size; if (i < 0) i += size; return i }
    fun wrap(s: Float): Float { val r = s % whole; return if (r < 0) r + whole else r }

    /** One over the radius of lane [k] at sample [i]. */
    fun laneBend(i: Int, k: Int): Float { val b = bend[i]; return if (b == 0f) 0f else b / (1 - b * side(k)) }

    fun milky(s: Float): Boolean { for (i in spots.indices) { val p = spots[i]; if (p.thing == Thing.MILK && s > p.from && s < p.to) return true }; return false }

    /** Whether the slots change sides just here. */
    fun swapping(s: Float): Boolean { for (i in swaps.indices) if (s > swaps[i].from && s < swaps[i].to) return true; return false }

    /** The fastest a car can go at each sample of each lane, and still slow down in time for what comes. */
    val limits: Array<FloatArray> = Array(lanes) { k ->
        val v = FloatArray(size) { i ->
            val b = abs(laneBend(i, k))
            if (b == 0f) FASTEST * ZIP_MORE else min(FASTEST * ZIP_MORE, sqrt((if (milky(i * whole / size)) GRIP * MILK_GRIP else GRIP) / b))
        }
        val ds = whole / size
        for (round in 0..1) for (i in size - 1 downTo 0) v[i] = min(v[i], sqrt(v[(i + 1) % size].let { it * it } + 2 * BRAKES * 0.85f * ds))
        v
    }

    companion object {
        fun ease(t: Float): Float { val c = t.coerceIn(0f, 1f); return c * c * (3 - 2 * c) }
        /** Between samples, for whoever wants it smooth. */
        fun part(s: Float, whole: Float, size: Int): Float { val f = s / whole * size; return f - floor(f) }
    }
}
