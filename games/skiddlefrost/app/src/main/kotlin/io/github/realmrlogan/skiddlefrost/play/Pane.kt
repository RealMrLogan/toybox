package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** What a line is made of. Saved by its place in the list, so only add at the end. */
enum class Ink(val title: String) {
    /** Frozen onto the glass: it's part of the window and can't be rubbed out. */
    ICE("Ice"),
    SLIDE("Slide"),
    /** Speeds the sled up, whichever way it goes. */
    ZIP("Zip"),
    /** Throws the sled back, and never hurts. */
    BOUNCE("Bounce"),
}

const val LONGEST = 2f           // no piece of a line is longer
private const val CELL = 3f
private const val HEADS = 4096   // a power of two
private const val LEDGE = 2.4f     // see snap
const val GRAINS = 64f            // points lie on this grid, so that a saved window rides just as it did

fun grain(v: Float) = Math.round(v * GRAINS) / GRAINS

/** All the lines on a window, cut into short straight pieces. Finds the ones near a place quickly, however many there are. */
class Pane(val most: Int) {
    val x0 = FloatArray(most); val y0 = FloatArray(most); val x1 = FloatArray(most); val y1 = FloatArray(most)
    val ink = ByteArray(most); val stroke = IntArray(most)
    var n = 0; private set
    /** Goes up whenever a line comes or goes. */
    var version = 0; private set

    private val head = IntArray(HEADS) { -1 }
    private var next = IntArray(most * 3); private var piece = IntArray(most * 3); private var links = 0
    private val seen = IntArray(most); private var look = 0
    /** What [near] found. */
    val found = IntArray(most); var hits = 0; private set

    fun clear() { n = 0; links = 0; head.fill(-1); version++ }

    /** False when the window is full. */
    fun add(ax: Float, ay: Float, bx: Float, by: Float, kind: Ink, id: Int): Boolean {
        val gx = grain(ax); val gy = grain(ay); val hx = grain(bx); val hy = grain(by); val long = sqrt((hx - gx) * (hx - gx) + (hy - gy) * (hy - gy))
        if (long == 0f) return true
        val parts = max(1, ceil(long / LONGEST).toInt()); if (n + parts > most) return false
        var px = gx; var py = gy
        for (i in 1..parts) { val qx = if (i == parts) hx else grain(gx + (hx - gx) * i / parts); val qy = if (i == parts) hy else grain(gy + (hy - gy) * i / parts); put(px, py, qx, qy, kind.ordinal, id); px = qx; py = qy }
        version++
        return true
    }

    private fun put(ax: Float, ay: Float, bx: Float, by: Float, kind: Int, id: Int) {
        val i = n++; x0[i] = ax; y0[i] = ay; x1[i] = bx; y1[i] = by; ink[i] = kind.toByte(); stroke[i] = id; seen[i] = 0; link(i)
    }

    private fun link(i: Int) {
        for (cy in cell(min(y0[i], y1[i]))..cell(max(y0[i], y1[i]))) for (cx in cell(min(x0[i], x1[i]))..cell(max(x0[i], x1[i]))) {
            if (links == next.size) { next = next.copyOf(links * 2); piece = piece.copyOf(links * 2) }
            val h = slot(cx, cy); piece[links] = i; next[links] = head[h]; head[h] = links++
        }
    }
    private fun cell(v: Float) = floor(v / CELL).toInt()
    private fun slot(cx: Int, cy: Int): Int { val k = cx * 73856093 xor cy * 19349663; return (k xor (k ushr 15)) and HEADS - 1 }

    /** Puts every piece that may touch this box into [found]. */
    fun near(l: Float, t: Float, r: Float, b: Float) {
        hits = 0; look++
        for (cy in cell(t)..cell(b)) for (cx in cell(l)..cell(r)) {
            var k = head[slot(cx, cy)]
            while (k >= 0) {
                val i = piece[k]; k = next[k]
                if (seen[i] == look) continue
                seen[i] = look
                if (max(x0[i], x1[i]) >= l && min(x0[i], x1[i]) <= r && max(y0[i], y1[i]) >= t && min(y0[i], y1[i]) <= b) found[hits++] = i
            }
        }
    }

    /** How far down piece [i] the point nearest to ([x], [y]) is, from 0 to 1. */
    fun along(i: Int, x: Float, y: Float): Float { val dx = x1[i] - x0[i]; val dy = y1[i] - y0[i]; return (((x - x0[i]) * dx + (y - y0[i]) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f) }

    /** Rubs out the pieces within [r] that aren't ice, and returns how long they were together. */
    fun rub(x: Float, y: Float, r: Float): Float {
        near(x - r, y - r, x + r, y + r); var gone = 0f
        for (k in 0 until hits) { val i = found[k]; if (ink[i].toInt() == 0) continue; val t = along(i, x, y); val dx = x0[i] + (x1[i] - x0[i]) * t - x; val dy = y0[i] + (y1[i] - y0[i]) * t - y; if (dx * dx + dy * dy < r * r) { gone += length(i); ink[i] = -1 } }
        if (gone > 0f) sweep()
        return gone
    }

    /** Takes a whole stroke away. */
    fun drop(id: Int): Float { var gone = 0f; for (i in 0 until n) if (stroke[i] == id && ink[i] > 0) { gone += length(i); ink[i] = -1 }; if (gone > 0f) sweep(); return gone }
    /** Takes everything away that a player drew. */
    fun wipe() { for (i in 0 until n) if (ink[i] > 0) ink[i] = -1; sweep() }

    fun length(i: Int): Float { val dx = x1[i] - x0[i]; val dy = y1[i] - y0[i]; return sqrt(dx * dx + dy * dy) }

    private fun sweep() {
        var m = 0
        for (i in 0 until n) if (ink[i] >= 0) { x0[m] = x0[i]; y0[m] = y0[i]; x1[m] = x1[i]; y1[m] = y1[i]; ink[m] = ink[i]; stroke[m] = stroke[i]; m++ }
        n = m; links = 0; head.fill(-1); for (i in 0 until n) link(i); version++
    }

    /** Forgets everything left of [x]: the endless run has gone past it. */
    fun forget(x: Float) { var any = false; for (i in 0 until n) if (max(x0[i], x1[i]) < x) { ink[i] = -1; any = true }; if (any) sweep() }

    /** Where the nearest end of a piece is, or false when none is within [r]. The ends of ice ledges, where most rides begin and end, reach further. Pieces of stroke [not] don't count. */
    fun snap(x: Float, y: Float, r: Float, not: Int, out: FloatArray): Boolean {
        val far = max(r, LEDGE); near(x - far, y - far, x + far, y + far); var best = 1f; var any = false
        for (k in 0 until hits) {
            val i = found[k]; if (stroke[i] == not) continue
            for (e in 0..1) {
                val ex = if (e == 0) x0[i] else x1[i]; val ey = if (e == 0) y0[i] else y1[i]; val reach = if (ledge(i, ex, ey)) far else r
                val d = ((ex - x) * (ex - x) + (ey - y) * (ey - y)) / (reach * reach); if (d < best) { best = d; out[0] = ex; out[1] = ey; any = true }
            }
        }
        return any
    }
    /** Is this the open end of ice that a sled can ride on? Call it only while [found] holds what is near. */
    private fun ledge(i: Int, ex: Float, ey: Float): Boolean {
        if (ink[i].toInt() != Ink.ICE.ordinal || abs(y1[i] - y0[i]) > abs(x1[i] - x0[i]) * 1.2f) return false
        for (k in 0 until hits) { val o = found[k]; if (o != i && ink[o].toInt() == Ink.ICE.ordinal && (x0[o] == ex && y0[o] == ey || x1[o] == ex && y1[o] == ey)) return false }
        return true
    }

    /** Is this very piece there already? */
    fun has(ax: Float, ay: Float, bx: Float, by: Float, kind: Ink): Boolean {
        val gx = grain(ax); val gy = grain(ay); val hx = grain(bx); val hy = grain(by); near(min(gx, hx), min(gy, hy), max(gx, hx), max(gy, hy))
        for (k in 0 until hits) { val i = found[k]; if (ink[i].toInt() == kind.ordinal && x0[i] == gx && y0[i] == gy && x1[i] == hx && y1[i] == hy) return true }
        return false
    }

    /** Moves the end of the stroke that was drawn last to ([tx], [ty]), and bends the last [long] units of it, so that no corner comes of it. */
    fun pull(id: Int, tx: Float, ty: Float, long: Float) {
        var i = n - 1; if (i < 0 || stroke[i] != id || ink[i] <= 0) return
        val dx = tx - x1[i]; val dy = ty - y1[i]; var far = 0f
        while (true) {
            val here = far; far += length(i); val a = 1 - min(1f, here / long); val b = 1 - min(1f, far / long); val whole = i > 0 && stroke[i - 1] == id && ink[i - 1] > 0 && x1[i - 1] == x0[i] && y1[i - 1] == y0[i]
            x1[i] = grain(x1[i] + dx * a * a); y1[i] = grain(y1[i] + dy * a * a); if (whole) { x0[i] = grain(x0[i] + dx * b * b); y0[i] = grain(y0[i] + dy * b * b) }
            if (x0[i] == x1[i] && y0[i] == y1[i]) ink[i] = -1
            if (!whole || far >= long) break
            i--
        }
        sweep()
    }

    /** The piece that already runs along from ([x], [y]) towards ([tx], [ty]), or -1. Pieces of stroke [not] don't count. */
    fun beside(x: Float, y: Float, tx: Float, ty: Float, r: Float, not: Int): Int {
        near(tx - r, ty - r, tx + r, ty + r); val dx = tx - x; val dy = ty - y; val d = sqrt(dx * dx + dy * dy); if (d == 0f) return -1
        for (k in 0 until hits) {
            val i = found[k]; if (stroke[i] == not) continue
            val ex = x1[i] - x0[i]; val ey = y1[i] - y0[i]; if (abs(dx * ex + dy * ey) < 0.85f * d * length(i)) continue
            val t = along(i, tx, ty); val qx = x0[i] + ex * t - tx; val qy = y0[i] + ey * t - ty; if (qx * qx + qy * qy < r * r) return i
        }
        return -1
    }
    /** Makes every piece that runs along the line from ([x], [y]) to ([tx], [ty]), within [r] of it, of something else. */
    fun change(x: Float, y: Float, tx: Float, ty: Float, r: Float, kind: Ink) {
        near(min(x, tx) - r, min(y, ty) - r, max(x, tx) + r, max(y, ty) + r); val dx = tx - x; val dy = ty - y; val d = dx * dx + dy * dy; if (d == 0f) return
        for (k in 0 until hits) {
            val i = found[k]; if (ink[i] <= 0 || ink[i].toInt() == kind.ordinal || abs(dx * (x1[i] - x0[i]) + dy * (y1[i] - y0[i])) < 0.85f * sqrt(d) * length(i)) continue
            val mx = (x0[i] + x1[i]) / 2 - x; val my = (y0[i] + y1[i]) / 2 - y; val t = ((mx * dx + my * dy) / d).coerceIn(0f, 1f); if ((mx - dx * t) * (mx - dx * t) + (my - dy * t) * (my - dy * t) < r * r) { ink[i] = kind.ordinal.toByte(); version++ }
        }
    }

    /** A copy of what's drawn, to go back to. */
    class Copy(internal val x0: FloatArray, internal val y0: FloatArray, internal val x1: FloatArray, internal val y1: FloatArray, internal val ink: ByteArray, internal val stroke: IntArray)
    fun copy() = Copy(x0.copyOf(n), y0.copyOf(n), x1.copyOf(n), y1.copyOf(n), ink.copyOf(n), stroke.copyOf(n))
    fun back(c: Copy) { clear(); for (i in c.x0.indices) put(c.x0[i], c.y0[i], c.x1[i], c.y1[i], c.ink[i].toInt(), c.stroke[i]) }

    /** How much of it was drawn by the player. */
    fun drawn(): Float { var s = 0f; for (i in 0 until n) if (ink[i] > 0) s += length(i); return s }
}

/** A smooth line through points given as x, y, x, y: a Catmull-Rom curve in pieces of about [step]. */
fun curve(p: FloatArray, step: Float = 0.5f): FloatArray {
    val m = p.size / 2; if (m < 2) return p
    val out = ArrayList<Float>(); out += p[0]; out += p[1]
    for (i in 0 until m - 1) {
        val a = max(0, i - 1); val d = min(m - 1, i + 2); val x1 = p[i * 2]; val y1 = p[i * 2 + 1]; val x2 = p[i * 2 + 2]; val y2 = p[i * 2 + 3]
        val parts = max(1, (max(abs(x2 - x1), abs(y2 - y1)) / step).toInt())
        for (k in 1..parts) { val t = k / parts.toFloat(); out += bend(p[a * 2], x1, x2, p[d * 2], t); out += bend(p[a * 2 + 1], y1, y2, p[d * 2 + 1], t) }
    }
    return out.toFloatArray()
}
private fun bend(a: Float, b: Float, c: Float, d: Float, t: Float) = 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)
