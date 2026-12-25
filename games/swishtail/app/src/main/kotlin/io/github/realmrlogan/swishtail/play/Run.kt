package io.github.realmrlogan.swishtail.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ---- Tuning. The screen is 10 high, y goes down, and x is 0 in the middle.
const val TALL = 10f
const val INK = 16f                      // how far one stroke goes before it runs dry
private const val INK_LANTERN = 60f
private const val STILL = 3f             // a finger slower than this isn't cutting
private const val FRUIT_REACH = 1.22f    // fruit is easier to hit than it looks
private const val BLOT_REACH = 0.62f     // and blots are harder
private const val ACROSS = 0.96f         // radians off straight across that bamboo forgives
private const val HOP = 0.24f            // before a tough thing can be cut again
private const val ENOUGH = 0.7f          // the share of a picture's fruit that paints all of it
private const val WASHED = 0.06f         // the share of the picture a blot washes off
private const val SLOW_S = 4f
private const val SLOW = 0.42f
private const val LEAD_IN = 1.2f
private const val LEAD_IN_HINT = 2.6f
private const val SLIPS = 3
private const val SLIP_BACK = 30         // cuts that win back a slip
private const val LINE_S = 4.5f          // a dotted line waits this long, then turns
const val BIG_RADIUS = 2.1f
const val HELP_STEP = 0.2f

enum class What { CUT, NICK, SKID, POP, BLOT, GLOW, FLOURISH, DRY, HALF, WHOLE, BIG_COMES, BIG_HIT, BIG_SKID, BIG_BURST, SLIP, OVER }

/** Something that just happened, for the drawing and the sounds. Reused: read it at once. */
class Event {
    var what = What.CUT; var kind = Kind.APPLE
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
    var turn = 0f   // how the thing was turned
    var angle = 0f  // which way the stroke went
    var n = 0
}

/** Something in the air. */
class Flyer {
    var kind = Kind.APPLE
    var motion = Motion.LEAP
    var live = false
    var x = 0f; var y = 0f; var vx = 0f; var vy = 0f
    var pull = 0f
    var turn = 0f; var spin = 0f
    var age = 0f
    var homeX = 0f; var depth = 0f; var phase = 0f
    var cuts = 0            // still needed
    var cool = 0f           // can't be cut until this runs out
    var around: Flyer? = null // what a circling blot goes round
    val scars = FloatArray(3) // angles of the cuts so far, against its own up
}

/** One finger's stroke. */
class Stroke {
    var down = false
    var ink = 0f; var full = INK
    var count = 0
    var x = 0f; var y = 0f; private var time = 0.0
    var angle = 0f; private var backX = 0f; private var backY = 0f
    var speed = 0f
    // Where it met the Big Blot.
    var inside = false; var inX = 0f; var inY = 0f

    fun start(px: Float, py: Float, t: Double, ink: Float) {
        down = true; this.ink = ink; full = ink; count = 0; x = px; y = py; time = t; backX = px; backY = py; speed = 0f; inside = false
    }

    /** Moves to a point and works out which way it is going, over the last little bit so that a jitter doesn't matter. */
    fun move(px: Float, py: Float, t: Double) {
        val d = hypot(px - x, py - y)
        val dt = (t - time).toFloat()
        if (dt > 0f) speed = d / dt
        ink -= d
        if (hypot(px - backX, py - backY) > 0.45f) { angle = atan2(py - backY, px - backX); backX = px; backY = py } else if (d > 0f) angle = atan2(py - y, px - x)
        x = px; y = py; time = t
    }
}

/** The boss of a scroll's last picture. Each dotted line traced takes a bit out of it. */
class BigBlot(val strokes: List<Float>) {
    var here = false; var beaten = false
    var gone = false // it leaves by itself if nobody beats it
    val stays = 8f + strokes.size * 7f
    var x = 0f; var y = -3f
    var age = 0f
    var done = 0
    var lineAge = 0f
    var turned = 0 // lines that were not traced in time turn a little
    var flinch = 0f
    val radius get() = BIG_RADIUS * (1f - 0.35f * done / strokes.size)
    val line get() = strokes[min(done, strokes.size - 1)] + turned * 0.8f
}

/** Plays one picture, or the Long Scroll when [picture] is null. Pure rules: no drawing and no clock of its own. */
class Run(val picture: Picture?, halfWidth: Float, help: Float = 0f, openScrolls: Int = 1, seed: Int = 1) {
    var halfWidth = halfWidth; private set
    val air = Array(48) { Flyer() }
    val strokes = Array(4) { Stroke() }
    val big = picture?.strokes?.takeIf { it.isNotEmpty() }?.let(::BigBlot)
    val cover = Cover()

    var time = 0f; private set
    var slow = 0f; private set
    var colour = 0f; private set
    var cut = 0; private set
    var score = 0; private set
    var slips = 0; private set
    var bestFlourish = 0; private set
    var blotsCut = 0; private set
    var over = false; private set
    /** Seconds for the hint before anything flies. */
    val leadIn = if (picture?.hint != null) LEAD_IN_HINT else LEAD_IN

    private val need = (picture?.worth ?: 170) * ENOUGH
    private var paint = help * need
    private val long = if (picture == null) LongScroll(openScrolls, seed) else null
    private var throws: List<Throw> = picture?.throws ?: long!!.next()
    private var next = 0
    private val bigAt = picture?.throws?.let { it[it.size * 2 / 5].at } ?: 0f

    private val events = Array(64) { Event() }
    private var eventCount = 0

    val seals get() = (if (colour >= 0.5f) 1 else 0) or (if (colour >= 1f) 2 else 0) or (if (picture != null && bestFlourish >= picture.flourish) 4 else 0)
    val slipsLeft get() = SLIPS - slips

    init { if (help > 0f) { colour = min(1f, paint / need); cover.paint(colour, 0f, TALL / 2, halfWidth) } }

    /** Hands out what happened since the last call. */
    fun eachEvent(use: (Event) -> Unit) { for (i in 0 until eventCount) use(events[i]); eventCount = 0 }

    private fun tell(what: What, x: Float = 0f, y: Float = 0f, kind: Kind = Kind.APPLE, angle: Float = 0f, n: Int = 0, from: Flyer? = null) {
        if (eventCount == events.size) return
        events[eventCount++].also {
            it.what = what; it.x = x; it.y = y; it.kind = kind; it.angle = angle; it.n = n
            it.vx = from?.vx ?: 0f; it.vy = from?.vy ?: 0f; it.turn = from?.turn ?: 0f
        }
    }

    fun resize(half: Float) { halfWidth = half }

    // ---- Time

    fun step(dt: Float) {
        if (over) return
        slow = max(0f, slow - dt)
        val d = if (slow > 0f) dt * SLOW else dt
        time += d
        throwNext()
        for (f in air) if (f.live) fly(f, d)
        big?.let { bigStep(it, d) }
        if (finished()) { over = true; tell(What.OVER) }
    }

    private fun finished(): Boolean {
        if (long != null) return slips >= SLIPS
        val everything = colour >= 1f && bestFlourish >= picture!!.flourish && (big == null || big.beaten)
        if (!everything && next < throws.size) return false
        if (big != null && !big.beaten && !big.gone) return false
        for (f in air) if (f.live && f.kind != Kind.BLOT) return false
        return true
    }

    private fun throwNext() {
        if (picture != null && colour >= 1f && bestFlourish >= picture.flourish && (big == null || big.beaten)) return // nothing left to win
        while (next < throws.size && throws[next].at <= time - leadIn) spawn(throws[next++])
        if (long != null && next == throws.size) { throws = long.next(); next = 0 }
    }

    private fun free(): Flyer? { for (f in air) if (!f.live) return f; return null }

    private fun spawn(t: Throw) {
        val f = free() ?: return
        val reach = min(halfWidth - 1.2f, 7.6f)
        val squeeze = if (t.span > reach) reach / t.span else 1f
        val x = t.lane * max(0f, reach - t.span) + t.off * squeeze
        f.kind = t.kind; f.motion = t.motion; f.live = true; f.age = 0f; f.cool = 0f; f.cuts = t.kind.cuts; f.around = null
        f.turn = if (t.kind == Kind.BAMBOO) t.off * 0.16f else t.off * 0.2f
        f.spin = when { t.kind == Kind.BLOT || t.motion == Motion.HANG -> 0f; t.kind == Kind.BAMBOO -> t.dir * 0.5f; else -> t.dir * (0.5f + 0.35f * abs(t.lift)) }
        f.phase = t.lane * 3f
        when (t.motion) {
            Motion.LEAP -> { f.pull = 9f; f.x = x; f.y = TALL + 1.2f; f.vx = -x * 0.05f; f.vy = -sqrt(2 * f.pull * (7f + 1.6f * t.lift.coerceIn(-0.3f, 1.2f))) }
            Motion.FLOAT -> { f.pull = 3.4f; f.x = x; f.y = TALL + 1.2f; f.vx = -x * 0.03f; f.vy = -sqrt(2 * f.pull * (6.6f + 1.8f * t.lift.coerceIn(-0.3f, 1.2f))) }
            Motion.CROSS -> { // the row follows one arc, one behind the other
                f.pull = 4.6f
                f.vx = t.dir * (2 * halfWidth + 3f) / 3.1f
                f.x = -t.dir * (halfWidth + 1.2f + t.span + t.off * t.dir)
                f.homeX = -t.dir * (halfWidth + 1.2f)
                f.depth = 7.4f - 1.8f * t.lift.coerceIn(-0.3f, 1.2f); f.y = f.depth
                f.vy = -sqrt(2 * f.pull * 3.2f)
            }
            Motion.HANG -> { f.homeX = x; f.x = x; f.depth = 3.2f + 3.2f * t.lift.coerceIn(-0.2f, 1.2f); f.y = -1.5f; f.vx = 0f; f.vy = 0f; f.pull = 9f }
            Motion.FALL -> { f.homeX = x; f.x = x; f.y = -1.4f - 0.8f * t.lift; f.vx = 0f; f.vy = 2.9f; f.pull = 0f }
        }
        if (t.circled) free()?.let { b ->
            b.kind = Kind.BLOT; b.live = true; b.age = 0f; b.cool = 0f; b.cuts = 1; b.around = f; b.motion = t.motion; b.turn = 0f; b.spin = 0f; b.phase = t.off
            b.x = f.x; b.y = f.y + 5f
        }
    }

    private fun fly(f: Flyer, d: Float) {
        f.age += d; f.cool = max(0f, f.cool - d)
        f.turn += f.spin * d
        val home = f.around
        if (home != null) {
            if (home.live) {
                val a = f.phase + f.age * 1.9f
                val nx = home.x + cos(a) * 1.75f; val ny = home.y + sin(a) * 1.75f
                f.vx = (nx - f.x) / d; f.vy = (ny - f.y) / d; f.x = nx; f.y = ny
                return
            }
            f.around = null; f.motion = Motion.LEAP; f.pull = 5f
            f.vx = f.vx.coerceIn(-3f, 3f); f.vy = f.vy.coerceIn(-3f, 3f)
        }
        when (f.motion) {
            Motion.HANG -> {
                val down = ease(f.age / 0.8f) * (1f - ease((f.age - 2.9f) / 0.7f))
                f.y = -1.5f + (f.depth + 1.5f) * down
                f.x = f.homeX + sin(f.phase + time * 1.7f) * 0.35f * down
                f.turn = sin(f.phase + time * 1.7f + 0.6f) * 0.12f
                if (f.age > 3.6f) lost(f)
                return
            }
            Motion.FALL -> {
                f.y += f.vy * d
                val wind = sin(time * 0.8f) * 1.2f
                f.x = f.homeX + wind * min(1f, f.age * 0.6f)
                f.vx = 0f
                if (f.y > TALL + 1.3f) lost(f)
                return
            }
            Motion.CROSS -> {
                val before = (f.homeX - f.x) * f.vx > 0f // still queueing off the screen
                f.x += f.vx * d
                if (!before) { f.vy += f.pull * d; f.y += f.vy * d }
                if (f.y > TALL + 1.3f || f.x * f.vx > 0f && abs(f.x) > halfWidth + 1.3f) lost(f)
                return
            }
            else -> {}
        }
        f.vy += f.pull * d
        f.x += f.vx * d; f.y += f.vy * d
        if (f.vy > 0f && f.y > TALL + 1.3f) lost(f)
    }

    private fun ease(t: Float): Float { val k = t.coerceIn(0f, 1f); return k * k * (3 - 2 * k) }

    private fun lost(f: Flyer) {
        f.live = false
        if (long != null && f.kind != Kind.BLOT && f.kind != Kind.PEA && f.kind != Kind.LANTERN) slip(f.x, min(f.y, TALL - 0.6f))
    }

    private fun slip(x: Float, y: Float) { slips++; tell(What.SLIP, x, y, n = slipsLeft) }

    // ---- Strokes

    fun touch(finger: Int, x: Float, y: Float, seconds: Double) {
        if (finger !in strokes.indices || over) return
        strokes[finger].start(x, y, seconds, if (slow > 0f) INK_LANTERN else INK)
    }

    fun move(finger: Int, x: Float, y: Float, seconds: Double) {
        val s = strokes.getOrNull(finger) ?: return
        if (!s.down || over) return
        val ax = s.x; val ay = s.y
        if (x == ax && y == ay) return
        s.move(x, y, seconds)
        if (s.speed > STILL) {
            for (f in air) if (f.live && f.cool == 0f && f.age > 0.05f && f.y > -0.6f && s.down) {
                val reach = f.kind.radius * if (f.kind == Kind.BLOT) BLOT_REACH else FRUIT_REACH
                if (gap(ax, ay, x, y, f.x, f.y) < reach) hit(s, f)
            }
            big?.let { bigMeet(it, s) }
        }
        if (s.down && s.ink <= 0f) { s.down = false; tell(What.DRY, x, y) }
    }

    fun lift(finger: Int) {
        val s = strokes.getOrNull(finger) ?: return
        if (s.down && s.inside) big?.let { bigJudge(it, s) }
        s.down = false
    }

    /** How near the line from a to b passes to p. */
    private fun gap(ax: Float, ay: Float, bx: Float, by: Float, px: Float, py: Float): Float {
        val dx = bx - ax; val dy = by - ay
        val k = (((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
        return hypot(ax + dx * k - px, ay + dy * k - py)
    }

    private fun hit(s: Stroke, f: Flyer) {
        when (f.kind) {
            Kind.BLOT -> {
                f.live = false; blotsCut++
                s.down = false; s.count = 0
                tell(What.BLOT, f.x, f.y, f.kind, s.angle)
                if (long != null) slip(f.x, f.y) else if (colour < 1f) earn(-need * WASHED, f.x, f.y)
                return
            }
            Kind.BAMBOO -> if (lineAngle(s.angle, f.turn) > ACROSS) { // its stalk stands up, so across is its own level
                f.cool = 0.4f; f.spin = if (f.spin > 0) -4f else 4f; f.vy = min(f.vy, -2.5f)
                tell(What.SKID, f.x, f.y, f.kind, s.angle)
                return
            }
            else -> {}
        }
        s.count++; cut++; score++
        f.cuts--
        val share = f.kind.worth.toFloat() / f.kind.cuts
        if (f.cuts > 0) {
            f.scars[f.kind.cuts - f.cuts - 1] = s.angle - f.turn
            f.cool = HOP
            when (f.motion) {
                Motion.HANG -> f.age = min(f.age, 1.6f) // hangs on a little longer
                Motion.FALL -> f.y -= 0.5f
                else -> f.vy = min(f.vy, -sqrt(2 * f.pull * 1.1f))
            }
            tell(What.NICK, f.x, f.y, f.kind, s.angle, n = f.cuts, from = f)
        } else {
            f.live = false
            tell(if (f.kind == Kind.PEAPOD) What.POP else What.CUT, f.x, f.y, f.kind, s.angle, from = f)
            if (f.kind == Kind.PEAPOD) peas(f)
            if (f.kind == Kind.LANTERN) { slow = SLOW_S; for (o in strokes) { o.ink = INK_LANTERN; o.full = INK_LANTERN }; tell(What.GLOW, f.x, f.y) }
        }
        earn(share, f.x, f.y)
        if (s.count >= 3) {
            bestFlourish = max(bestFlourish, s.count)
            score++
            tell(What.FLOURISH, f.x, f.y, f.kind, s.angle, n = s.count)
            earn(if (s.count == 3) 2f else 1f, f.x, f.y)
        }
        if (long != null && cut % SLIP_BACK == 0 && slips > 0) { slips--; tell(What.SLIP, f.x, f.y, n = slipsLeft) }
    }

    private fun peas(pod: Flyer) {
        val across = min(1.15f, (halfWidth - 1f) / PEAS * 2)
        val middle = pod.x.coerceIn(-(halfWidth - across * 2.6f), halfWidth - across * 2.6f)
        for (i in 0 until PEAS) free()?.let { p ->
            p.kind = Kind.PEA; p.motion = Motion.LEAP; p.live = true; p.age = 0f; p.cuts = 1; p.cool = 0.28f; p.around = null
            val off = (i - (PEAS - 1) / 2f) * across
            p.x = pod.x + off * 0.2f; p.y = pod.y
            p.vx = (middle + off - p.x) / 0.8f * 0.62f; p.pull = 3.6f; p.vy = -3.4f - 0.25f * (2 - abs(i - 2))
            p.turn = 0f; p.spin = 1f
        }
    }

    private fun earn(amount: Float, x: Float, y: Float) {
        val was = colour
        paint = (paint + amount).coerceIn(0f, need)
        colour = if (paint >= need - 0.01f) 1f else paint / need
        cover.paint(colour, x, y, halfWidth)
        if (picture == null) return
        if (was < 0.5f && colour >= 0.5f) tell(What.HALF, x, y)
        if (was < 1f && colour >= 1f) tell(What.WHOLE, x, y)
    }

    // ---- The Big Blot

    private fun bigStep(b: BigBlot, d: Float) {
        if (b.beaten || b.gone) return
        if (!b.here) {
            if (time - leadIn < bigAt) return
            b.here = true; tell(What.BIG_COMES)
        }
        b.age += d; b.lineAge += d; b.flinch = max(0f, b.flinch - d * 3)
        b.x = sin(b.age * 0.7f) * min(3f, halfWidth * 0.35f)
        b.y = -3f + 7.4f * ease(b.age / 1.4f) + sin(b.age * 1.3f) * 0.3f - 8f * ease((b.age - b.stays) / 1.2f)
        if (b.age > b.stays + 1.2f) { b.here = false; b.gone = true }
        if (b.lineAge > LINE_S) { b.lineAge = 0f; b.turned++ }
    }

    private fun bigMeet(b: BigBlot, s: Stroke) {
        if (!b.here || b.beaten || b.age < 1.2f || b.age > b.stays) return
        val inside = hypot(s.x - b.x, s.y - b.y) < b.radius * 1.15f
        if (inside && !s.inside) { s.inside = true; s.inX = s.x; s.inY = s.y }
        if (!inside && s.inside) bigJudge(b, s)
    }

    /** A stroke has left it, or stopped inside. Long enough, and along the line? */
    private fun bigJudge(b: BigBlot, s: Stroke) {
        s.inside = false
        val long = hypot(s.x - s.inX, s.y - s.inY)
        if (long < b.radius * 0.9f || b.beaten) return
        val angle = atan2(s.y - s.inY, s.x - s.inX)
        if (lineAngle(angle, b.line) > 0.52f) { b.flinch = 0.6f; tell(What.BIG_SKID, b.x, b.y, Kind.BLOT, angle); return }
        b.done++; b.lineAge = 0f; b.turned = 0; b.flinch = 1f; cut++
        val each = BIG_BLOT_WORTH * 0.5f / b.strokes.size
        if (b.done < b.strokes.size) { tell(What.BIG_HIT, b.x, b.y, Kind.BLOT, angle, n = b.strokes.size - b.done); earn(each, b.x, b.y); return }
        b.beaten = true; b.here = false
        tell(What.BIG_BURST, b.x, b.y, Kind.BLOT, angle)
        earn(each + BIG_BLOT_WORTH * 0.5f, b.x, b.y)
    }

    companion object { const val TURN = (2 * PI).toFloat() }
}
