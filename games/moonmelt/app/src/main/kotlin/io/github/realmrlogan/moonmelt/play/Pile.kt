package io.github.realmrlogan.moonmelt.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val SUBSTEPS = 4
private const val GRIP = 0.35f        // friction, glass on glass
private const val BOUNCE = 0.12f
private const val BOUNCES_FROM = 2.5f // slower than this, glass lands dead, so piles come to rest
private const val FASTEST = 24f
private const val PUSH = 5f           // the most speed that untangling two pieces may give them
private const val ROLL = 1.6f         // how soon a rolling piece slows
private const val GROW_S = 0.16f      // a new piece swells to its size instead of shoving its neighbours
const val TOUCH = 0.03f               // this close counts as touching

/** One round piece of glass. They are made once and used again. */
class Piece {
    var live = false; internal set
    var stuff = Stuff.GLASS; internal set
    var glim = Glim.SPARK; internal set
    var x = 0f; internal set
    var y = 0f; internal set
    var vx = 0f; internal set
    var vy = 0f; internal set
    var turn = 0f; internal set
    var spin = 0f; internal set
    /** Its size right now: smaller than [full] for a moment after it is made. */
    var r = 0f; internal set
    var full = 0f; internal set
    var age = 0f; internal set
    /** Seconds of heat left, after melting together. */
    var hot = 0f; internal set
    /** How many melts in a row, each while the last was still hot, led to this piece. */
    var chain = 0; internal set
    var frosted = false; internal set
    /** It has landed on something. */
    var landed = false; internal set
    /** Seconds it has been over the line. */
    var above = 0f; internal set
    /** Counts pieces up, so that a drawing can tell a new piece from the old one in the same place. */
    var id = 0; internal set
    /** How hard it was last hit, for the drawing to squash by; fades by itself. */
    var knock = 0f; internal set

    internal var px = 0f
    internal var py = 0f
    internal val mass get() = r * r
}

/** The jar and what's in it: round pieces that fall, stack and roll. It knows nothing of the rules; [touched] tells those. */
class Pile(val jar: Jar, val pegs: List<Peg>, private val pull: Float, private val drag: Float) {
    val pieces = Array(MOST) { Piece() }
    /** How far the jar leans, in radians. */
    var lean = 0f
    /** Two pieces touch; called once for every touching pair in each step. */
    var touched: (Piece, Piece) -> Unit = { _, _ -> }
    /** A piece lands or is knocked, at some speed. */
    var knocked: (Piece, Float) -> Unit = { _, _ -> }

    private val left = -jar.mouth
    private var ids = 0

    // Contacts of one substep. b is a piece, or -1 for something fixed that moves along at `drive`.
    private val a = IntArray(CONTACTS); private val b = IntArray(CONTACTS)
    private val nx = FloatArray(CONTACTS); private val ny = FloatArray(CONTACTS)
    private val push = FloatArray(CONTACTS); private val hit = FloatArray(CONTACTS); private val drive = FloatArray(CONTACTS)
    private var contacts = 0
    // Pieces that bumped at any time in a step, by id as well: a fast one may have bounced away again by its end.
    private val bumpA = IntArray(CONTACTS); private val bumpB = IntArray(CONTACTS); private val bumpIdA = IntArray(CONTACTS); private val bumpIdB = IntArray(CONTACTS)
    private var bumps = 0

    val count: Int get() { var n = 0; for (p in pieces) if (p.live) n++; return n }

    fun add(stuff: Stuff, glim: Glim, x: Float, y: Float): Piece? {
        for (p in pieces) if (!p.live) {
            p.live = true; p.stuff = stuff; p.glim = glim; p.x = x; p.y = y; p.vx = 0f; p.vy = 0f; p.spin = 0f; p.turn = 0f
            p.full = when (stuff) { Stuff.GLASS -> glim.r; Stuff.SOOT -> SOOT_R; Stuff.PRISM -> PRISM_R }
            p.r = p.full; p.age = 0f; p.hot = 0f; p.chain = 0; p.frosted = false; p.landed = false; p.above = 0f; p.knock = 0f; p.id = ++ids
            return p
        }
        return null
    }

    fun step(dt: Float) {
        val h = dt / SUBSTEPS
        val gx = pull * sin(lean); val gy = -pull * cos(lean)
        val keep = 1f - drag * h; val roll = 1f - ROLL * h
        for (p in pieces) if (p.live) {
            p.age += dt
            p.knock = max(0f, p.knock - dt * 4f)
            if (p.r < p.full) p.r = min(p.full, p.r + p.full * 0.35f * dt / GROW_S)
        }
        bumps = 0
        repeat(SUBSTEPS) {
            for (p in pieces) if (p.live) {
                p.vx = (p.vx + gx * h) * keep; p.vy = (p.vy + gy * h) * keep
                val v = p.vx * p.vx + p.vy * p.vy
                if (v > FASTEST * FASTEST) { val k = FASTEST / sqrt(v); p.vx *= k; p.vy *= k }
                p.px = p.x; p.py = p.y
                p.x += p.vx * h; p.y += p.vy * h; p.turn += p.spin * h; p.spin *= roll
            }
            contacts = 0
            for (i in pieces.indices) if (pieces[i].live) { pairs(i, h); fixed(i, h) }
            for (p in pieces) if (p.live) { p.vx = (p.x - p.px) / h; p.vy = (p.y - p.py) / h }
            for (c in 0 until contacts) rub(c, h)
        }
        for (k in 0 until bumps) {
            val p = pieces[bumpA[k]]; val q = pieces[bumpB[k]]
            if (p.live && q.live && p.id == bumpIdA[k] && q.id == bumpIdB[k]) { p.landed = true; q.landed = true; touched(p, q) }
        }
        for (i in pieces.indices) { // and those that lie close. The rules may take pieces away, so this comes after the moving
            val p = pieces[i]
            for (j in i + 1 until MOST) {
                if (!p.live) break
                val q = pieces[j]
                if (!q.live) continue
                val dx = q.x - p.x; val dy = q.y - p.y; val s = p.r + q.r + TOUCH
                if (dx * dx + dy * dy < s * s) { p.landed = true; q.landed = true; touched(p, q) }
            }
        }
    }

    private fun pairs(i: Int, h: Float) {
        val p = pieces[i]
        for (j in i + 1 until MOST) {
            val q = pieces[j]
            if (!q.live) continue
            val dx = q.x - p.x; val s = p.r + q.r
            if (dx > s || dx < -s) continue
            val dy = q.y - p.y; val d2 = dx * dx + dy * dy
            if (d2 >= s * s) continue
            val d = sqrt(d2)
            val ux = if (d > 1e-4f) dx / d else 0f; val uy = if (d > 1e-4f) dy / d else 1f
            val closing = (p.vx - q.vx) * ux + (p.vy - q.vy) * uy
            val fix = min(s - d, max(closing, 0f) * h + PUSH * h)
            val k = q.mass / (p.mass + q.mass)
            p.x -= ux * fix * k; p.y -= uy * fix * k
            q.x += ux * fix * (1 - k); q.y += uy * fix * (1 - k)
            if (closing > BOUNCES_FROM && bumps < CONTACTS) { bumpA[bumps] = i; bumpB[bumps] = j; bumpIdA[bumps] = p.id; bumpIdB[bumps] = q.id; bumps++ }
            note(i, j, -ux, -uy, fix * k / h, closing, 0f)
        }
    }

    private fun fixed(i: Int, h: Float) {
        val p = pieces[i]
        val w = jar.walls
        if (p.y < RIM + p.r) {
            var k = 0
            while (k < w.size - 2) {
                val ax = w[k]; val ay = w[k + 1]; val ex = w[k + 2] - ax; val ey = w[k + 3] - ay
                k += 2
                val l2 = ex * ex + ey * ey
                if (l2 < 1e-8f) continue
                val along = ((p.x - ax) * ex + (p.y - ay) * ey) / l2
                if (along < 0f && !jar.points[k / 2 - 1] || along > 1f && !jar.points[k / 2]) continue
                val t = along.coerceIn(0f, 1f)
                val dx = p.x - (ax + ex * t); val dy = p.y - (ay + ey * t)
                val d2 = dx * dx + dy * dy
                if (d2 >= p.r * p.r) continue
                val l = sqrt(l2); val inX = -ey / l; val inY = ex / l // towards the inside
                val side = dx * inX + dy * inY
                val d = sqrt(d2)
                if (side >= 0f && d > 1e-4f) against(i, dx / d, dy / d, p.r - d, h, 0f)
                else if (t > 0f && t < 1f) against(i, inX, inY, p.r + d, h, 0f)
            }
        }
        // Over the rim, unseen walls keep everything above the jar.
        if (p.y > RIM - 0.5f) {
            if (p.x - p.r < left) against(i, 1f, 0f, left - p.x + p.r, h, 0f)
            if (p.x + p.r > -left) against(i, -1f, 0f, p.x + p.r + left, h, 0f)
        }
        for (g in pegs) {
            val dx = p.x - g.x; val dy = p.y - g.y; val s = p.r + g.r; val d2 = dx * dx + dy * dy
            if (d2 < s * s) { val d = sqrt(d2).coerceAtLeast(1e-4f); against(i, dx / d, dy / d, s - d, h, g.spin * TURN * g.r) }
        }
    }

    private fun against(i: Int, ux: Float, uy: Float, deep: Float, h: Float, speed: Float) {
        val p = pieces[i]
        val closing = -(p.vx * ux + p.vy * uy)
        val fix = min(deep, max(closing, 0f) * h + PUSH * h)
        p.x += ux * fix; p.y += uy * fix
        note(i, -1, ux, uy, fix / h, closing, speed)
    }

    /** [ux], [uy] points to piece [i] from what it touches. */
    private fun note(i: Int, j: Int, ux: Float, uy: Float, pushed: Float, closing: Float, speed: Float) {
        if (contacts == CONTACTS) return
        val c = contacts++
        a[c] = i; b[c] = j; nx[c] = ux; ny[c] = uy; push[c] = pushed; hit[c] = closing; drive[c] = speed
        if (closing > 1.6f) {
            val p = pieces[i]
            if (p.knock < 0.05f) { knocked(p, closing); p.knock = min(1f, closing / 14f) }
            if (j >= 0) pieces[j].run { if (knock < 0.05f) knock = min(1f, closing / 14f) }
        }
        if (j < 0) pieces[i].landed = true
    }

    /** Friction and a little bounce, once the pieces are apart. */
    private fun rub(c: Int, h: Float) {
        val p = pieces[a[c]]; val q = if (b[c] >= 0) pieces[b[c]] else null
        val ux = nx[c]; val uy = ny[c]; val tx = -uy; val ty = ux
        var rx = p.vx; var ry = p.vy
        if (q != null) { rx -= q.vx; ry -= q.vy }
        // Speed of p's surface past the other's, where they touch.
        val slip = rx * tx + ry * ty - p.spin * p.r - (if (q != null) q.spin * q.r else 0f) - drive[c]
        val away = rx * ux + ry * uy
        val share = if (q == null) 1f else q.mass / (p.mass + q.mass)
        val most = GRIP * push[c] + 0.01f * h
        val f = (slip / 3f).coerceIn(-most / share.coerceAtLeast(0.05f), most / share.coerceAtLeast(0.05f)) // a third: a disc's own turning takes up the rest
        p.vx -= tx * f * share; p.vy -= ty * f * share
        p.spin += 2f * f * share / p.r
        if (q != null) {
            q.vx += tx * f * (1 - share); q.vy += ty * f * (1 - share)
            q.spin += 2f * f * (1 - share) / q.r
        }
        // Pieces leave as fast as the bounce allows, however deep they were.
        val want = if (hit[c] > BOUNCES_FROM) hit[c] * BOUNCE else 0f
        val fix = want - away
        if (abs(fix) > 1e-4f && (fix > 0f || away > 0f && hit[c] > 0f)) {
            p.vx += ux * fix * share; p.vy += uy * fix * share
            if (q != null) { q.vx -= ux * fix * (1 - share); q.vy -= uy * fix * (1 - share) }
        }
    }

    companion object {
        const val MOST = 140
        private const val CONTACTS = 1200
        private const val TURN = (2 * PI).toFloat()
    }
}
