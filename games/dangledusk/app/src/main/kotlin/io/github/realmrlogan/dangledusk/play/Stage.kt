package io.github.realmrlogan.dangledusk.play

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// ---- How it feels. A unit is a sixteenth of the stage's width.
const val STEP_S = 1f / 120
private const val G = 11f
private const val AIR = 0.05f            // how much speed the air takes, each second
private const val FASTEST = 15f
const val SPARK_R = 0.36f
const val BAG_R = 0.42f
const val BOARD_R = 0.11f                // half as thick as a board
private const val BOUNCE = 8.2f          // off a drum, at least
private const val BOUNCIEST = 11f
const val MOUTH_R = 0.75f                // the friend snaps from this far
private const val FLY_R = 0.72f
private const val PRICK = 0.28f          // how much of the spark a thorn has to reach
const val JELLY_R = 0.6f
private const val LIFT = 5.2f            // a jellyfish swims up at LIFT / DRAG
private const val DRAG = 2.4f
const val PUFF_LONG = 5.5f
private const val PUFF_WIDE = 0.8f
private const val PUFF = 32f
private const val PUFF_S = 0.28f
const val DOOR_HALF = 0.75f
private const val LAMP_SPEED = 2.4f      // from one end to the other takes less than a second
private const val RAIL_SPEED = 5f
private const val WIND_SPEED = 2.2f
private const val MOTH_SPEED = 0.62f
private const val MOTH_R = 0.5f
private const val BAG_BACK_S = 2f        // until the next sandbag
private const val HIT_SPEED = 2.2f       // a sandbag slower than this only nudges a boss
private const val IDLE_S = 3.5f
// The Long Swing
private const val DARK_START = -7f
private const val DARK_SPEED = 1.15f
private const val DARKER = 0.011f        // how much faster the dark gets each second
private const val DARK_MOST = 3.3f
private const val HAUL = 2.6f            // a spool there pulls its thread in, which swings the spark on
private const val HAUL_TO = 1.25f
private const val PUMP = 1.1f             // the swing builds up by itself while it's held, up to PUMPED
private const val PUMPED = 7.5f
private const val SPRING = 2.6f          // a little jump at each snip

/** What the screen and the speakers are told about. */
enum class What { SNIP, CATCH, DRUM, KNOCK, FLY, PUFF, FLOAT, POP, DOOR, OUT, MOTH, FED, LOST, BOSS_HIT, BOSS_SAFE, BOSS_BEATEN, BAG, WIND, LAMP, MISS }
class Event(val what: What, val x: Float, val y: Float, val n: Int = 0)

/** The spark, or a sandbag. */
class Body(var x: Float, var y: Float, val r: Float, val bag: Boolean) {
    var vx = 0f; var vy = 0f; var live = true
    /** The jellyfish that has it, or -1. */
    var jelly = -1; var doorWait = 0f
    /** A sandbag that has touched the boss. */
    var struck = false
    fun copy() = Body(x, y, r, bag).also { it.vx = vx; it.vy = vy; it.live = live; it.jelly = jelly; it.doorWait = doorWait; it.struck = struck }
}

/** Keeps [body] within [len] of the part it's tied to. */
class Thread(val part: Int, val body: Int, var len: Float) { var cut = false; fun copy() = Thread(part, body, len).also { it.cut = cut } }

/** One go at a scene. Always runs the same way for the same touches. */
class Stage(val level: Level, settled: Boolean = true, private val live: Boolean = false, private val easier: Int = 0) {
    val parts: List<Part> get() = level.parts
    val bodies = ArrayList<Body>()
    val threads = ArrayList<Thread>()
    /** One for each thread, when somebody is watching. */
    val strands = ArrayList<Strand>()
    /** Where a rail's pin is, how far a mill has turned in degrees, how long until a fan has blown out or a bag is back, whether a spool or a jellyfish is used: whatever changes about a part. */
    val state = FloatArray(max(parts.size, 1)); private val aim = FloatArray(max(parts.size, 1))
    val mothX = FloatArray(max(parts.size, 1)); val mothY = FloatArray(max(parts.size, 1)); private val mothV = FloatArray(max(parts.size, 1) * 2)
    var lamp = 0f; private set
    private var lampAim = 0f; private var lampV = 0f
    var boss = level.boss?.let { Boss(it, level.path.toFloatArray(), (level.bossHp - easier / 4).coerceAtLeast(2), level.candle * (1f + 0.12f * easier.coerceAtMost(6))) }; private set
    var time = 0f; private set
    var touches = 0; private set
    /** One bit for each firefly. */
    var flies = 0; private set
    var fed = false; private set
    var lost = false; private set
    val over get() = fed || lost
    var paid = false
    /** Done with every touch shown first, which is worth one star. */
    var helped = false
    private var idle = 0f
    private val events = ArrayList<Event>()
    val spark: Body? get() = bodies.firstOrNull { !it.bag }

    // The Long Swing
    val endless get() = level.endless
    val dark get() = if (endless) darkX else -99f
    private var darkX = DARK_START; private var luck = Random(0)
    val ringX = FloatArray(RINGS); val ringY = FloatArray(RINGS); val ringUsed = BooleanArray(RINGS); val glowX = FloatArray(RINGS); val glowY = FloatArray(RINGS); val glowOn = BooleanArray(RINGS)
    var rings = 0; private set
    var held = -1; private set
    var caught = 0; private set
    var gathered = 0; private set

    init {
        if (settled) {
            for ((i, p) in parts.withIndex()) if (p is Bag) hang(i)
            if (boss == null) bodies += Body(level.rest[0], level.rest[1], SPARK_R, bag = false)
        } else bodies += Body(level.sparkX, level.sparkY, SPARK_R, bag = false)
        for ((i, p) in parts.withIndex()) {
            if (p is Rail) { state[i] = p.at; aim[i] = p.at }
            if (p is Moth) { mothX[i] = p.x; mothY[i] = p.y }
            val len = when (p) { is Pin -> p.len; is Rail -> p.len; is Reel -> p.len; else -> continue }
            tie(Thread(i, 0, if (len > 0f) len else hypot(pinX(i) - level.sparkX, pinY(i) - level.sparkY)))
        }
    }

    /** Lets the spark come to rest on its threads, and says where that is. */
    fun settle(): FloatArray { repeat(480) { val b = bodies[0]; b.vx *= 0.93f; b.vy *= 0.93f; move(b, 0) }; return floatArrayOf(bodies[0].x, bodies[0].y) }

    fun startSwing(seed: Int) {
        luck = Random(seed); ringX[0] = 4f; ringY[0] = 7.2f; rings = 1; while (rings < RINGS - 2) more()
        bodies[0].run { x = 2.6f; y = 5.4f; vx = 0f; vy = 0f }; grab(0)
    }

    fun copy(): Stage = Stage(level, easier = easier).also { s ->
        s.bodies.clear(); for (b in bodies) s.bodies += b.copy(); s.threads.clear(); for (t in threads) s.threads += t.copy()
        state.copyInto(s.state); aim.copyInto(s.aim); mothX.copyInto(s.mothX); mothY.copyInto(s.mothY); mothV.copyInto(s.mothV); s.lamp = lamp; s.lampAim = lampAim; s.boss = boss?.copy()
        s.time = time; s.touches = touches; s.flies = flies; s.fed = fed; s.lost = lost; s.idle = idle
        s.darkX = darkX; ringX.copyInto(s.ringX); ringY.copyInto(s.ringY); ringUsed.copyInto(s.ringUsed); glowX.copyInto(s.glowX); glowY.copyInto(s.glowY); glowOn.copyInto(s.glowOn); s.rings = rings; s.held = held; s.caught = caught; s.gathered = gathered
    }

    // ---- Where things are

    fun pinX(i: Int) = if (endless) ringX[i % RINGS] else when (val p = parts[i]) { is Rail -> p.x + (p.x2 - p.x) * state[i]; else -> p.x + p.deep * lamp }
    fun pinY(i: Int) = if (endless) ringY[i % RINGS] else when (val p = parts[i]) { is Rail -> p.y + (p.y2 - p.y) * state[i]; else -> p.y }
    fun angle(i: Int) = (parts[i] as Board).let { if (it.turn != 0f) it.angle + state[i] else it.angle }

    private fun tell(what: What, x: Float, y: Float, n: Int = 0) { if (live && events.size < 40) events += Event(what, x, y, n) }
    fun eachEvent(see: (Event) -> Unit) { for (i in events.indices) see(events[i]); events.clear() }

    private fun tie(t: Thread) { threads += t; if (live) strands += Strand().also { it.lay(pinX(t.part), pinY(t.part), bodies[t.body].x, bodies[t.body].y) } }
    private fun hang(i: Int) {
        val p = parts[i] as Bag; val b = Body(p.x, p.y - 0.6f, BAG_R, bag = true); var at = bodies.indexOfFirst { !it.live }
        if (at < 0) { at = bodies.size; bodies += b } else bodies[at] = b
        val old = threads.indexOfFirst { it.part == i }; val t = Thread(i, at, 0.6f)
        if (old >= 0) { threads[old] = t; if (live) strands[old].lay(p.x, p.y, b.x, b.y) } else tie(t)
        state[i] = 0f
    }

    // ---- What the player does. Each returns false if there was nothing to do.

    fun cut(t: Int): Boolean {
        val r = threads[t]; if (r.cut || over || r.body < bodies.size && !bodies[r.body].live) return false
        r.cut = true; touches++
        if (parts.getOrNull(r.part) is Bag && !endless) state[r.part] = BAG_BACK_S
        val b = bodies[r.body]; tell(What.SNIP, (pinX(r.part) + b.x) / 2, (pinY(r.part) + b.y) / 2)
        if (endless) { held = -1; if (b.vy > -1f) b.vy += SPRING else b.vy += SPRING * 0.5f }
        return true
    }

    /** A finger has gone from p to q. However many threads that cuts, it's one touch while [same]. */
    fun swipe(px: Float, py: Float, qx: Float, qy: Float, same: Boolean): Boolean {
        var any = false; val had = touches
        for (i in strands.indices) { if (threads[i].cut) continue; val at = strands[i].crossed(px, py, qx, qy); if (at > 0 && cut(i)) { strands[i].snip(at); any = true } }
        if (any) touches = if (same) had else had + 1
        return any
    }

    fun tap(i: Int): Boolean {
        if (over) return false
        when (val p = parts[i]) {
            is Fan -> { if (state[i] > -0.12f && time > 0f && state[i] != 0f) return false; state[i] = PUFF_S; tell(What.PUFF, p.x, p.y, i) }
            is Jelly -> { val b = bodies.firstOrNull { it.jelly == i } ?: return false; b.jelly = -1; state[i] = 2f; tell(What.POP, b.x, b.y) }
            else -> return false
        }
        touches++; return true
    }

    /** Slides the lamp, from -1 to 1, or the pin on a rail, from 0 to 1. [fresh] when a finger has just come down on it. */
    fun slide(i: Int, to: Float, fresh: Boolean = true): Boolean {
        if (over) return false
        if (i == LAMP) { lampAim = to.coerceIn(-1f, 1f); if (fresh) tell(What.LAMP, 0f, 0f) } else aim[i] = to.coerceIn(0f, 1f)
        if (fresh) touches++
        return true
    }
    fun hold(i: Int): Boolean { if (over || aim[i] == 1f) return false; aim[i] = 1f; touches++; tell(What.WIND, parts[i].x, parts[i].y); return true }
    fun letGo(i: Int): Boolean { aim[i] = 0f; return true }
    fun winding(i: Int) = aim[i] == 1f
    /** Whether a thread is still tied to this part. */
    fun tied(i: Int): Boolean { for (at in threads.indices) { val t = threads[at]; if (t.part == i && !t.cut) return true }; return false }

    fun touch(t: Touch): Boolean = when (t.what) {
        Touch.Kind.SNIP -> threads.indexOfFirst { it.part == t.on && !it.cut }.let { it >= 0 && cut(it) }
        Touch.Kind.TAP -> tap(t.on); Touch.Kind.SLIDE -> slide(t.on, t.to); Touch.Kind.HOLD -> hold(t.on); Touch.Kind.LET_GO -> letGo(t.on)
    }

    // ---- Time

    fun step() {
        val dt = STEP_S; time += dt
        if (endless) swing(dt)
        lampV = ((lampAim - lamp).coerceIn(-LAMP_SPEED * dt, LAMP_SPEED * dt)); lamp += lampV; lampV /= dt
        for (i in parts.indices) when (val p = parts[i]) {
            is Rail -> { val k = RAIL_SPEED * dt / p.long; state[i] += (aim[i] - state[i]).coerceIn(-k, k) }
            is Board -> if (p.turn != 0f) state[i] = (state[i] + p.turn * dt) % 360f
            is Fan -> if (state[i] != 0f) { state[i] -= dt; if (state[i] < -0.12f) state[i] = 0f }
            is Bag -> if (state[i] > 0f && !over) { state[i] -= dt; if (state[i] <= 0f) { state[i] = 0f; hang(i); tell(What.BAG, p.x, p.y) } }
            is Reel -> if (aim[i] == 1f && !over) for (at in threads.indices) { val t = threads[at]; if (t.part == i && !t.cut && t.len > p.least) t.len = max(p.least, t.len - WIND_SPEED * dt) }
            is Moth -> moth(i, dt)
            else -> Unit
        }
        for (at in threads.indices) { val t = threads[at]; val p = parts.getOrNull(t.part); if (p is Bag && !endless && t.len < p.len) t.len = min(p.len, t.len + 3f * dt) }
        for (i in bodies.indices) if (bodies[i].live && !(fed && !bodies[i].bag)) { move(bodies[i], i); meet(bodies[i], i) }
        boss?.let { act(it, dt) }
        if (live) for (i in strands.indices) { val t = threads[i]; val b = bodies[t.body]; if (strands[i].gone < 1f) strands[i].step(dt, pinX(t.part), pinY(t.part), b.x, b.y, t.len, b.live && !t.cut) }
        if (!over && boss == null) rest(dt)
    }

    /** Nothing moves and nothing can: the spark has come to lie somewhere. */
    private fun rest(dt: Float) {
        val b = bodies[0]; idle = if (threads.all { it.cut } && b.jelly < 0 && abs(b.vx) + abs(b.vy) < 0.25f && parts.none { it is Fan || it.deep != 0f || it is Board && it.turn != 0f }) idle + dt else 0f
        if (idle > IDLE_S) lose(What.LOST)
    }
    private fun lose(why: What) { if (over) return; lost = true; val b = spark; tell(why, b?.x ?: 8f, b?.y ?: 4f) }

    private fun move(b: Body, n: Int) {
        val dt = STEP_S
        if (b.jelly >= 0) { b.vy += (LIFT - b.vy * DRAG) * dt; b.vx -= b.vx * DRAG * dt } else { b.vy -= G * dt; val k = 1f - AIR * dt; b.vx *= k; b.vy *= k }
        for (i in parts.indices) when (val p = parts[i]) {
            is Draught -> if (abs(b.x - p.x) < p.w / 2 && abs(b.y - p.y) < p.h / 2) { b.vx += p.ax * dt; b.vy += p.ay * dt }
            is Fan -> if (state[i] > 0f) { val k = inPuff(p, b.x, b.y); b.vx += p.dx * PUFF * k * dt; b.vy += p.dy * PUFF * k * dt }
            else -> Unit
        }
        val v = sqrt(b.vx * b.vx + b.vy * b.vy); if (v > FASTEST) { b.vx *= FASTEST / v; b.vy *= FASTEST / v }
        val fromX = b.x; val fromY = b.y; b.x += b.vx * dt; b.y += b.vy * dt
        var pulled = false
        for (turn in 0 until 6) { var again = false
            for (at in threads.indices) { val t = threads[at]; if (t.body == n && !t.cut) { val ax = pinX(t.part); val ay = pinY(t.part); val dx = b.x - ax; val dy = b.y - ay; val d = sqrt(dx * dx + dy * dy); if (d > t.len + 1e-5f) { b.x = ax + dx / d * t.len; b.y = ay + dy / d * t.len; pulled = true; again = true } } }
            if (!again) break
        }
        if (pulled) { b.vx = (b.x - fromX) / dt; b.vy = (b.y - fromY) / dt }
        for (i in parts.indices) { val p = parts[i]; if (p is Board) bump(b, p, i) }
    }

    private fun inPuff(p: Fan, x: Float, y: Float): Float { val dx = x - p.x; val dy = y - p.y; val far = dx * p.dx + dy * p.dy; if (far < -0.2f || far > PUFF_LONG) return 0f; val off = abs(dx * p.dy - dy * p.dx); return if (off > PUFF_WIDE + far * 0.12f) 0f else 1f - far / PUFF_LONG * 0.8f }

    private fun bump(b: Body, p: Board, i: Int) {
        val cx = p.x + p.deep * lamp; val half = p.long / 2; val far = half + b.r + BOARD_R; if (abs(b.x - cx) > far || abs(b.y - p.y) > far) return
        val a = Math.toRadians(angle(i).toDouble()); val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
        val k = ((b.x - cx) * ux + (b.y - p.y) * uy).coerceIn(-half, half); val qx = cx + ux * k; val qy = p.y + uy * k
        val dx = b.x - qx; val dy = b.y - qy; val d = sqrt(dx * dx + dy * dy); val near = b.r + BOARD_R; if (d >= near || d < 1e-5f) return
        val nx = dx / d; val ny = dy / d; b.x = qx + nx * near; b.y = qy + ny * near
        val spin = Math.toRadians(p.turn.toDouble()).toFloat(); val sx = -uy * k * spin + p.deep * lampV; val sy = ux * k * spin
        val vn = (b.vx - sx) * nx + (b.vy - sy) * ny; if (vn >= 0f) return
        val out = if (p.bouncy) min(BOUNCIEST, max(BOUNCE, -vn * 0.92f)) else -vn * 0.22f
        b.vx += (out - vn) * nx; b.vy += (out - vn) * ny
        if (p.bouncy) tell(What.DRUM, qx, qy, i) else if (vn < -2.2f) tell(What.KNOCK, qx, qy, i)
    }

    /** Everything that happens where the body has got to. */
    private fun meet(b: Body, n: Int) {
        if (b.doorWait > 0f) b.doorWait -= STEP_S
        for (i in parts.indices) when (val p = parts[i]) {
            is Door -> if (b.doorWait <= 0f) { val dx = b.x - p.x; val dy = b.y - p.y; val out = dx * p.nx + dy * p.ny; val off = -dx * p.ny + dy * p.nx
                if (out < 0.1f && out > -0.35f && abs(off) < DOOR_HALF && b.vx * p.nx + b.vy * p.ny < 0f) through(b, n, p, parts[p.pair] as Door, off) }
            else -> if (!b.bag) when (p) {
                is Thorn -> if (near(b, p.x + p.deep * lamp, p.y, p.r + PRICK)) lose(What.OUT)
                is Spool -> if (state[i] == 0f && !over && b.jelly < 0 && near(b, p.x, p.y, p.r)) { state[i] = 1f; tie(Thread(i, n, max(0.8f, hypot(b.x - p.x, b.y - p.y)))); tell(What.CATCH, p.x, p.y, i) }
                is Jelly -> if (state[i] == 0f && !over && b.jelly < 0 && near(b, p.x, p.y, SPARK_R + JELLY_R * 0.8f)) { state[i] = 1f; b.jelly = i; b.vx *= 0.5f; b.vy *= 0.4f; tell(What.FLOAT, b.x, b.y) }
                else -> Unit
            }
        }
        if (b.bag) { if (b.y < -1f || b.x < -1.5f || b.x > WIDE + 1.5f) { b.live = false; if (!b.struck && !over) boss?.let { it.gust(); tell(What.MISS, b.x, 0.3f) } }; return }
        if (over || endless) return
        for (i in 0 until level.flies.size / 2) if (flies shr i and 1 == 0 && near(b, level.flies[i * 2], level.flies[i * 2 + 1], FLY_R)) { flies = flies or (1 shl i); tell(What.FLY, level.flies[i * 2], level.flies[i * 2 + 1], Integer.bitCount(flies)) }
        if (near(b, level.friendX, level.friendY, MOUTH_R)) { fed = true; tell(What.FED, level.friendX, level.friendY) }
        else if (b.y < -0.7f || b.x < -1.2f || b.x > WIDE + 1.2f || b.y > TALL + 1.6f) lose(What.LOST)
    }

    private fun near(b: Body, x: Float, y: Float, d: Float) = (b.x - x) * (b.x - x) + (b.y - y) * (b.y - y) < d * d

    /** A door cuts whatever holds what goes through it. */
    private fun through(b: Body, n: Int, from: Door, to: Door, off: Float) {
        for ((i, t) in threads.withIndex()) if (t.body == n && !t.cut) { t.cut = true; if (parts[t.part] is Bag) state[t.part] = BAG_BACK_S; if (live) strands[i].snip(NODES / 2) }
        val inward = max(3f, -(b.vx * from.nx + b.vy * from.ny)); val aside = -b.vx * from.ny + b.vy * from.nx
        b.x = to.x + to.nx * 0.12f + to.ny * off; b.y = to.y + to.ny * 0.12f - to.nx * off
        b.vx = to.nx * inward + to.ny * aside; b.vy = to.ny * inward - to.nx * aside; b.doorWait = 0.12f; tell(What.DOOR, to.x, to.y)
    }

    private fun moth(i: Int, dt: Float) {
        val b = spark; if (b == null || over) { mothY[i] += sin(time * 5f + i) * 0.3f * dt; return }
        val dx = b.x - mothX[i]; val dy = b.y - mothY[i]; val d = hypot(dx, dy); if (d < MOTH_R) { lose(What.MOTH); return }
        for (j in parts.indices) { val p = parts[j]; if (p is Fan && state[j] > 0f) { val k = inPuff(p, mothX[i], mothY[i]); mothV[i * 2] += p.dx * PUFF * k * dt; mothV[i * 2 + 1] += p.dy * PUFF * k * dt } }
        mothV[i * 2] *= 1f - 1.6f * dt; mothV[i * 2 + 1] *= 1f - 1.6f * dt
        mothX[i] += (dx / d * MOTH_SPEED + mothV[i * 2]) * dt; mothY[i] += (dy / d * MOTH_SPEED + mothV[i * 2 + 1] + sin(time * 5f + i) * 0.3f) * dt
    }

    private fun act(s: Boss, dt: Float) {
        if (over) return
        if (s.beaten) { // it has let the spark go, which flies home by itself
            val b = spark ?: return; val dx = level.friendX - b.x; val dy = level.friendY - b.y; val d = hypot(dx, dy); b.vx = dx / d * 6f; b.vy = dy / d * 6f; return
        }
        s.step(dt)
        if (s.candle <= 0f) { lose(What.LOST); return }
        for (at in bodies.indices) { val b = bodies[at]; if (!(b.bag && b.live && hypot(b.x - s.x, b.y - s.y) < BOSS_R + b.r * 0.6f && s.seen > 0.5f)) continue
            if (hypot(b.vx, b.vy) < HIT_SPEED) continue
            b.struck = true
            if (s.hit()) {
                tell(What.BOSS_HIT, b.x, b.y, s.hp); b.vy = 4f; b.vx = if (b.x < s.x) -3f else 3f
                if (s.beaten) { tell(What.BOSS_BEATEN, s.x, s.y); bodies += Body(s.x, s.y + 1.2f, SPARK_R, bag = false); return }
            } else if (s.dazed <= 0f) { tell(What.BOSS_SAFE, b.x, b.y); b.vy = abs(b.vy) * 0.6f + 2f; b.vx = if (b.x < s.x) -4f else 4f }
        }
    }

    // ---- The Long Swing: from ring to ring, with the dark behind

    private fun more() {
        val i = rings % RINGS; val last = (rings - 1) % RINGS; val hard = min(1f, rings / 60f)
        ringX[i] = ringX[last] + 3.5f + luck.nextFloat() * (0.9f + 0.7f * hard); ringY[i] = (ringY[last] + (luck.nextFloat() - 0.5f) * (1.6f + hard)).coerceIn(5.4f, 7.9f); ringUsed[i] = false
        glowX[i] = (ringX[i] + ringX[last]) / 2; glowY[i] = ringY[i] - 1.6f - luck.nextFloat() * 1.8f; glowOn[i] = rings % 2 == 0; rings++
    }
    private fun grab(i: Int) {
        val b = bodies[0]; ringUsed[i] = true; held = i; caught++
        val t = threads.indexOfFirst { it.cut && it.part == i }; if (t >= 0) { threads.removeAt(t); if (live) strands.removeAt(t) }
        tie(Thread(i, 0, max(0.9f, hypot(b.x - ringX[i], b.y - ringY[i])))); tell(What.CATCH, ringX[i], ringY[i], caught)
    }
    private fun swing(dt: Float) {
        if (over) return
        val b = bodies[0]; darkX = max(darkX + min(DARK_MOST, DARK_SPEED + DARKER * time) * dt, b.x - 13f)
        while (ringX[(rings - RINGS + RINGS) % RINGS] < b.x - 12f || rings < RINGS) more()
        for (at in threads.indices) { val t = threads[at]; if (!t.cut && t.len > HAUL_TO) t.len = max(HAUL_TO, t.len - HAUL * dt) }
        if (held >= 0 && hypot(b.vx, b.vy) < PUMPED) { b.vx *= 1f + PUMP * dt; b.vy *= 1f + PUMP * dt }
        if (held < 0) for (i in 0 until RINGS) if (!ringUsed[i] && near(b, ringX[i], ringY[i], RING_R)) { grab(i); break }
        for (i in 0 until RINGS) if (glowOn[i] && near(b, glowX[i], glowY[i], FLY_R + 0.15f)) { glowOn[i] = false; gathered++; tell(What.FLY, glowX[i], glowY[i], gathered) }
        while (threads.size > 4 && threads[0].cut) { threads.removeAt(0); if (live) strands.removeAt(0) }
        if (b.y < -0.7f || b.x < darkX) lose(What.LOST)
    }
    /** Points on the Long Swing: how far, and a few for every firefly. */
    val score get() = if (endless) max(0, caught - 1) * 10 + gathered * 5 else 0

    companion object { const val RINGS = 10; const val RING_R = 2.1f }
}
