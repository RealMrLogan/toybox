package io.github.realmrlogan.fibbercake.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Cakes and holes are drawn on a square this many units wide. */
const val SIDE = 1000f

/** A cut straight through, from one side of the cake to the other: it goes on past both points. */
class Line(val x0: Float, val y0: Float, val x1: Float, val y1: Float) {
    val length = hypot(x1 - x0, y1 - y0)
    val dx = (x1 - x0) / length; val dy = (y1 - y0) / length
    /** How far the point is beside the line, over 0 on its right. */
    fun side(x: Float, y: Float) = (y - y0) * dx - (x - x0) * dy
    fun along(x: Float, y: Float) = (x - x0) * dx + (y - y0) * dy
    fun moved(x: Float, y: Float) = Line(x0 + x, y0 + y, x1 + x, y1 + y)
}

/**
 * One solid shape without holes, its corners [x], [y] going round clockwise on the screen.
 * [cut] says of each edge, from a corner to the next, whether a knife made it: there the inside of the cake shows.
 */
class Shape(val x: FloatArray, val y: FloatArray, val cut: BooleanArray = BooleanArray(x.size)) {
    val n get() = x.size
    val area: Float; val cx: Float; val cy: Float
    val left = x.min(); val right = x.max(); val top = y.min(); val bottom = y.max()

    init {
        var a = 0.0; var mx = 0.0; var my = 0.0
        for (i in x.indices) { val j = (i + 1) % x.size; val k = x[i].toDouble() * y[j] - x[j].toDouble() * y[i]; a += k; mx += (x[i] + x[j]) * k; my += (y[i] + y[j]) * k }
        area = (a / 2).toFloat(); cx = if (a != 0.0) (mx / (3 * a)).toFloat() else x.average().toFloat(); cy = if (a != 0.0) (my / (3 * a)).toFloat() else y.average().toFloat()
    }

    fun has(px: Float, py: Float): Boolean {
        var inside = false; var j = n - 1
        for (i in 0 until n) { if ((y[i] > py) != (y[j] > py) && px < (x[j] - x[i]) * (py - y[i]) / (y[j] - y[i]) + x[i]) inside = !inside; j = i }
        return inside
    }

    /** How far the point is from the nearest edge. */
    fun gap(px: Float, py: Float): Float {
        var best = Float.MAX_VALUE
        for (i in 0 until n) { val j = (i + 1) % n; best = min(best, toEdge(px, py, x[i], y[i], x[j], y[j])) }
        return best
    }

    /** Turned about its middle, which goes to [toX], [toY]. */
    fun turned(degrees: Float, toX: Float = cx, toY: Float = cy): Shape {
        val c = cos(degrees); val s = sin(degrees); val nx = FloatArray(n); val ny = FloatArray(n)
        for (i in 0 until n) { val a = x[i] - cx; val b = y[i] - cy; nx[i] = toX + a * c - b * s; ny[i] = toY + a * s + b * c }
        return Shape(nx, ny, cut)
    }

    /** How long the edges are that a knife made. */
    val cutLength: Float get() { var l = 0f; for (i in 0 until n) if (cut[i]) { val j = (i + 1) % n; l += hypot(x[j] - x[i], y[j] - y[i]) }; return l }

    /** The two sides of the shape, on the right and on the left of the line. One is empty if the line misses; a line can leave more than two pieces. */
    fun split(l: Line): Pair<List<Shape>, List<Shape>> {
        // A corner exactly on the line belongs to neither side, so it's nudged off.
        val s = FloatArray(n) { val d = l.side(x[it], y[it]); if (abs(d) < .01f) .01f else d }
        if (s.all { it > 0 }) return listOf(this) to emptyList()
        if (s.all { it < 0 }) return emptyList<Shape>() to listOf(this)
        // All corners, with a new one at each crossing.
        val most = n + (0 until n).count { s[it] > 0 != s[(it + 1) % n] > 0 }; val px = FloatArray(most); val py = FloatArray(most); val side = IntArray(most); val by = BooleanArray(most); var m = 0
        for (i in 0 until n) {
            val j = (i + 1) % n
            px[m] = x[i]; py[m] = y[i]; side[m] = if (s[i] > 0) 1 else -1; by[m++] = cut[i]
            if (s[i] > 0 != s[j] > 0) { val t = s[i] / (s[i] - s[j]); px[m] = x[i] + (x[j] - x[i]) * t; py[m] = y[i] + (y[j] - y[i]) * t; by[m++] = cut[i] }
        }
        // Along the line it goes in, out, in, out: each such pair is one stroke through the cake.
        val crossings = side.indices.filter { side[it] == 0 }.sortedBy { l.along(px[it], py[it]) }
        val across = IntArray(px.size) { -1 }
        for (k in 0 until crossings.size - 1 step 2) { across[crossings[k]] = crossings[k + 1]; across[crossings[k + 1]] = crossings[k] }
        val done = BooleanArray(most); val right = ArrayList<Shape>(4); val left = ArrayList<Shape>(4)
        val ox = FloatArray(most * 4 + 2); val oy = FloatArray(most * 4 + 2); val oc = BooleanArray(most * 4 + 2)
        for (start in 0 until most) if (side[start] != 0 && !done[start]) {
            var i = start; var k = 0
            do {
                ox[k] = px[i]; oy[k] = py[i]
                if (side[i] == 0) { oc[k++] = true; i = across[i]; ox[k] = px[i]; oy[k] = py[i] } else done[i] = true
                oc[k++] = by[i]; i = (i + 1) % most
            } while (i != start && k < 4 * most)
            val shape = tidy(ox, oy, oc, k) ?: continue
            (if (side[start] > 0) right else left) += shape
        }
        return right to left
    }

    /** A shape of the first [size] corners, without those that lie on the next one. */
    private fun tidy(x: FloatArray, y: FloatArray, cut: BooleanArray, size: Int): Shape? {
        var k = 0; val x0 = x[0]; val y0 = y[0]
        for (i in 0 until size) { val last = i == size - 1; if (hypot((if (last) x0 else x[i + 1]) - x[i], (if (last) y0 else y[i + 1]) - y[i]) > .05f) { x[k] = x[i]; y[k] = y[i]; cut[k++] = cut[i] } }
        return if (k < 3) null else Shape(x.copyOf(k), y.copyOf(k), cut.copyOf(k)).takeIf { it.area > 1f }
    }

    /** Three corners for each triangle that the shape is made of. */
    val triangles: ShortArray by lazy {
        val left = IntArray(n) { it }; var m = n; val out = ShortArray(n * 3); var k = 0; var stuck = 0; var i = 0
        fun turn(a: Int, b: Int, c: Int) = (x[b] - x[a]) * (y[c] - y[a]) - (x[c] - x[a]) * (y[b] - y[a])
        fun add(a: Int, b: Int, c: Int) { out[k++] = a.toShort(); out[k++] = b.toShort(); out[k++] = c.toShort() }
        while (m > 3 && stuck <= m) {
            val a = left[(i + m - 1) % m]; val b = left[i]; val c = left[(i + 1) % m]; val t = turn(a, b, c); var ear = t > 1e-3f; var q = 0
            while (ear && q < m) { val p = left[q++]; if (p != a && p != b && p != c && turn(a, b, p) >= 0 && turn(b, c, p) >= 0 && turn(c, a, p) >= 0) ear = false }
            if (ear || abs(t) <= 1e-3f) { if (ear) add(a, b, c); left.copyInto(left, i, i + 1, m); m--; stuck = 0; i %= m } else { i = (i + 1) % m; stuck++ }
        }
        if (m >= 3) for (j in 1 until m - 1) add(left[0], left[j], left[j + 1])
        out.copyOf(k)
    }

    companion object {
        /** From "x,y x,y ...". */
        fun read(s: String): Shape { val p = s.trim().split(' ').map { q -> q.split(',').map(String::toFloat) }; val a = Shape(FloatArray(p.size) { p[it][0] }, FloatArray(p.size) { p[it][1] }); return if (a.area >= 0) a else Shape(a.x.reversedArray(), a.y.reversedArray()) }
        fun cos(degrees: Float) = kotlin.math.cos(Math.toRadians(degrees.toDouble())).toFloat()
        fun sin(degrees: Float) = kotlin.math.sin(Math.toRadians(degrees.toDouble())).toFloat()
        fun toEdge(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = bx - ax; val dy = by - ay; val q = dx * dx + dy * dy; val t = if (q == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / q).coerceIn(0f, 1f)
            return hypot(px - ax - dx * t, py - ay - dy * t)
        }
    }
}

/** How a piece lies in a hole at its best: turned by [turn] degrees, its middle [dx], [dy] from the hole's. */
class Fit(val turn: Float, val dx: Float, val dy: Float, /** What lies in the hole, of everything that is in either. 1 is perfect. */ val share: Float, /** How much sticks out, and how much stays empty, both of the hole's size. */ val over: Float, val empty: Float) {
    val tooBig get() = over > empty
}

/** Tries pieces in one hole. Making it takes a moment, trying doesn't. */
class Hole(val shape: Shape) {
    private val cell = max(shape.right - shape.left, shape.bottom - shape.top) / GRID
    private val inside = BooleanArray(GRID * GRID) { shape.has(shape.left + (it % GRID + .5f) * cell, shape.top + (it / GRID + .5f) * cell) }

    fun best(piece: Shape): Fit {
        val room = ROOM.get()!!; val p = room.points; val t = room.tries
        // Points spread evenly over the piece, from its middle.
        val step = sqrt(piece.area / POINTS); var m = 0
        var py = piece.top + step / 2
        while (py < piece.bottom) { var px = piece.left + step / 2; while (px < piece.right && m < p.size) { if (piece.has(px, py)) { p[m++] = px - piece.cx; p[m++] = py - piece.cy }; px += step }; py += step }
        // Every way round, then closer and closer to the best few: each is a turn, a move, and how many points lie in the hole.
        t.fill(-1f)
        for (a in 0 until 360 step 8) {
            val c = count(p, m, a.toFloat(), 0f, 0f).toFloat(); var k = FEW - 1
            if (c <= t[k * 4 + 3]) continue
            while (k > 0 && t[k * 4 - 1] < c) { t[k * 4] = t[k * 4 - 4]; t[k * 4 + 3] = t[k * 4 - 1]; k-- }
            t[k * 4] = a.toFloat(); t[k * 4 + 3] = c
        }
        var best = 0
        for (i in 0 until FEW) {
            val o = i * 4; t[o + 1] = 0f; t[o + 2] = 0f; var turn = 6f; var move = 30f
            while (move > .8f) {
                var better = false
                for (k in 0 until 6) {
                    val a = t[o] + if (k == 0) turn else if (k == 1) -turn else 0f; val x = t[o + 1] + if (k == 2) move else if (k == 3) -move else 0f; val y = t[o + 2] + if (k == 4) move else if (k == 5) -move else 0f
                    val c = count(p, m, a, x, y).toFloat(); if (c > t[o + 3]) { t[o] = a; t[o + 1] = x; t[o + 2] = y; t[o + 3] = c; better = true }
                }
                if (!better) { turn /= 2; move /= 2 }
            }
            if (t[o + 3] > t[best + 3]) best = o
        }
        val common = min(t[best + 3] / (m / 2) * piece.area, min(piece.area, shape.area))
        return Fit((t[best] % 360 + 360) % 360, t[best + 1], t[best + 2], common / (piece.area + shape.area - common), (piece.area - common) / shape.area, (shape.area - common) / shape.area)
    }

    private fun count(p: FloatArray, size: Int, turn: Float, dx: Float, dy: Float): Int {
        val c = Shape.cos(turn); val s = Shape.sin(turn); val ox = shape.cx + dx - shape.left; val oy = shape.cy + dy - shape.top; var n = 0; var i = 0
        while (i < size) {
            val gx = ((ox + p[i] * c - p[i + 1] * s) / cell); val gy = ((oy + p[i] * s + p[i + 1] * c) / cell)
            if (gx >= 0 && gy >= 0 && gx < GRID && gy < GRID && inside[gy.toInt() * GRID + gx.toInt()]) n++
            i += 2
        }
        return n
    }

    /** Where [best] works, so that it makes no garbage: a cake with many pieces tries a lot of them. */
    private class Room { val points = FloatArray(2400); val tries = FloatArray(FEW * 4) }
    private companion object { const val GRID = 96; const val POINTS = 700f; const val FEW = 7; val ROOM: ThreadLocal<Room> = ThreadLocal.withInitial(::Room) }
}
