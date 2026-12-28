package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val PUSH_OFF = 3.5f        // how fast the sled sets out
private const val HARD = 17.5f           // a knock on the runners that Teasel can't take
private const val HEAD_HARD = 2.5f       // and on the head
private const val REACH = 1.55f          // marshmallows are picked up from here
private const val HOME_REACH = 2.0f
private const val CUP_R = 1.0f; private const val CUP_THROW = 13f
private const val BURR_R = 0.85f
private const val HOLE_R = 1.15f
private const val STILL_S = 1.5f         // a sled that stands still this long isn't going anywhere
private const val LONGEST_RIDE = 60f
private const val EDGE = 7f              // how far outside the window a ride may go

// The endless run
private const val HEAT_MOST = 70f; private const val HEAT_BACK = 5.5f; private const val HEAT_MALLOW = 5f
private const val THAW_BEHIND = 34f; private const val THAW_MOST = 42f; private const val THAW_SLOW = 8f; private const val THAW_FAST = 15.5f
private const val FAR_FAST = 1400f       // from here on it's as hard as it gets
private const val TAIL_WIND = 4f; private const val TAIL_TO = 10f // so that a sled in trouble gets going again
private const val DROP = 17f             // this far under the way is lost

const val MOST_LINES = 6000              // on the big pane
const val MOST_THINGS = 80

enum class What { RIDE, LAND, MALLOW, CUP, BOUNCE, ZIP, TUMBLE, BELL, HOLE, FLIP, AIR, WON, LOST, THAW_NEAR }
class Event { var what = What.RIDE; var x = 0f; var y = 0f; var n = 0 }

/** One window with what's drawn on it, and the ride over it. Drawing and riding take turns, but on the big pane and in the endless run they go on together. */
class Run(val level: Level, seed: Int = 1) {
    val free = level.mode == Level.Mode.FREE; val endless = level.mode == Level.Mode.ENDLESS
    val pane = Pane(if (free) MOST_LINES else 1800)
    /** Bars that a bell opens. */
    private val bars = Pane(64)
    val things = level.make()
    val pen = Pen(pane, this)
    private val course = if (endless) Course(this, seed) else null

    var startX = level.startX; var startY = level.startY
    val sled = Body.sled(rider = true); private val loose = Body.sled(rider = false); val ball = Body.ball()
    /** The sled with nobody on it. */
    val empty: Body get() = loose

    var riding = false; private set
    /** Teasel fell off and rolls along as a ball. */
    var tumbled = false; private set
    /** The ride has ended, and the window waits for the next. */
    var over = false; private set
    var won = false; private set
    var time = 0f; private set
    private var still = 0f; private var air = 0f; private var turned = 0f; private var lastA = 0f; private var holeRest = 0f; private var zipped = 0f; private var cupRest = 0f
    var mallows = 0; private set
    /** Who the player looks at. */
    val x get() = if (tumbled) ball.x else sled.x
    val y get() = if (tumbled) ball.y else sled.y
    val vx get() = if (tumbled) ball.vx else sled.vx
    val inAir get() = air

    // ---- Warmth: a finger only draws while it's warm

    var used = 0f; private set
    /** In the endless run it comes back. */
    private var heat = HEAT_MOST
    val left get() = if (free) 1e6f else if (endless) heat else level.warmth - used
    val warmth get() = if (free) 1f else if (endless) heat / HEAT_MOST else (left / level.warmth).coerceIn(0f, 1f)
    fun spend(long: Float) { if (endless) heat -= long else used += long }
    fun count() { if (!endless) used = pane.drawn() }
    /** Is the frost melted here? */
    fun warmAt(x: Float, y: Float): Boolean {
        val w = level.warm; for (i in w.indices) { val q = w[i]; if ((x - q[0]) * (x - q[0]) + (y - q[1]) * (y - q[1]) < q[2] * q[2]) return true }
        return course?.warmAt(x, y) ?: false
    }

    /** How far the endless run has gone, and where the thaw is. */
    var far = 0f; private set
    var thaw = -THAW_BEHIND; private set
    private var warned = 0f
    /** Seconds of the game in one second. The endless run starts gently. */
    val pace get() = if (endless) 0.62f + 0.38f * min(1f, far / FAR_FAST) else 1f

    init {
        for (p in level.ice) for (i in 2 until p.size - 1 step 2) pane.add(p[i - 2], p[i - 1], p[i], p[i + 1], Ink.ICE, 0)
        if (level.mode == Level.Mode.WINDOW) { pane.add(startX - 1.7f, startY + 0.5f, startX, startY + 0.64f, Ink.ICE, 0); pane.add(startX, startY + 0.64f, startX + 1.5f, startY + 0.95f, Ink.ICE, 0) }
        course?.start()
        ready()
    }

    fun moveStart(x: Float, y: Float) { startX = grain(x.coerceIn(2f, level.w - 2f)); startY = grain(y.coerceIn(2f, level.h - 2f)); ready() }

    // ---- Riding

    private fun ready() {
        sled.put(startX, startY, 0.1f, 0f, 0f, 0f); riding = false; tumbled = false; over = false; won = false; time = 0f; mallows = 0; still = 0f; air = 0f; turned = 0f; lastA = 0.1f; holeRest = 0f; zipped = 0f; cupRest = 0f; fellAt = 0f
        for (i in things.indices) { things[i].done = false; things[i].at = -9f }
        bars.clear(); for (i in things.indices) { val t = things[i]; if (t.kind == ThingKind.BAR) bars.add(t.x, t.y, t.x2, t.y2, Ink.ICE, 0) }
    }

    fun ride() { ready(); riding = true; sled.put(startX, startY, 0.1f, PUSH_OFF, 0.6f, 0f); tell(What.RIDE, startX, startY) }
    /** Back to the start, with every line still there. */
    fun halt() = ready()

    fun step() {
        if (!riding) return
        time += STEP_S; holeRest -= STEP_S; zipped -= STEP_S; cupRest -= STEP_S
        if (over) { if (!won) move(); return }
        move()
        if (over) return
        meet(); judge()
        course?.let { endlessStep(it) }
    }

    private fun move() {
        var ax = if (endless && sled.vx < TAIL_TO) TAIL_WIND else 0f; var ay = 0f
        for (i in things.indices) { val t = things[i]; if (t.kind == ThingKind.DRAFT && x > t.x && x < t.x + t.x2 && y > t.y && y < t.y + t.y2) { ax += t.a; ay += t.b } }
        if (tumbled) { glide(ball, ax, ay); loose.step(pane, 0f, 0f); return }
        glide(sled, ax, ay)
        val s = sled
        if (s.touching) {
            if (air > 0.25f) { if (abs(turned) > 5.0f && !s.sprung) tell(What.FLIP, s.x, s.y, (abs(turned) / 6.283f + 0.3f).toInt()) else if (air > 1.5f) tell(What.AIR, s.x, s.y); if (s.sprung) tell(What.BOUNCE, s.x, s.y) else tell(What.LAND, s.x, s.y, s.knock.toInt()) } else if (s.sprung) tell(What.BOUNCE, s.x, s.y)
            air = 0f; turned = 0f
            if (s.zipping) { if (zipped <= 0f) tell(What.ZIP, s.x, s.y); zipped = 0.35f }
            if (s.knock > if (s.knockFoot == Body.HEAD) HEAD_HARD else HARD) tumble()
        } else { air += STEP_S; turned += s.a - lastA }
        lastA = s.a
    }

    /** A step over the lines, and against the bars that are still shut. */
    private fun glide(b: Body, ax: Float, ay: Float) {
        b.step(pane, ax, ay)
        if (bars.n > 0) for (i in 0 until bars.n) { val t = bars.along(i, b.x, b.y); val qx = bars.x0[i] + (bars.x1[i] - bars.x0[i]) * t; val qy = bars.y0[i] + (bars.y1[i] - bars.y0[i]) * t; if ((qx - b.x) * (qx - b.x) + (qy - b.y) * (qy - b.y) < 1.1f) b.thrown(qx, qy, 3f) }
    }

    fun tumble() {
        if (tumbled || over) return
        tumbled = true; val s = sled; ball.put(s.x, s.y - 0.4f, s.a, s.vx * 0.75f, min(s.vy, 2f) - 3.5f, s.w + s.vx * 0.6f); loose.put(s.x, s.y, s.a, s.vx * 0.5f, s.vy * 0.3f - 1f, s.w - 3f); air = 0f; still = 0f
        tell(What.TUMBLE, s.x, s.y)
    }

    private fun close(t: Thing, r: Float, tx: Float = t.x, ty: Float = t.y) = (x - tx) * (x - tx) + (y - ty) * (y - ty) < r * r

    private fun meet() {
        val b = if (tumbled) ball else sled
        for (i in things.indices) {
            val t = things[i]
            when (t.kind) {
                ThingKind.MALLOW -> if (!t.done && close(t, REACH)) { t.done = true; t.at = time; mallows++; if (endless) heat = min(HEAT_MOST, heat + HEAT_MALLOW); tell(What.MALLOW, t.x, t.y, mallows) }
                ThingKind.MUG -> if (close(t, HOME_REACH)) { won = true; over = true; t.at = time; tell(What.WON, t.x, t.y); return }
                ThingKind.CUP -> if (cupRest <= 0f && close(t, CUP_R + 0.75f)) { b.thrown(t.x, t.y, CUP_THROW); cupRest = 0.12f; t.at = time; tell(What.CUP, t.x, t.y) }
                ThingKind.BURR -> if (!tumbled && close(t, BURR_R + 0.8f)) { t.at = time; tumble() }
                ThingKind.SWING -> if (!tumbled && close(t, BURR_R + 0.8f, t.swingX(time), t.swingY(time))) { t.at = time; tumble() }
                ThingKind.BELL -> if (!t.done && close(t, REACH + 0.2f)) { t.done = true; t.at = time; bars.clear(); for (k in things.indices) if (things[k].kind == ThingKind.BAR) { things[k].done = true; things[k].at = time }; tell(What.BELL, t.x, t.y) }
                ThingKind.HOLE -> if (holeRest <= 0f) { val first = close(t, HOLE_R); if (first || close(t, HOLE_R, t.x2, t.y2)) { b.x = if (first) t.x2 else t.x; b.y = if (first) t.y2 else t.y; holeRest = 0.6f; t.at = time; tell(What.HOLE, b.x, b.y); return } }
                else -> Unit
            }
        }
    }

    private fun judge() {
        val b = if (tumbled) ball else sled
        still = if (b.speed < 0.45f) still + STEP_S else 0f
        val out = !endless && (x < -EDGE || x > level.w + EDGE || y > level.h + EDGE || y < -EDGE * 4)
        if (still > STILL_S || out || !endless && !free && time > LONGEST_RIDE || tumbled && endless && time - fell() > 2.2f) lose()
    }
    private var fellAt = 0f
    private fun fell(): Float { if (fellAt == 0f) fellAt = time; return fellAt }
    private fun lose() { over = true; tell(What.LOST, x, y) }

    private fun endlessStep(c: Course) {
        c.step(x)
        far = max(far, x); val hard = min(1f, far / FAR_FAST)
        heat = min(HEAT_MOST, heat + HEAT_BACK * STEP_S)
        thaw = max(thaw + (THAW_SLOW + (THAW_FAST - THAW_SLOW) * hard) * STEP_S, x - THAW_MOST); warned -= STEP_S
        if (x - thaw < 13f && warned <= 0f) { warned = 6f; tell(What.THAW_NEAR, x, y) }
        if (x < thaw + 1f || y > c.line(x) + DROP) lose()
    }
    fun courseLine(x: Float) = course?.line(x) ?: 0f
    /** Where the frost of the endless run has melted. */
    val holes get() = course?.warm

    /** 1 for getting home, 2 for all three marshmallows, 4 for a thrifty finger. */
    val stars get() = if (!won) 0 else 1 or (if (mallows == 3) 2 else 0) or (if (used <= level.thrifty) 4 else 0)

    // ---- What happened since the last look

    private val events = Array(24) { Event() }; private var told = 0
    private fun tell(what: What, x: Float, y: Float, n: Int = 0) { if (told < events.size) events[told++].let { it.what = what; it.x = x; it.y = y; it.n = n } }
    fun eachEvent(see: (Event) -> Unit) { val n = told; for (i in 0 until n) see(events[i]); told = 0 }
}
