package io.github.realmrlogan.tanglewick.play

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

const val HEARTS = 3
const val HEARTS_MOST = 5
const val SATCHEL_MOST = 3
const val SAFE_S = 2.2f // after a bump
const val JUMP_S = 0.42f
const val FEATHER_S = 6f; const val MAGNET_S = 10f; const val COMPASS_S = 12f
const val CLOAK_S = 6f; const val PIE_S = 6f; const val BELL_S = 4f
const val SLOW_S = 1.4f
private const val TRAIL_S = 11f // how long a sniffer can follow footprints
const val TIDE_OUT = 8f; const val TIDE_IN = 5f
const val VENT_REST = 2.4f; const val VENT_GLOW = 1.1f; const val VENT_BURST = 0.8f
const val PAD_DOWN_S = 5f
const val CHEST_COINS = 15

enum class Event { COIN, RUNE, GATE, CHEST, SPECIAL, BOOST, HEART, JUMP, CLOAK, PIE, BELL, BUMP, POP, SPOTTED, RAM, CRASH, HORN, THROW, SPLAT, SMASH, BURST, WHIRL, SINK, WAKE, CLEAR, LOST }

/** What happened since the drawing last looked: a sound and a puff each. Never grows. */
class Events {
    private val what = arrayOfNulls<Event>(32); private val where = IntArray(32); var size = 0; private set
    fun add(e: Event, i: Int) { if (size < what.size) { what[size] = e; where[size++] = i } }
    fun what(k: Int) = what[k]!!
    fun where(k: Int) = where[k]
    fun clear() { size = 0 }
}

/** Snowballs in the air; a few at most. */
class Ball { var live = false; var x = 0f; var y = 0f; var d = 0 }

/**
 * One maze being played. Gather the runes, reach the gate, and stay away from the orcs. Nothing here is made while it runs.
 * [satchel] is how many of each special Wick carries, by [Special]'s place.
 */
class Run(val level: Level, satchel: IntArray = IntArray(4), startHearts: Int = HEARTS, val maze: Maze = makeMaze(level)) {
    val satchel = satchel.copyOf()
    val events = Events()
    var time = 0f; private set
    var hearts = startHearts; private set
    var coins = 0; private set
    var chest = false; private set
    val got = BooleanArray(maze.runes.size)
    var found = 0; private set
    val gateOpen get() = found == maze.runes.size
    var cleared = false; private set
    val over get() = cleared || hearts <= 0
    var bumps = 0; private set

    val wick = Walker(maze, maze.start)
    val orcs = ArrayList<Orc>()
    private val spares = ArrayList<Orc>() // the last warden's gliders, one for each rune
    val balls = Array(6) { Ball() }
    val specials = IntArray(maze.size) { maze.specials[it]?.ordinal ?: -1 }
    val boosts = IntArray(maze.size) { maze.boosts[it]?.ordinal ?: -1 }
    val coin = maze.coin.copyOf()
    val lit = BooleanArray(maze.size) // crystals
    val rubble = BooleanArray(maze.size)
    /** Goes up when a wall falls, so that the drawing knows. */
    var walls = 0; private set

    var safe = 0f; private set
    var feather = 0f; private set; var magnet = 0f; private set; var compass = 0f; private set; var cloak = 0f; private set; var slow = 0f; private set
    var bubble = false; private set
    var pie = -1; private set; var pieLeft = 0f; private set
    /** Jumping: how long since take-off, or negative. */
    var air = -1f; private set
    private var fromX = 0f; private var fromY = 0f; private var landing = 0
    var whirled = 9f; private set // since the last whirlwind
    val padDown = FloatArray(maze.size) // seconds until a sunk lily pad is back
    private val beat = FloatArray(maze.size) { seedOf(it, 7).rem(1000) / 1000f * (VENT_REST + VENT_GLOW + VENT_BURST) }

    // What the finger wants: a way, a second best, and whether it has let go but Wick should walk on.
    private var want = -1; private var second = -1; private var coast = false

    private val rng = Random(level.seed + 1)
    private val toWick = Field(maze.size); private val toGoal = Field(maze.size)
    private val seen = FloatArray(maze.size) { -99f } // when Wick was last on each tile
    private var before = -1

    init {
        val own = level.world.kind
        for ((k, i) in maze.orcs.withIndex()) {
            val warden = level.warden && k == 0
            var kind = when { warden -> own; k == (if (level.warden) 1 else 0) || rng.nextFloat() < 0.42f -> own; else -> Kind.entries[rng.nextInt(level.world.ordinal + 1)] }
            if (!warden && kind != Kind.GRUNT && orcs.count { it.kind == kind && !it.warden } >= when (kind) { Kind.SMASHER, Kind.TOOTER -> 1; Kind.GLIDER, Kind.CHUCKER -> 2; else -> 3 }) kind = Kind.GRUNT
            orcs += Orc(maze, i, kind, warden).apply { if (warden) be(Mood.SLEEP, 3f) else rest = rng.nextFloat() * 2 }
        }
        repeat(if (level.warden && level.world.kind == Kind.GLIDER) maze.runes.size else 0) { spares += Orc(maze, maze.gate, Kind.GLIDER) }
        lookAround()
    }

    // ---- What the player does

    /** The finger points [d], and a little [other]; -1 when it lifts. A quick [flick] walks on to the next junction. */
    fun steer(d: Int, other: Int = -1) { want = d; second = other; coast = false }
    fun flick(d: Int) { want = d; second = -1; coast = true }

    val x get() = if (air >= 0) fromX + (maze.x(landing) - fromX) * (air / JUMP_S) else wick.x
    val y get() = if (air >= 0) fromY + (maze.y(landing) - fromY) * (air / JUMP_S) else wick.y
    val moving get() = air < 0 && wick.going
    val hidden get() = cloak > 0 || (maze.ground[wick.on] == Ground.GRASS && air < 0)

    /** Where a jump would land: over the wall Wick faces, or else any wall beside, or else two tiles on. -1 if nowhere. */
    fun landing(): Int {
        val i = wick.on; val first = if (want >= 0) want else wick.face
        for (over in 0..1) for (k in 0..3) {
            val d = (first + intTurn(k)) % 4; val n = i + maze.step[d]
            if (!maze.inner(n) || maze.open[n] == (over == 0)) continue
            val far = n + maze.step[d]
            if (maze.open[far] && canStand(far)) return far
        }
        return -1
    }
    private fun intTurn(k: Int) = when (k) { 0 -> 0; 1 -> 1; 2 -> 3; else -> 2 }

    fun canUse(s: Special) = !over && satchel[s.ordinal] > 0 && air < 0 && when (s) { Special.BOOTS -> landing() >= 0; Special.PIE -> pie < 0; else -> true }

    fun use(s: Special): Boolean {
        if (!canUse(s)) return false
        satchel[s.ordinal]--
        val i = wick.on
        when (s) {
            Special.BOOTS -> { landing = landing(); fromX = wick.x; fromY = wick.y; air = 0f; val dx = maze.x(landing) - maze.x(i); val dy = maze.y(landing) - maze.y(i); wick.face = if (dx > 0) 1 else if (dx < 0) 3 else if (dy > 0) 2 else 0; events.add(Event.JUMP, i) }
            Special.CLOAK -> { cloak = CLOAK_S; events.add(Event.CLOAK, i) }
            Special.PIE -> { pie = i; pieLeft = PIE_S; events.add(Event.PIE, i) }
            Special.BELL -> { for (k in orcs.indices) orcs[k].run { be(Mood.SLEEP, if (warden) BELL_S * 0.6f else BELL_S); keen = 0f }; events.add(Event.BELL, i) }
        }
        return true
    }

    // ---- The ground

    /** 0 when the tide is out, 1 when it's in, and between as it turns. */
    val tide: Float get() { val t = time % (TIDE_OUT + TIDE_IN); return if (t < TIDE_OUT - 1) 0f else if (t < TIDE_OUT) t - (TIDE_OUT - 1) else if (t < TIDE_OUT + TIDE_IN - 1) 1f else TIDE_OUT + TIDE_IN - t }
    fun flooded(i: Int) = maze.ground[i] == Ground.TIDE && tide > 0.6f
    /** 0 resting, 1 glowing, 2 bursting. */
    fun vent(i: Int): Int { val t = (time + beat[i]) % (VENT_REST + VENT_GLOW + VENT_BURST); return if (t < VENT_REST) 0 else if (t < VENT_REST + VENT_GLOW) 1 else 2 }
    fun canStand(i: Int) = padDown[i] <= 0
    private fun orcCan(i: Int) = padDown[i] <= 0 && !flooded(i) && !(maze.ground[i] == Ground.VENT && vent(i) == 2)

    // ---- Time

    fun step(dt: Float) {
        if (over) return
        time += dt
        safe = max(0f, safe - dt); feather = max(0f, feather - dt); magnet = max(0f, magnet - dt); compass = max(0f, compass - dt); cloak = max(0f, cloak - dt); slow = max(0f, slow - dt); whirled += dt
        if (pie >= 0) { pieLeft -= dt; if (pieLeft <= 0) pie = -1 }
        for (i in padDown.indices) if (padDown[i] > 0) padDown[i] -= dt
        moveWick(dt)
        if (over) return
        for (k in orcs.indices) { orcs[k].let { moveOrc(it, dt); touch(it) }; if (over) return }
        moveBalls(dt)
        if (magnet > 0) pull()
        val i = wick.on
        if (air < 0 && maze.ground[i] == Ground.VENT && vent(i) == 2) bump(null)
    }

    val speed: Float get() = WICK * (if (feather > 0) 1.5f else 1f) * (if (slow > 0) 0.55f else 1f) * when { maze.ground[wick.on] == Ground.QUICK -> 0.6f; flooded(wick.on) -> 0.66f; maze.ground[wick.on] == Ground.ICE -> 1.25f; else -> 1f }

    private fun moveWick(dt: Float) {
        if (air >= 0) {
            air += dt
            if (air >= JUMP_S) { air = -1f; wick.put(landing); arrive() }
            return
        }
        // Turning right round needn't wait for the next tile, except on ice.
        if (wick.going && want == back(wick.face) && maze.ground[wick.on] != Ground.ICE && canStand(wick.tile)) { wick.turnBack(); before = wick.face }
        wick.walk(speed * dt, { arrive() }) { if (over || air >= 0) -1 else nextWay() }
    }

    private fun can(d: Int) = d >= 0 && maze.open[wick.tile + maze.step[d]] && canStand(wick.tile + maze.step[d])

    private fun nextWay(): Int {
        val on = before >= 0 // still walking, rather than standing
        val ahead = if (on) before else -1
        if (ahead >= 0 && maze.ground[wick.tile] == Ground.ICE && can(ahead)) return ahead.also { before = it }
        var d = -1
        if (want >= 0) {
            if (coast && on && maze.ways(wick.tile) > 2) { want = -1; coast = false }
            else if (coast && on && !can(ahead)) { for (k in 0..3) if (k != back(ahead) && can(k)) d = k; if (d >= 0) want = d }
            else d = when { can(want) -> want; can(second) -> second; can(ahead) -> ahead; else -> -1 }
        }
        if (want >= 0 && d < 0 && !coast) wick.face = want
        before = d
        return d
    }

    /** Wick reached the middle of a tile. */
    private fun arrive() {
        val i = wick.tile
        if (wick.face != before) before = wick.face
        lookAround()
        if (coin[i]) { coin[i] = false; coins++; events.add(Event.COIN, i) }
        for (k in maze.runes.indices) if (maze.runes[k] == i && !got[k]) {
            got[k] = true; found++; events.add(Event.RUNE, i)
            if (gateOpen) events.add(Event.GATE, maze.gate)
            if (level.warden) for (n in orcs.indices) if (orcs[n].warden && orcs[n].mood == Mood.SLEEP) orcs[n].be(Mood.STROLL)
            if (spares.isNotEmpty()) orcs += spares.removeAt(spares.lastIndex)
        }
        if (specials[i] >= 0 && satchel[specials[i]] < SATCHEL_MOST) { satchel[specials[i]]++; specials[i] = -1; events.add(Event.SPECIAL, i) }
        if (boosts[i] >= 0) {
            val b = Boost.entries[boosts[i]]
            if (b != Boost.HEART || hearts < HEARTS_MOST) { boosts[i] = -1; events.add(if (b == Boost.HEART) Event.HEART else Event.BOOST, i) }
            when (b) { Boost.FEATHER -> feather = FEATHER_S; Boost.BUBBLE -> bubble = true; Boost.MAGNET -> magnet = MAGNET_S; Boost.COMPASS -> compass = COMPASS_S; Boost.HEART -> if (hearts < HEARTS_MOST) hearts++ }
        }
        if (i == maze.chest && !chest) { chest = true; coins += CHEST_COINS; events.add(Event.CHEST, i) }
        if (i == maze.gate && gateOpen) { cleared = true; events.add(Event.CLEAR, i) }
        if (maze.twin[i] >= 0 && whirled > 1.2f && !over) { events.add(Event.WHIRL, i); wick.put(maze.twin[i]); whirled = 0f; before = -1; lookAround(); events.add(Event.WHIRL, wick.tile) }
    }

    /** What changes as Wick comes to a tile: how far everything is, the footprints, the pad left behind and the crystals near. */
    private fun lookAround() {
        val i = wick.tile
        val last = i - maze.step[wick.face]
        if (last in 0 until maze.size && maze.open[last] && maze.ground[last] == Ground.PAD && padDown[last] <= 0 && whirled != 0f && time > 0) { padDown[last] = PAD_DOWN_S; events.add(Event.SINK, last) }
        toWick.clear(); toWick.from(i); toWick.spread(maze) { orcCan(it) }
        if (maze.ground[i] != Ground.TIDE && maze.ground[i] != Ground.PAD) seen[i] = time
        for (k in maze.crystals.indices) { val c = maze.crystals[k]; if (!lit[c] && abs(maze.x(c) - maze.x(i)) + abs(maze.y(c) - maze.y(i)) <= 2) lit[c] = true }
    }

    private fun pull() {
        val cx = maze.x(wick.on); val cy = maze.y(wick.on)
        for (y in max(1, cy - 3)..minOf(maze.h - 2, cy + 3)) for (x in max(1, cx - 3)..minOf(maze.w - 2, cx + 3)) {
            val i = maze.at(x, y)
            if (coin[i] && hypot(x - this.x, y - this.y) < 3.2f) { coin[i] = false; coins++; events.add(Event.COIN, i) }
        }
    }

    // ---- Bumps

    private fun touch(o: Orc) {
        if (air >= 0 || cloak > 0 || safe > 0 || o.mood == Mood.SLEEP || o.mood == Mood.LAUGH || o.mood == Mood.DIZZY || o.mood == Mood.EAT) return
        if (hypot(o.px - x, o.py - y) < if (o.warden) 0.85f else 0.62f) bump(o)
    }

    private fun bump(o: Orc?) {
        if (safe > 0) return
        safe = SAFE_S
        o?.be(Mood.LAUGH, if (o.warden) 1.6f else 2f)
        if (bubble) { bubble = false; events.add(Event.POP, wick.on); return }
        hearts--; bumps++
        events.add(Event.BUMP, wick.on)
        if (hearts <= 0) events.add(Event.LOST, wick.on)
    }

    private fun moveBalls(dt: Float) {
        for (b in balls) {
            if (!b.live) continue
            b.x += DX[b.d] * 7.5f * dt; b.y += DY[b.d] * 7.5f * dt
            val i = maze.at(Math.round(b.x), Math.round(b.y))
            if (!maze.open[i]) { b.live = false; events.add(Event.SPLAT, i); continue }
            if (air < 0 && safe <= 0 && hypot(b.x - x, b.y - y) < 0.6f) {
                b.live = false; events.add(Event.SPLAT, wick.on)
                if (bubble) { bubble = false; events.add(Event.POP, wick.on) } else slow = SLOW_S
            }
        }
    }

    // ---- The orcs

    /** The way from [i] straight along a lane to Wick, or -1 if a wall, a corner, the distance or some grass is between. */
    private fun sight(i: Int, far: Int): Int {
        val j = wick.on; val dx = maze.x(j) - maze.x(i); val dy = maze.y(j) - maze.y(i)
        val n = abs(dx) + abs(dy)
        if (cloak > 0 || (dx != 0 && dy != 0) || n > far || (hidden && n > 1)) return -1
        val d = if (dx > 0) 1 else if (dx < 0) 3 else if (dy > 0) 2 else 0
        var k = i
        repeat(n) { k += maze.step[d]; if (!maze.open[k]) return -1 }
        return d
    }

    private fun moveOrc(o: Orc, dt: Float) {
        o.rest = max(0f, o.rest - dt); o.stride += dt
        if (o.left > 0) {
            o.left -= dt
            if (o.left > 0 && o.mood != Mood.DASH) return
            if (o.left <= 0) finish(o)
        }
        if (o.floats) { glide(o, dt); return }
        val there = o.on
        // Pie first.
        if (pie >= 0 && o.mood != Mood.DASH) {
            if (there == pie || hypot(o.x - maze.x(pie), o.y - maze.y(pie)) < 0.8f) { o.be(Mood.EAT, if (o.warden) minOf(2.5f, pieLeft) else pieLeft); if (o.warden) pie = -1; return }
            if (abs(maze.x(pie) - maze.x(there)) + abs(maze.y(pie) - maze.y(there)) <= 11) { o.goal = pie; o.keen = pieLeft; o.saw = false; go(o, level.chase, dt); return }
        }
        val d = sight(there, if (o.warden) 12 else level.sight)
        if (d >= 0 && o.mood != Mood.DASH && !o.warden) {
            if (!o.saw && o.mood != Mood.CHASE) { events.add(Event.SPOTTED, there); o.saw = true; o.goal = wick.on; o.keen = 3f; if (o.kind == Kind.GRUNT || o.kind == Kind.LURKER || o.kind == Kind.SNIFFER || o.kind == Kind.SMASHER) { o.be(Mood.WIND_UP, 0.4f); return } }
            o.goal = wick.on; o.keen = 2.6f
        } else if (d < 0) o.saw = o.saw && o.keen > 0
        // A trick, if it has one and is standing on a tile.
        if (d >= 0 && o.rest <= 0 && !o.going && o.mood != Mood.DASH) {
            val n = abs(maze.x(wick.on) - maze.x(o.tile)) + abs(maze.y(wick.on) - maze.y(o.tile))
            when (o.kind) {
                Kind.RAMMER -> if (n >= 2) { o.face = d; o.be(Mood.WIND_UP, if (o.warden) 0.55f else 0.7f); events.add(Event.RAM, o.tile); return }
                Kind.TOOTER -> { o.face = d; o.be(Mood.BLOW, 0.9f); events.add(Event.HORN, o.tile); return }
                Kind.CHUCKER -> if (n in 2..9) { o.face = d; o.be(Mood.THROW, 0.45f); return }
                else -> Unit
            }
        }
        if (o.mood == Mood.DASH) {
            o.walk(WICK * 2f * dt, { }) { if (maze.open[o.tile + maze.step[o.face]] && orcCan(o.tile + maze.step[o.face])) o.face else -1 }
            if (!o.going) { o.be(Mood.DIZZY, if (o.warden) 1.3f else 1.8f); o.rest = 2.5f; events.add(Event.CRASH, o.tile) }
            return
        }
        o.keen = max(0f, o.keen - dt)
        if (o.warden) { o.mood = Mood.CHASE; go(o, level.hunt(found.toFloat() / maze.runes.size), dt); return }
        val chasing = o.keen > 0
        o.mood = if (chasing) (if (d >= 0) Mood.CHASE else Mood.LOOK) else Mood.STROLL
        go(o, if (chasing) level.chase * pace(o.kind) else level.stroll, dt)
    }

    private fun pace(k: Kind) = when (k) { Kind.RAMMER -> 0.8f; Kind.TOOTER, Kind.CHUCKER -> 0.85f; Kind.SNIFFER -> 0.9f; Kind.SMASHER -> 0.8f; else -> 1f }

    /** A mood ran out. */
    private fun finish(o: Orc) {
        when (o.mood) {
            Mood.WIND_UP -> if (o.kind == Kind.RAMMER && o.rest <= 0 && !o.going) { o.be(Mood.DASH); o.rest = 3f } else o.be(Mood.CHASE)
            Mood.BLOW -> {
                for (k in orcs.indices) { val p = orcs[k]; if (p !== o && !p.floats && p.left <= 0) { p.goal = wick.on; p.keen = 6f } }
                o.goal = wick.on; o.keen = 4f; o.rest = 9f; o.be(Mood.CHASE)
            }
            Mood.THROW -> {
                for (b in balls) if (!b.live) { b.live = true; b.d = o.face; b.x = maze.x(o.tile) + DX[o.face] * 0.6f; b.y = maze.y(o.tile) + DY[o.face] * 0.6f; events.add(Event.THROW, o.tile); break }
                o.rest = if (o.warden) 2.6f else 4.5f; o.be(Mood.CHASE)
            }
            Mood.SMASH -> { val i = o.tile + maze.step[o.face]; if (!maze.open[i]) { maze.open[i] = true; rubble[i] = true; walls++; o.walls++; events.add(Event.SMASH, i); lookAroundOnly() }; o.be(Mood.CHASE); o.rest = 2f }
            Mood.SLEEP -> { if (o.warden) events.add(Event.WAKE, o.tile); o.be(Mood.STROLL) }
            else -> o.be(Mood.STROLL)
        }
    }
    private fun lookAroundOnly() { toWick.clear(); toWick.from(wick.on); toWick.spread(maze) { orcCan(it) } }

    private fun go(o: Orc, speed: Float, dt: Float) {
        if (o.going && !orcCan(o.tile + maze.step[o.face]) && o.part < 0.5f) o.turnBack() // the tide, a pad or a flame got there first
        val v = speed * if (maze.ground[o.on] == Ground.QUICK) 0.6f else 1f
        o.walk(v * dt, { }) { if (o.left > 0) -1 else choose(o) }
    }

    /** Which way an orc turns. */
    private fun choose(o: Orc): Int {
        val i = o.tile
        if (o.kind == Kind.SMASHER && (o.keen > 0 || o.warden) && o.rest <= 0 && o.walls < (if (o.warden) 14 else 5) && cloak <= 0 && pie < 0) {
            // Straight at Wick, through a wall if that's shorter by a good way.
            val dx = maze.x(wick.on) - maze.x(i); val dy = maze.y(wick.on) - maze.y(i)
            val d = if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)
            val n = i + maze.step[d]
            if (maze.inner(n) && !maze.open[n] && maze.x(n) % 2 != maze.y(n) % 2 && toWick.dist[i] > abs(dx) + abs(dy) + 5) { o.face = d; o.be(Mood.SMASH, if (o.warden) 0.7f else 1.1f); return -1 }
        }
        val hunts = o.warden && (cloak <= 0)
        if (o.kind == Kind.SNIFFER && o.keen <= 0 && !hunts) {
            // The freshest footprint beside it, if it's fresher than the one underfoot.
            var best = -1; var at = max(seen[i], time - TRAIL_S)
            for (d in 0..3) { val n = i + maze.step[d]; if (maze.open[n] && orcCan(n) && seen[n] > at) { at = seen[n]; best = d } }
            if (best >= 0) { o.mood = Mood.LOOK; return best }
        }
        if (hunts || (o.kind == Kind.LURKER && toWick.dist[i] in 2..(if (o.keen > 0) 40 else 9) && !hidden)) {
            // A lurker goes for the tile Wick will be on, unless it's close enough to just grab.
            if (o.kind != Kind.LURKER || toWick.dist[i] < 4) return down(o, toWick)
            var ahead = wick.on; repeat(4) { val n = ahead + maze.step[wick.face]; if (maze.open[n]) ahead = n }
            toGoal.clear(); toGoal.from(ahead); toGoal.spread(maze) { orcCan(it) }
            return down(o, toGoal)
        }
        if (o.keen > 0) {
            if (i == o.goal) o.keen = minOf(o.keen, 0.01f)
            else if (o.goal == wick.on || o.goal == wick.tile) return down(o, toWick)
            else { toGoal.clear(); toGoal.from(o.goal); toGoal.spread(maze) { orcCan(it) }; return down(o, toGoal) }
        }
        return wander(o)
    }

    /** One step nearer whatever [f] was measured from. Orcs on the same tile's heels take another way round now and then. */
    private fun down(o: Orc, f: Field): Int {
        var best = -1; var at = FAR; var other = -1; var next = FAR
        for (d in 0..3) {
            val n = o.tile + maze.step[d]
            if (!maze.open[n] || !orcCan(n)) continue
            val far = f.dist[n]
            if (far < at) { other = best; next = at; best = d; at = far } else if (far < next) { other = d; next = far }
        }
        if (at >= FAR) return wander(o)
        if (other >= 0 && !o.warden && next < at + 8 && at > 3) {
            val n = o.tile + maze.step[best]
            for (k in orcs.indices) { val p = orcs[k]; if (p !== o && !p.floats && (p.tile == n || p.on == n) && (o.tile + time.toInt()) % 3 != 0) return other }
        }
        return best
    }

    private fun wander(o: Orc): Int {
        var n = 0; var pick = -1; var near = -1; var at = FAR
        for (d in 0..3) {
            val t = o.tile + maze.step[d]
            if (!maze.open[t] || !orcCan(t) || d == back(o.face)) continue
            n++
            if (rng.nextInt(n) == 0) pick = d
            if (toWick.dist[t] < at) { at = toWick.dist[t]; near = d }
        }
        if (near >= 0 && rng.nextFloat() < level.nose) return near
        if (pick >= 0) return pick
        val b = back(o.face); val t = o.tile + maze.step[b]
        return if (maze.open[t] && orcCan(t)) b else -1
    }

    private fun glide(o: Orc, dt: Float) {
        val tx: Float; val ty: Float
        if (pie >= 0) {
            tx = maze.x(pie).toFloat(); ty = maze.y(pie).toFloat()
            if (hypot(tx - o.fx, ty - o.fy) < 0.5f) { o.be(Mood.EAT, pieLeft); return }
        } else if (hidden) { tx = maze.x(maze.gate).toFloat(); ty = maze.y(maze.gate).toFloat() } else { tx = x; ty = y }
        val dx = tx - o.fx; val dy = ty - o.fy; val n = max(0.01f, hypot(dx, dy)); val v = WICK * (0.30f + 0.10f * level.hard) * (1 - level.help) * dt
        // Drifts from side to side, so it's never quite where it was heading.
        val sway = kotlin.math.sin(o.stride * 1.7f) * 0.7f
        o.fx = (o.fx + (dx / n - dy / n * sway) * v).coerceIn(1f, maze.w - 2f); o.fy = (o.fy + (dy / n + dx / n * sway) * v).coerceIn(1f, maze.h - 2f)
        o.mood = Mood.CHASE; o.face = if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 3) else (if (dy > 0) 2 else 0)
    }

    /** The nearest thing still to reach: a rune, or the gate once they're all found. */
    fun nextGoal(): Int {
        if (gateOpen) return maze.gate
        var best = -1
        for (k in got.indices) if (!got[k] && (best < 0 || toWick.dist[maze.runes[k]] < toWick.dist[best])) best = maze.runes[k]
        return best
    }
}
