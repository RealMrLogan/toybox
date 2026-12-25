package io.github.realmrlogan.wigglewatt.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val STEP_S = 1f / 60
const val SPARKS = 900

private const val SPEED = 6.6f
private const val FAST = 11.8f
private const val HURRY_COST = 2.3f      // watts a second
private const val SMALL_SPARK = 0.22f
private const val DROPPED = 0.5f         // how much of a wiggler is left to pick up when it fizzles out
private const val KEPT = 0.6f            // how much of the player comes back
private const val RING_BONUS = 2f        // a spark that's been ringed is worth this many
private const val AWAY_S = 1.7f
private const val SAFE_S = 2.6f
private const val FLY = 24f              // how fast ringed sparks come home
private const val LOOK = 0.7f            // between the places a rival looks at
private const val RING_FROM = 13         // points back, before its own body counts
private const val LEAST_RING = 1.8f      // the smallest ring that is one

enum class Phase { PLAYING, WON, LOST }

/** One round, or a go at the endless arena. Steps [STEP_S] at a time. With [show] nobody plays: it's what moves behind the menus. */
class Arena(val level: Level, seed: Int, skin: Skin = Skin.WATT, easier: Int = 0, val show: Boolean = false) {
    private val random = Random(seed)
    private val plan = Plan(level, Random(977 + level.index % ROUNDS.size * 31 + level.district.ordinal * 7))
    // Arrays, because going through a list makes an object every time.
    val signs = plan.signs.toTypedArray(); val bumpers = plan.bumpers.toTypedArray(); val belts = plan.belts.toTypedArray(); val spinners = plan.spinners.toTypedArray(); val tracks = plan.tracks.toTypedArray()
    val moths = Array(if (level.goal == Goal.MOTHS) level.target else 0) { val a = random.nextFloat() * 6.28f; val d = (0.35f + 0.55f * random.nextFloat()) * level.size; Moth(cos(a) * d, sin(a) * d) }
    val bulbs = Array(level.count("bulbs")) { Bulb() }
    val events = Events()
    val fuses = level.fuses + if (level.endless) 0 else min(2, easier / 2)

    private val help = min(0.45f, easier * 0.09f)
    var time = 0f; private set
    val wit get() = if (level.endless) min(1f, level.wit + time / 420f) else max(0f, level.wit - help)
    /** A little quicker in the rush hour. */
    private val pace = if (level.rush) 1.1f else 1f

    private val tempers = Temper.entries.flatMap { t -> List(level.count(t.name.lowercase())) { t } }
    val wigglers = Array(1 + tempers.size) { Wiggler(it) }
    val player get() = wigglers[0]
    private val grid = Grid(level.size, wigglers.size)
    private val mind = Mind(this, Random(seed + 1))
    val boss = level.boss?.let { Boss(it, this) }

    val sx = FloatArray(SPARKS); val sy = FloatArray(SPARKS); val sWorth = FloatArray(SPARKS); val sColour = IntArray(SPARKS); val sAge = FloatArray(SPARKS)
    /** Who a ringed spark is flying to, or -1. */
    val sTo = IntArray(SPARKS) { -1 }
    private var nextSpark = 0; private var small = 0
    private val enough = (level.size * level.size * 0.21f).toInt()

    val bx = FloatArray(BOLTS); val by = FloatArray(BOLTS); val bdx = FloatArray(BOLTS); val bdy = FloatArray(BOLTS); val bLeft = FloatArray(BOLTS)
    private var nextBolt = 0

    /** The last ring that closed, for the drawing: its corners, how many, whose, and how long ago. */
    val ringX = FloatArray(CAP + 1); val ringY = FloatArray(CAP + 1); var ringCount = 0; private set
    var ringOwner = 0; private set
    var ringSince = 9f; private set
    var ringArea = 0f; private set

    var phase = Phase.PLAYING; private set
    /** Seconds since it was over. */
    var since = 0f; private set
    /** Times the player has fizzled out. */
    var lost = 0; private set
    /** Who put the player out last, or -1 for something that isn't a wiggler. */
    var lostTo = -1; private set
    var caught = 0; private set
    var rings = 0; private set
    /** Seconds that the player has been the brightest, and the brightest it has been. */
    var crowned = 0f; private set
    var most = START_WATTS; private set
    /** Who is the brightest, or -1. */
    var leader = -1; private set
    /** 0 by day, 1 when the power is out. */
    var darkness = 0f; private set
    /** Set once its stars have been paid out. */
    var paid = false

    /** How far along the goal is, out of the level's target. */
    val done: Int get() = when (level.goal) {
        Goal.GROW -> min(level.target, player.watts.toInt()); Goal.SIGNS -> signs.count { it.lit }; Goal.MOTHS -> moths.count { it.caught }
        Goal.CATCH -> min(level.target, caught); Goal.CROWN -> min(level.target, crowned.toInt()); Goal.BOSS -> boss!!.kind.hits - boss.hits; Goal.ENDLESS -> most.toInt()
    }
    val needed get() = boss?.kind?.hits ?: level.target
    val rank: Int get() { var n = 1; for (w in wigglers) if (w.id != 0 && w.alive && w.watts > player.watts) n++; return n }

    init {
        player.skin = skin
        val others = Skin.entries.filter { it != skin }.shuffled(random)
        for ((i, t) in tempers.withIndex()) wigglers[i + 1].run { temper = t; this.skin = others[i % others.size]; turnOf = if (i % 2 == 0) 1f else -1f }
        repeat(enough) { ambient() }
        if (show) player.temper = Temper.NIBBLER
        begin(player, 0f, level.size * 0.35f, -PI.toFloat() / 2, START_WATTS)
        for (w in wigglers) if (w.id != 0) appear(w)
    }

    // ---- What the player does

    fun steer(way: Float) { player.want = way }
    fun hurry(on: Boolean) { if (on && !player.hurry && player.watts > LEAST_WATTS && phase == Phase.PLAYING) events.add(What.HURRY, player.x, player.y); player.hurry = on }

    // ---- Time

    fun step() {
        val dt = STEP_S
        time += dt; ringSince += dt
        if (phase != Phase.PLAYING) since += dt
        for (t in tracks) t.step(time, events)
        for (s in spinners) s.angle = wrap(s.angle + s.speed * dt)
        for (b in bumpers) b.hit = max(0f, b.hit - dt * 3)
        for (s in signs) if (s.lit) s.since += dt
        if (level.dark) { val t = time % 17f; val was = darkness; darkness = if (t > 8f && t < 14.5f) min(1f, darkness + dt * 3) else max(0f, darkness - dt * 1.5f); if (was == 0f && darkness > 0f) events.add(What.DARK, 0f, 0f) }
        boss?.step(dt)
        for (w in wigglers) if (w.alive) { if (w.id != 0 || show) mind.step(w, dt); move(w, dt) } else if (w.away > 0f) { w.away -= dt; if (w.away <= 0f) comeBack(w) }
        for (w in wigglers) if (w.alive) bump(w)
        for (w in wigglers) if (w.alive) eat(w, dt)
        flySparks(dt); flyBolts(dt); flutter(dt); pickUp(dt)
        if (small < enough && random.nextFloat() < 0.4f) ambient()
        count(dt)
    }

    private fun count(dt: Float) {
        var top = -1; var light = 0f
        for (w in wigglers) if (w.alive && w.watts > light) { light = w.watts; top = w.id }
        if (top == 0 && leader != 0 && !show && time > 1f) events.add(What.CROWN, player.x, player.y)
        leader = top
        if (phase != Phase.PLAYING || show) return
        if (player.alive) most = max(most, player.watts)
        if (top == 0) crowned += dt
        if (!level.endless && done >= needed) { phase = Phase.WON; player.insulated = 99f; for (i in 0 until BOLTS) bLeft[i] = 0f; events.add(What.WON, player.x, player.y) }
    }

    // ---- Moving

    private fun begin(w: Wiggler, x: Float, y: Float, heading: Float, watts: Float) {
        w.alive = true; w.x = x; w.y = y; w.heading = heading; w.want = heading; w.watts = watts; w.away = 0f; w.count = 0; w.since = 0f; w.insulated = if (w.id == 0) SAFE_S else 1.5f
        w.magnet = 0f; w.surge = 0f; w.kick = 0f; w.hurry = false; w.think = random.nextFloat() * 0.2f; w.closed = false; w.gx = 0f; w.gy = 0f
        point(w)
    }

    /** Puts [w] where there's the most room. */
    private fun appear(w: Wiggler) {
        var bestX = 0f; var bestY = 0f; var best = -99f
        repeat(18) {
            val a = random.nextFloat() * 6.28f; val d = sqrt(random.nextFloat()) * (level.size - 3f); val x = cos(a) * d; val y = sin(a) * d
            var room = level.size - d
            for (o in wigglers) if (o !== w && o.alive) room = min(room, hypot(o.x - x, o.y - y) * if (o.id == 0) 0.6f else 1f)
            boss?.let { room = min(room, hypot(it.x - x, it.y - y) - it.armLong) }
            if (grid.touching(x, y, 1.2f, w.id, wigglers) >= 0 || harm(x, y, 1.5f, 1.5f)) room -= 50f
            if (room > best) { best = room; bestX = x; bestY = y }
        }
        val light = if (w.id == 0) max(START_WATTS, w.watts * KEPT) else (when (w.temper) { Temper.NIBBLER -> 9f; Temper.DASHER -> 11f; Temper.CUTTER -> 17f; Temper.COILER -> 36f }) * (0.8f + wit * 0.8f) * (0.8f + random.nextFloat() * 0.6f)
        begin(w, bestX, bestY, atan2(-bestY, -bestX), light)
    }

    private fun comeBack(w: Wiggler) { if (w.id == 0 && phase == Phase.LOST) return; appear(w); if (w.id == 0) events.add(What.BACK, w.x, w.y) }

    private fun point(w: Wiggler) {
        val before = w.points
        w.newest = if (w.newest + 1 == CAP) 0 else w.newest + 1
        w.nx[w.newest] = w.x; w.ny[w.newest] = w.y
        w.count++
        grid.add(w.id * CAP + w.newest, w.x, w.y)
        val now = w.points
        while (w.count > now) { grid.remove(w.id * CAP + w.slot(w.count - 1)); w.count-- }
        if (now > RING_FROM && before > 0) ring(w)
    }

    private fun move(w: Wiggler, dt: Float) {
        w.insulated = max(0f, w.insulated - dt); w.magnet = max(0f, w.magnet - dt); w.surge = max(0f, w.surge - dt); w.kick = max(0f, w.kick - dt * 14)
        w.gulp = max(0f, w.gulp - dt * 4)
        val fast = w.hurry && (w.watts > LEAST_WATTS || w.surge > 0f)
        w.rush += ((if (fast) 1f else 0f) - w.rush) * min(1f, dt * 9)
        if (fast && w.surge <= 0f) {
            val was = w.watts; w.watts = max(LEAST_WATTS, w.watts - HURRY_COST * dt)
            if ((was / 0.7f).toInt() != (w.watts / 0.7f).toInt() && w.count > 3) { val s = w.slot(w.points - 1); drop(w.nx[s], w.ny[s], 0.45f, w.skin.main) }
        }
        if (w.kick <= 0f) w.aim(dt)
        val own = if (w.id == 0) 1f else (0.93f + 0.07f * wit) * pace
        val v = (SPEED + (FAST - SPEED) * w.rush) * own + w.kick
        var dx = cos(w.heading) * v * dt; var dy = sin(w.heading) * v * dt
        for (b in belts) if (b.holds(w.x, w.y)) { dx += b.dx * Belt.SPEED * dt; dy += b.dy * Belt.SPEED * dt }
        shift(w, dx, dy)
        val edge = level.size - w.r; val d = hypot(w.x, w.y)
        if (d > edge) { // along the wall
            w.x *= edge / d; w.y *= edge / d
            val at = atan2(w.y, w.x); val off = wrap(w.heading - at)
            if (abs(off) < PI / 2) w.heading = wrap(at + if (off >= 0) (PI / 2).toFloat() else -(PI / 2).toFloat())
        }
    }

    /** Moves the head, and leaves a point of its body behind every [SPACING]. */
    private fun shift(w: Wiggler, dx: Float, dy: Float) {
        w.x += dx; w.y += dy
        w.since = hypot(w.x - w.nx[w.newest], w.y - w.ny[w.newest])
        if (w.since >= SPACING) { point(w); w.since = 0f }
    }

    /** Draws everything within [reach] of (x, y) that way. Big Slurp's breath. */
    fun pull(x: Float, y: Float, reach: Float, force: Float, dt: Float) {
        for (w in wigglers) if (w.alive) { val d = hypot(w.x - x, w.y - y); if (d < reach && d > 0.5f) shift(w, (x - w.x) / d * force * dt, (y - w.y) / d * force * dt) }
        for (i in 0 until SPARKS) if (sWorth[i] > 0f && sTo[i] < 0) { val d = hypot(sx[i] - x, sy[i] - y); if (d < reach && d > 0.8f) { sx[i] += (x - sx[i]) / d * force * 1.5f * dt; sy[i] += (y - sy[i]) / d * force * 1.5f * dt } }
    }

    // ---- Running into things

    /** Whether something hot is at (x, y), or is about to be. */
    private fun harm(x: Float, y: Float, r: Float, soon: Float): Boolean {
        for (s in spinners) if (s.touches(x, y, r)) return true
        for (t in tracks) if (t.hits(x, y, r, soon) || soon > 0f && t.warning && !t.running && abs((if (t.upright) x else y) - t.at) < Track.WIDE / 2 + r) return true
        return boss != null && (boss.touches(x, y, r) || soon > 0f && boss.touches(x, y, r + 0.3f, soon))
    }

    /** How far [w] can go before something is there, up to [look], if it turns to [way] as it goes. The [wary] also mind where others are heading. */
    fun clear(w: Wiggler, way: Float, look: Float, wary: Boolean): Float {
        val r = w.r * 0.9f; val turn = w.turnRate() * LOOK / SPEED; var h = w.heading; var x = w.x; var y = w.y; var d = 0f
        while (d < look) {
            d += LOOK
            val off = wrap(way - h); h = if (abs(off) <= turn) way else h + if (off > 0) turn else -turn
            x += cos(h) * LOOK; y += sin(h) * LOOK
            if (hypot(x, y) > level.size - 0.6f) return d + 1.2f // walls don't hurt
            if (w.insulated <= 0.4f) {
                if (grid.touching(x, y, r + 0.12f, w.id, wigglers) >= 0) return d
                if (wary) for (o in wigglers) if (o !== w && o.alive) { val dx = o.ahead(d) - x; val dy = o.aheadY(d) - y; if (dx * dx + dy * dy < 1.9f) return d + 0.3f }
            }
            if (harm(x, y, r + 0.25f, d / SPEED)) return d
            for (b in bumpers) if (hypot(b.x - x, b.y - y) < Bumper.R + r) return d + 0.8f
        }
        return look
    }

    private fun bump(w: Wiggler) {
        for (b in bumpers) {
            val dx = w.x - b.x; val dy = w.y - b.y; val d = hypot(dx, dy)
            if (d < Bumper.R + w.r) {
                val out = atan2(dy, dx); w.heading = wrap(out + wrap(w.heading + PI.toFloat() - out) * -0.6f); w.want = w.heading; w.kick = 9f; w.think = 0.35f
                w.x = b.x + cos(out) * (Bumper.R + w.r); w.y = b.y + sin(out) * (Bumper.R + w.r)
                b.hit = 1f; events.add(What.BUMP, b.x, b.y, w.id)
                repeat(2) { val a = random.nextFloat() * 6.28f; drop(b.x + cos(a) * 2.2f, b.y + sin(a) * 2.2f, 0.5f, 0xFFE04A) }
            }
        }
        if (w.insulated > 0f) return
        if (harm(w.x, w.y, w.r * 0.75f, 0f)) { fizzle(w, -1); return }
        val n = grid.touching(w.x, w.y, w.r * 0.5f, w.id, wigglers)
        if (n < 0) return
        val o = wigglers[n / CAP]
        val nose = (o.newest - n % CAP + CAP) % CAP < 4
        if (nose && o.watts < w.watts && o.insulated <= 0f) fizzle(o, w.id) else fizzle(w, o.id) // nose to nose, the brighter one wins
    }

    /** Puts [w] out. What it was made of is left on the ground. */
    private fun fizzle(w: Wiggler, by: Int) {
        if (!w.alive) return
        val n = w.points; val left = (w.watts * DROPPED); val many = min(n, (left / 1.1f).toInt().coerceIn(6, 60))
        for (i in 0 until many) { val s = w.slot(i * n / many); drop(w.nx[s] + (random.nextFloat() - 0.5f) * 0.9f, w.ny[s] + (random.nextFloat() - 0.5f) * 0.9f, left / many, if (i % 3 == 2) w.skin.second else w.skin.main) }
        for (i in 0 until w.count) grid.remove(w.id * CAP + w.slot(i))
        w.count = 0; w.alive = false; w.hurry = false
        w.away = if (w.id == 0) AWAY_S else 2.5f + random.nextFloat() * 3f
        if (w.id == 0 && !show) {
            events.add(What.OUCH, w.x, w.y, by); lost++; lostTo = by
            if (lost >= fuses && phase == Phase.PLAYING) { phase = Phase.LOST; events.add(What.LOST, w.x, w.y) }
        } else {
            events.add(if (by == 0) What.CATCH else What.POP, w.x, w.y, w.id)
            if (by == 0) caught++
        }
    }

    // ---- Rings

    /** Closes a ring when the nose of [w] touches its own body. */
    private fun ring(w: Wiggler) {
        val reach = w.r * 1.5f + 0.1f; val n = w.points; var at = -1
        for (i in RING_FROM until n) { val s = w.slot(i); if (abs(w.nx[s] - w.x) < reach && abs(w.ny[s] - w.y) < reach && hypot(w.nx[s] - w.x, w.ny[s] - w.y) < reach) { at = i; break } }
        if (at < 0) { w.closed = false; return }
        if (w.closed) return
        w.closed = true
        var area = 0f; var lx = Float.MAX_VALUE; var ly = lx; var hx = -lx; var hy = -lx
        var p = w.slot(at)
        for (i in 0..at) { val s = w.slot(i); area += w.nx[p] * w.ny[s] - w.nx[s] * w.ny[p]; p = s; lx = min(lx, w.nx[s]); hx = max(hx, w.nx[s]); ly = min(ly, w.ny[s]); hy = max(hy, w.ny[s]) }
        area = abs(area) / 2
        if (area < LEAST_RING) return
        val mine = w.id == 0 && !show
        fun holds(x: Float, y: Float): Boolean {
            if (x < lx || x > hx || y < ly || y > hy) return false
            var inside = false; var a = w.slot(at)
            for (i in 0..at) { val b = w.slot(i); if ((w.ny[a] > y) != (w.ny[b] > y) && x < (w.nx[b] - w.nx[a]) * (y - w.ny[a]) / (w.ny[b] - w.ny[a]) + w.nx[a]) inside = !inside; a = b }
            return inside
        }
        var got = 0
        for (i in 0 until SPARKS) if (sWorth[i] > 0f && sTo[i] < 0 && holds(sx[i], sy[i])) { sTo[i] = w.id; sWorth[i] *= RING_BONUS; got++ }
        if (mine || w.temper == Temper.COILER) for (o in wigglers) if (o !== w && o.alive && o.insulated <= 0f && (o.id != 0 || level.district >= District.STATION && !level.endless) && holds(o.x, o.y)) { fizzle(o, w.id); got += 5 }
        if (mine) {
            rings++
            for (g in signs) if (!g.lit && holds(g.x, g.y) && covers(g, ::holds)) { g.lit = true; got += 9; events.add(What.SIGN, g.x, g.y, g.kind); burst(g.x, g.y, 6, 0.6f, 0xFFE04A) }
            for (m in moths) if (!m.caught && holds(m.x, m.y)) { m.caught = true; got += 5; events.add(What.MOTH, m.x, m.y) }
            boss?.let { b ->
                if (!b.out && holds(b.x, b.y)) {
                    got += 9
                    if (b.hit()) { events.add(if (b.out) What.BOSS_OUT else What.BOSS_HIT, b.x, b.y, b.hits); burst(b.x, b.y, 14, 0.9f, 0xFFB03A) } else events.add(What.BOSS_SAFE, b.x, b.y)
                }
                for (i in 0..1) if (b.copyThere[i] && holds(b.copyX[i], b.copyY[i])) { b.copyThere[i] = false; events.add(What.POP, b.copyX[i], b.copyY[i], -1) }
            }
        }
        if (mine || ringSince > 0.6f) {
            ringCount = at + 1; ringOwner = w.id; ringSince = 0f; ringArea = area
            for (i in 0..at) { val s = w.slot(i); ringX[i] = w.nx[s]; ringY[i] = w.ny[s] }
        }
        if (mine) events.add(What.RING, w.x, w.y, got)
    }

    /** A sign lights when nearly all of it is inside. */
    private inline fun covers(g: Sign, holds: (Float, Float) -> Boolean): Boolean { var n = 0; for (i in 0 until 8) { val a = i * PI.toFloat() / 4; if (holds(g.x + cos(a) * g.r * 0.8f, g.y + sin(a) * g.r * 0.8f)) n++ }; return n >= 7 }

    // ---- Small things

    private fun ambient() { val a = random.nextFloat() * 6.28f; val d = sqrt(random.nextFloat()) * (level.size - 1f); drop(cos(a) * d, sin(a) * d, SMALL_SPARK, COLOURS[random.nextInt(COLOURS.size)]) }
    private fun burst(x: Float, y: Float, n: Int, worth: Float, colour: Int) = repeat(n) { val a = random.nextFloat() * 6.28f; val d = 1f + random.nextFloat() * 3.5f; drop(x + cos(a) * d, y + sin(a) * d, worth, colour) }

    private fun drop(x: Float, y: Float, worth: Float, colour: Int) {
        var i = nextSpark; var tries = 0
        while (sWorth[i] > 0f && tries++ < SPARKS) i = (i + 1) % SPARKS
        nextSpark = (i + 1) % SPARKS
        if (sWorth[i] == SMALL_SPARK) small--
        val d = hypot(x, y); val k = if (d > level.size - 0.6f) (level.size - 0.6f) / d else 1f
        sx[i] = x * k; sy[i] = y * k; sWorth[i] = worth; sColour[i] = colour; sTo[i] = -1; sAge[i] = 0f
        if (worth == SMALL_SPARK) small++
    }

    private fun take(w: Wiggler, i: Int) {
        val worth = sWorth[i]
        if (worth == SMALL_SPARK || worth == SMALL_SPARK * RING_BONUS) small--
        w.watts += worth; w.gulp = 1f; sWorth[i] = 0f; sTo[i] = -1
        if (w.id == 0) events.add(if (worth > 0.55f) What.BIG else What.SPARK, sx[i], sy[i], sColour[i])
    }

    private fun eat(w: Wiggler, dt: Float) {
        val reach = if (w.magnet > 0f) 6.5f else 1.5f + w.r; val mouth = w.r + 0.35f
        for (i in 0 until SPARKS) {
            if (sWorth[i] <= 0f || sTo[i] >= 0) continue
            val dx = w.x - sx[i]; val dy = w.y - sy[i]
            if (abs(dx) > reach || abs(dy) > reach) continue
            val d = hypot(dx, dy)
            if (d < mouth) take(w, i) else if (d < reach && sAge[i] > 0.25f) { val v = 13f * (1f - d / reach * 0.7f) * dt; sx[i] += dx / d * v; sy[i] += dy / d * v }
        }
    }

    private fun flySparks(dt: Float) {
        for (i in 0 until SPARKS) {
            if (sWorth[i] <= 0f) continue
            sAge[i] += dt
            val to = sTo[i]; if (to < 0) continue
            val w = wigglers[to]
            if (!w.alive) { sTo[i] = -1; continue }
            val dx = w.x - sx[i]; val dy = w.y - sy[i]; val d = hypot(dx, dy)
            if (d < 0.8f) take(w, i) else { val v = min(d, FLY * dt); sx[i] += dx / d * v; sy[i] += dy / d * v }
        }
    }

    fun bolt(x: Float, y: Float, way: Float, fast: Float) { val i = nextBolt; nextBolt = (i + 1) % BOLTS; bx[i] = x; by[i] = y; bdx[i] = cos(way) * fast; bdy[i] = sin(way) * fast; bLeft[i] = 3.4f }

    /** A bolt knocks some of the light out of whoever it hits, and puts out who has little. */
    private fun flyBolts(dt: Float) {
        if (boss == null) return
        for (i in 0 until BOLTS) {
            if (bLeft[i] <= 0f) continue
            bLeft[i] -= dt; bx[i] += bdx[i] * dt; by[i] += bdy[i] * dt
            if (hypot(bx[i], by[i]) > level.size) { bLeft[i] = 0f; continue }
            for (w in wigglers) {
                if (!w.alive || w.insulated > 0f || hypot(w.x - bx[i], w.y - by[i]) > w.r + 0.35f) continue
                bLeft[i] = 0f
                if (w.watts < 14f) fizzle(w, -1) else { val gone = w.watts * 0.35f; w.watts -= gone; w.insulated = 1.2f; burst(w.x, w.y, 8, gone * 0.6f / 8, w.skin.main); events.add(What.BOSS_SAFE, w.x, w.y) }
                break
            }
        }
    }

    private fun flutter(dt: Float) {
        for (m in moths) {
            m.since += dt; if (m.caught) continue
            m.flap += dt * 14
            val dx = m.x - player.x; val dy = m.y - player.y; val d = hypot(dx, dy); val scared = player.alive && d < 3.9f
            val mid = atan2(-m.y, -m.x); val rim = hypot(m.x, m.y) > level.size - 3f
            val way = if (rim) mid + (if (scared) 0.7f else 0f) else if (scared) atan2(dy, dx) + 0.5f * sin(m.since * 2) else m.heading + (random.nextFloat() - 0.5f) * 6 * dt * 8
            m.heading = wrap(m.heading + wrap(way - m.heading) * min(1f, dt * 5))
            val v = if (scared) 3.9f else 1.3f; m.x += cos(m.heading) * v * dt; m.y += sin(m.heading) * v * dt
        }
    }

    private fun pickUp(dt: Float) {
        for (b in bulbs) {
            if (!b.there) {
                b.wait -= dt
                if (b.wait <= 0f) { val a = random.nextFloat() * 6.28f; val d = sqrt(random.nextFloat()) * (level.size - 4); b.x = cos(a) * d; b.y = sin(a) * d; b.kind = BulbKind.entries[random.nextInt(min(3, 1 + level.district.ordinal + if (level.endless) 2 else 0))]; b.there = true }
                continue
            }
            for (w in wigglers) if (w.alive && hypot(w.x - b.x, w.y - b.y) < w.r + 0.95f) {
                b.there = false; b.wait = 9f + random.nextFloat() * 6
                when (b.kind) { BulbKind.MAGNET -> w.magnet = 9f; BulbKind.RUBBER -> w.insulated = max(w.insulated, 7f); BulbKind.SURGE -> w.surge = 7f }
                if (w.id == 0) events.add(What.BULB, b.x, b.y, b.kind.ordinal)
                break
            }
        }
    }

    companion object {
        /** The gases in the tubes: what sparks are made of. */
        val COLOURS = intArrayOf(0xFF2E88, 0x19E3FF, 0xB6FF2E, 0xFF8A1F, 0xB45CFF, 0xFFE04A)
    }
}
