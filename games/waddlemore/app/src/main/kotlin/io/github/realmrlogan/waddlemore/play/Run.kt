package io.github.realmrlogan.waddlemore.play

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val STEP_S = 1f / 60
private const val AHEAD = 30f         // things are put on the road this far ahead
private const val SETTLE = 1.4f       // a duck looks this far ahead for the way round something
private const val STEER = 10f         // how fast the flock can cross the road, units a second
private const val DASH = 1.9f         // how much faster it goes once the player has chosen
private const val RUSH_S = 6f         // and after three good choices in a row
private const val RUSH_AT = 3
private const val LINGER_S = 8f
private const val BOUNCE = 11f         // how fast a wrong number is sent back, units a second
private const val AGAIN = 6f          // where it starts again, before the gate
private const val WAIT = 5.2f         // from a gate to what it is for
private const val JOIN_S = 0.9f       // new ducks have all joined in after this long
private const val FIRST_X = 6f        // where the first thing on a road is
private const val CHARGE_S = 0.9f
private const val BOSS_AWAY = 9.5f
/** Ducks to a row at home: one row is one ten. */
const val TEN = 10
const val TEN_GAP = 0.78f

/**
 * One road: the flock, what is on the way, and the sums. Nothing here knows about the screen.
 * [aim] is where the player wants the flock to be, across the road.
 */
class Run(val road: Road, val learner: Learner, private val tries: Int = 0, seed: Int = 1, val flock: Flock = Flock.DUCK) {
    private val random = Random(seed)
    /** The things on a road lie the same every time. */
    private val laid = Random(road.index * 71 + if (road.endless) seed else 5)
    private val sums = Sums(random)

    var time = 0f; private set
    var x = 0f; private set
    var y = 0f; private set
    var aim = 0f; set(v) { field = v.coerceIn(-ROAD + 0.4f, ROAD - 0.4f); if (gate != null && abs(v - shownAt) > 0.5f) steered = true; still = 0f }
    /** How many ducks there are. */
    var n = learner.stage.start; private set
    /** How many of them have got here: new ones come in one after another. */
    var out = 0; private set
    val dx = FloatArray(MOST); val dy = FloatArray(MOST)
    /** For each duck: a number of its own from 0 to 1, and how long ago it came. */
    val own = FloatArray(MOST) { (it * 0.618034f) % 1f }; val age = FloatArray(MOST)
    private var joining = 0f

    val gates = ArrayList<Gate>(); val tests = ArrayList<Test>(); val bands = ArrayList<Band>(); val bars = ArrayList<Bar>(); val movers = ArrayList<Mover>(); val loose = ArrayList<Loose>()
    var boss: Boss? = null; private set
    /** The gate that is being looked at. */
    var gate: Gate? = null; private set
    private var shownAt = 0f; private var steered = false; private var still = 0f
    /** The player has chosen, or tapped to go on. */
    var hurry = false; private set

    private var piece = 0; private var front = FIRST_X; private var nestNo = 0; private var round = 0; private var tested = road.index
    /** How far the road goes, once it's known. */
    var homeX = Float.MAX_VALUE; private set
    /** Seconds since the flock got home. */
    var homeFor = -1f; private set
    var speed = 0f; private set
    /** Seconds left of a rush: fast, and nothing can stop it. */
    var rush = 0f; private set
    /** Good choices in a row, up to a rush. */
    var row = 0; private set
    private var clash = 0f

    /** Set while the flock bounces back from a wall that wanted another number. */
    var back: Gate? = null; private set

    /** Walls and bridges, and how many of them got their number the first time. */
    var asked = 0; private set
    var smart = 0; private set
    var eggs = 0; private set
    var lost = 0; private set
    var over = false; private set
    var won = false; private set
    var paid = false
    val far get() = x.toInt()
    val total = road.pieces.count { it == Piece.GATE || it == Piece.NEST }
    /** Gates and tests gone by. */
    var done = 0; private set
    val stars get() = if (!won) 0 else 1 or (if (road.nests > 0 && eggs == (1 shl road.nests) - 1) 2 else 0) or if (asked - smart <= 1) 4 else 0

    private val events = ArrayList<Event>()
    private fun tell(what: What, x: Float = this.x, y: Float = this.y, n: Int = 0) { if (events.size < 40) events += Event(what, x, y, n) }
    fun eachEvent(see: (Event) -> Unit) { for (i in events.indices) see(events[i]); events.clear() }

    init { if (road.calm) n = 26; out = n; val s = spread(); for (i in 0 until n) { dx[i] = slotX(i, s); dy[i] = slotY(i, s); age[i] = 9f } }

    /** Go on to the gate without waiting. */
    fun go() { if (gate != null) hurry = true }

    // ---- Where the ducks walk: in an oval behind the leader, longer when there are more

    private fun spread() = GAP * if (n <= 50) 1f else (50f / n).pow(0.36f)
    /** Half of the oval across the road. */
    private fun wide(s: Float) = min(s * sqrt(n.toFloat()) + 0.1f, ROAD * 0.80f)
    /** How far the flock reaches behind the leader. */
    val tail: Float get() { val s = spread(); return 2 * s * s * n / wide(s) }
    private fun slotX(i: Int, s: Float): Float { val r = sqrt((i + 0.4f) / n); val ax = s * s * n / wide(s); return -ax + r * ax * cos(i * GOLDEN) }
    private fun slotY(i: Int, s: Float): Float = sqrt((i + 0.4f) / n) * wide(s) * sin(i * GOLDEN)

    /** The way that is open at [px] for a duck near [py], as far as something stands there. */
    private var lo = 0f; private var hi = 0f
    private fun open(px: Float, py: Float) {
        lo = -ROAD + 0.2f; hi = ROAD - 0.2f
        for (i in bars.indices) { val b = bars[i]; if (px > b.x0 - SETTLE && px < b.x1 + 0.3f) { val at = if (x < b.x0) y else py; if (b.y0 <= -ROAD + 0.1f) lo = max(lo, b.y1 + 0.24f) else if (b.y1 >= ROAD - 0.1f) hi = min(hi, b.y0 - 0.24f) else if (at < (b.y0 + b.y1) / 2) hi = min(hi, b.y0 - 0.24f) else lo = max(lo, b.y1 + 0.24f) } }
        for (i in gates.indices) { val g = gates[i]; if (px > g.x - SETTLE && px < g.x + 0.5f) { val l = if (g.went >= 0) g.went else g.lane(y); lo = max(lo, -ROAD + g.wide * l + 0.2f); hi = min(hi, -ROAD + g.wide * (l + 1) - 0.2f) } }
        if (hi < lo + 0.1f) { val m = (lo + hi) / 2; lo = m - 0.05f; hi = m + 0.05f }
    }

    // ---- Time

    fun step() {
        if (over) return
        time += STEP_S; still += STEP_S
        if (road.calm) { x += 1.5f * STEP_S; y = 0.5f * sin(time * 0.4f); walk(); return }
        rush = max(0f, rush - STEP_S)
        val b = back; if (b != null) bounce(b) else { lay(); move() }
        if (homeFor < 0f && back == null) { meet(); if (n <= 0) lose() }
        join(); walk(); forget()
        if (homeFor >= 0f && !over) arrive()
    }

    private fun move() {
        val g = gate
        if (g != null && !hurry && steered && still > 0.55f && time - g.shown > 0.7f) hurry = true
        var want = learner.stage.speed * if (tries >= 3) 0.92f else 1f
        if (rush > 0f) want *= 1.7f else if (hurry) want *= DASH
        // Whoever hasn't chosen yet gets a little longer, right before the signs.
        if (g != null && !steered && !hurry && g.x - x < 2.4f && time - g.shown < learner.think() + LINGER_S) want *= 0.15f
        for (i in bands.indices) if (bands[i].met && bands[i].left > 0) want = 0f
        if (boss?.open == true && x > boss!!.x - 1.9f) want = 0f
        if (homeFor >= 0f) want = 0f
        speed += (want - speed) * min(1f, STEP_S * if (want == 0f) 14f else 5f)
        x += speed * STEP_S
        y += (aim - y).coerceIn(-STEER * STEP_S, STEER * STEP_S)
    }

    private fun join() {
        if (out > n) out = n
        if (out < n) {
            joining += STEP_S * max(9f, joinRate)
            while (joining >= 1f && out < n) { joining -= 1f; dx[out] = 0.2f; dy[out] = 0.3f * sin(out * 2.4f); age[out] = 0f; out++; tell(What.TICK, n = out) }
        } else { joining = 0f; joinRate = 0f }
    }
    private var joinRate = 0f
    private fun add(k: Int) { n = min(Sums.HARD_MOST, n + k); joinRate = max(joinRate, (n - out) / JOIN_S) }

    private fun walk() {
        val s = spread(); val home = homeFor >= 0f
        for (i in 0 until out) {
            age[i] += STEP_S
            if (home) { // rows of ten, one after another
                val t = homeFor - i * tenPace; if (t < 0f) { dx[i] += (min(0f, slotX(i, s)) - dx[i]) * 0.1f; continue }
                val k = min(1f, STEP_S * 9f); dx[i] += (HOME_IN + (i / TEN) * TEN_GAP - dx[i]) * k; dy[i] += (-ROAD + 0.42f + (i % TEN) * (ROAD * 2 - 0.84f) / (TEN - 1) - y - dy[i]) * k; continue
            }
            val tx = slotX(i, s); val px = x + dx[i]; open(px, y + dy[i])
            val ty = (y + slotY(i, s)).coerceIn(lo, hi) - y
            dx[i] += (tx - dx[i]) * min(1f, STEP_S * (4f + 2.5f * own[i])); dy[i] += (ty - dy[i]) * min(1f, STEP_S * (8f + 5f * own[i]))
        }
    }
    /** Seconds between one duck and the next at home. */
    val tenPace get() = min(0.07f, 2.6f / max(1, n))

    private fun remove(i: Int, what: What) {
        tell(what, x + dx[i], y + dy[i], 1); out--; n--; lost++
        dx[i] = dx[out]; dy[i] = dy[out]; age[i] = age[out]
    }

    // ---- What the flock runs into

    private fun meet() {
        gate?.let { if (x >= it.x) pass(it) }
        for (i in tests.indices) tests[i].let { if (it.result == 0 && it.puzzle != null && x >= it.x - (if (it.kind == TestKind.NEST) 0f else 1.3f) && back == null) test(it) }
        for (i in loose.indices) { val l = loose[i]; if (gate == null && !l.taken && l.x < x + 0.7f && l.x > x - tail - 0.5f && near(l)) { l.taken = true; if (n < Sums.HARD_MOST) { add(1); tell(What.JOIN, l.x, l.y) } } }
        for (i in bands.indices) fight(bands[i])
        // While there is a sum to do, the number has to stay as it is.
        if (rush <= 0f && gate == null) {
            val most = max(1, ceil(n * if (tries >= 3) 0.14f else 0.22f).toInt())
            for (b in bars) if (x > b.x0 - 0.2f && x - tail < b.x1) { var i = 0; while (i < out) { val px = x + dx[i]; val py = y + dy[i]; if (px > b.x0 && px < b.x1 && py > b.y0 + 0.05f && py < b.y1 - 0.05f && b.hits < most && n > 1) { b.hits++; remove(i, if (b.hole) What.FALL else What.HIT) } else i++ } }
            for (m in movers) if (x > m.x - 2.4f && x - tail < m.x + 2.4f) { var i = 0; while (i < out) { if (m.hits < most && n > 1 && m.hits(x + dx[i], y + dy[i], time)) { m.hits++; remove(i, What.HIT) } else i++ } }
        }
        boss?.let(::charge)
    }

    private fun near(l: Loose): Boolean { for (i in 0 until out) { val a = x + dx[i] - l.x; val b = y + dy[i] - l.y; if (a * a + b * b < 0.36f) return true }; return abs(x - l.x) < 0.7f && abs(y - l.y) < 0.9f }

    private fun pass(g: Gate) {
        g.went = g.lane(y); g.passed = time; g.came = n; g.results = IntArray(g.signs.size) { g.signs[it].of(n) }
        gate = null; hurry = false
        if (g.last) done++
        val sign = g.signs[g.went]; tell(What.GOOD, g.x, g.middle(g.went), g.went)
        change(sign.of(n).let { if (it < 0) n else it })
        // The other half of a puzzle is there to be seen from the start.
        gates.firstOrNull { it.went < 0 && it.shown >= 0f }?.let { gate = it; shownAt = y; steered = false; still = 0f }
    }

    private fun streak() { row++; if (row >= RUSH_AT) { row = 0; rush = RUSH_S; tell(What.RUSH) } }

    private fun change(to: Int) {
        if (to >= n) { add(to - n); return }
        val gone = n - to; n = to; var told = 0
        while (out > n) { out--; if (told++ < 24) tell(What.LEAVE, x + dx[out], y + dy[out]) }
        if (out == n && gone > 0) joinRate = 0f
    }

    private fun test(q: Test) {
        q.time = time; val good = n == q.target
        // The snappers ahead were counted out for a bigger flock, perhaps. They never take more than half.
        if (!road.endless) for (b in bands) if (b.x > x) b.left = min(b.left, n / 2)
        if (q.kind == TestKind.NEST) {
            if (good) { q.result = 1; eggs = eggs or (1 shl q.index); streak(); tell(What.EGG, q.x, 0f, q.index) } else { q.result = -1; row = 0; tell(What.NO_EGG, q.x, 0f, n) }
            learner.note(Skill.EXACT, good); return
        }
        val g = gates.first { it.test === q }
        if (q.misses == 0) { asked++; learner.note(g.signs[g.right(g.came)].skill, good); if (good) smart++ else row = 0 }
        if (good) { q.result = 1; if (q.misses == 0) streak(); tell(What.OPEN, q.x, y, n); return }
        // Everything goes back to how it was before the gate, and the way that was wrong stays shut.
        q.misses++; q.missed = time; g.tried = g.tried or (1 shl g.went); tell(What.SHUT, q.x, y, q.target)
        rush = 0f; back = g; if (g.last) done--
    }

    private fun bounce(g: Gate) {
        x -= BOUNCE * min(1f, (time - g.test.missed) * 4f) * STEP_S; speed = learner.stage.speed
        if (x < g.x && n != g.came) change(g.came)
        if (x > g.x - AGAIN) return
        g.went = -1; g.shown = time; gate = g; aim = g.middle(g.lane(y)); shownAt = aim; steered = false; hurry = false; still = 0f; back = null; tell(What.FLIP, g.x, 0f)
    }

    /** One snapper takes one duck, until one side has none left. */
    private fun fight(b: Band) {
        if (b.left <= 0) return
        if (!b.met) {
            if (x < b.x - 0.7f || x - tail > b.x + 1f) return
            var touch = false; for (i in 0 until out) if (x + dx[i] > b.x - 0.7f && x + dx[i] < b.x + 0.8f && y + dy[i] in b.y0..b.y1) { touch = true; break }
            if (!touch) return
            if (rush > 0f) { tell(What.KNOCK, b.x, b.y, b.left); b.left = 0; return }
            b.met = true; clash = 0f
        }
        clash += STEP_S * max(9f, b.all / 1.1f)
        while (clash >= 1f && b.left > 0 && n > 0) {
            clash -= 1f; b.left--
            if (out > 0) { var at = 0; for (i in 1 until out) if (dx[i] > dx[at]) at = i; remove(at, What.SNAP) } else { n--; lost++ }
        }
    }

    // ---- What comes next on the road

    private fun lay() {
        // Signs turn over once all that came before them is behind the flock, so the sums fit the ducks there are.
        if (gate == null) for (i in gates.indices) {
            val g = gates[i]; if (g.shown >= 0f) continue
            if (g.x - x > sight(g) || bands.any { it.x < g.x && it.x > x - tail && it.left > 0 && it.met } || out < n || (behind(g) && g.x - x > sight(g) * 0.6f)) break
            turn(g); break
        }
        if (homeX < Float.MAX_VALUE) { if (x >= homeX && homeFor < 0f && boss?.beaten != false) { homeFor = 0f; rush = 0f; tell(What.HOME) }; return }
        var guard = 0
        while (front < x + AHEAD && homeX == Float.MAX_VALUE && guard++ < 6) if (road.endless) endless() else if (piece < road.pieces.size) put(road.pieces[piece++]) else if (road.boss != null) { if (chargeX < Float.MAX_VALUE) return; arena() } else { homeX = front + 4f }
    }

    /** Whether the last of the flock is still among things that can change how many there are. */
    private fun behind(g: Gate): Boolean { val end = x - tail; return bars.any { it.x1 > end && it.x0 < g.x } || movers.any { it.x + 1.8f > end && it.x < g.x } || loose.any { !it.taken && it.x > end - 0.5f && it.x < g.x } }

    private fun sight(g: Gate) = learner.think(g.test.steps) * learner.stage.speed

    private fun turn(g: Gate) {
        val q = g.test; val p = if (q.kind == TestKind.NEST) sums.puzzle(n, learner.rung, q.steps) else sums.test(n, learner.rung, g.lanes)
        q.puzzle = p; g.signs = p.first
        if (q.steps == 2) for (o in gates) if (o.test === q && o !== g) {
            if (p.second != null) { o.signs = p.second; o.shown = time } else o.signs = emptyArray()
        }
        if (p.second == null) gates.removeAll { it.test === q && it !== g }
        g.shown = time; gate = g; shownAt = y; steered = false; still = 0f; hurry = false; if (rush > 1.2f) rush = 1.2f
        tell(What.FLIP, g.x, 0f)
    }

    private fun put(p: Piece) {
        val hard = road.index / 47f; val look = learner.think() * learner.stage.speed + 1.5f
        when (p) {
            Piece.GATE -> {
                front += look + min(5f, tail * 0.6f); val q = Test(front + WAIT, if (tested++ % 3 == 2) TestKind.BRIDGE else TestKind.WALL, 0, 1); tests += q
                gates += Gate(front, if (road.place.ordinal >= 1 && learner.rung % RUNGS >= 2 && laid.nextInt(4) == 0) 3 else 2, q); front = q.x + if (q.kind == TestKind.BRIDGE) BRIDGE + 1.5f else 2.4f
            }
            Piece.NEST -> {
                val steps = if (learner.rung >= 9 && laid.nextInt(5) < 2) 2 else 1; front += learner.think(steps) * learner.stage.speed + 1.5f
                val q = Test(front + if (steps == 2) 13.5f else WAIT, TestKind.NEST, nestNo++, steps); tests += q
                gates += Gate(front, 2, q, last = steps == 1); if (steps == 2) gates += Gate(front + 9f, 2, q); front = q.x + 3f
            }
            Piece.LOOSE -> { // little groups to pick up on the way; there's time for only some of them
                val k = if (learner.stage == Stage.COUNT) 1 else 2; var side = if (laid.nextBoolean()) 1 else -1
                repeat(2) { val m = laid.nextInt(1, 3 + k); val cy = side * (0.9f + laid.nextFloat() * 1.1f); for (i in 0 until m) loose += Loose(front + (i % 3) * 0.6f, cy + (i / 3) * 0.6f - 0.3f); front += 3.4f; side = -side }
            }
            Piece.BLOCKS, Piece.HOLES -> {
                val hole = p == Piece.HOLES; val room = 3.3f - hard * 0.9f; var side = if (laid.nextBoolean()) 1 else -1
                repeat(if (hard > 0.3f) 2 else 1) {
                    if (hole && laid.nextInt(2) == 0) { val m = (laid.nextFloat() * 2 - 1) * (ROAD - room / 2 - 0.2f); bars += Bar(front, front + 1.8f, -ROAD, m - room / 2, true); bars += Bar(front, front + 1.8f, m + room / 2, ROAD, true) }
                    else if (side > 0) bars += Bar(front, front + if (hole) 1.8f else 0.9f, -ROAD, ROAD - room, hole) else bars += Bar(front, front + if (hole) 1.8f else 0.9f, -ROAD + room, ROAD, hole)
                    side = -side; front += 5.4f
                }
            }
            Piece.BALLS -> { repeat(if (hard > 0.45f) 2 else 1) { movers += Mover(p, front + 0.6f, 0f, laid.nextFloat() * 6.28f, 1.5f + hard * 0.8f); front += 4f } }
            Piece.TOPS -> { val s = if (laid.nextBoolean()) 1 else -1; movers += Mover(p, front + 0.8f, s * 1.5f, laid.nextFloat() * 6.28f, 1.9f + hard); if (hard > 0.6f) { front += 4.4f; movers += Mover(p, front + 0.8f, -s * 1.5f, laid.nextFloat() * 6.28f, 2f + hard) }; front += 4f }
            Piece.MALLETS -> { val b = laid.nextFloat() * 6.28f; movers += Mover(p, front + 0.5f, -1.7f, b, 2.1f + hard * 0.5f); movers += Mover(p, front + 2.6f, 1.7f, b + 3.1f, 2.1f + hard * 0.5f); front += 6f }
            Piece.SNAPPERS -> {
                // Either way costs some; one way costs less. How many depends on the flock, so they are counted when they come into sight.
                val big = max(2, (n * (0.16f + hard * 0.12f) * if (tries >= 2) 0.6f else 1f).toInt()); val a = laid.nextInt(max(1, big / 2), big + 1)
                val b = if (road.index >= 12 && laid.nextInt(3) > 0) max(1, a + if (laid.nextBoolean()) laid.nextInt(1, 2 + a / 2) else -laid.nextInt(1, 2 + a / 2)) else 0
                val top = laid.nextBoolean(); val cap = max(1, n / 2)
                if (n > 1) bands += Band(front + 0.5f, if (top) -ROAD else 0.1f, if (top) -0.1f else ROAD, min(a, cap)); if (b > 0 && n > 1) bands += Band(front + 0.5f, if (top) 0.1f else -ROAD, if (top) ROAD else -0.1f, min(b, cap))
                front += 4.4f
            }
        }
    }

    /** The end of a place: its boss rolls ahead, and is run into after every other gate. */
    private fun arena() {
        val b = boss ?: Boss(road.boss!!, max(12, (max(n, sums.most(learner.rung) / 3) * if (tries >= 4) 1.2f else if (tries >= 2) 1.6f else (if (learner.stage == Stage.COUNT) 2.7f else 2.2f) + road.place.ordinal * 0.08f).toInt()), 4 + tries / 2).also { boss = it; it.x = front + 6f; tell(What.BOSS_COMES, it.x, 0f, it.whole) }
        if (b.beaten) { if (homeX == Float.MAX_VALUE) homeX = max(front, x + 8f); return }
        val attack = when (b.kind) { BossKind.FOX -> Piece.SNAPPERS; BossKind.GUARD -> Piece.BALLS; BossKind.OCTO -> Piece.HOLES; BossKind.JACK -> Piece.TOPS; BossKind.BEAR -> Piece.MALLETS; BossKind.ROBOT -> if (round % 4 == 1) Piece.MALLETS else Piece.TOPS }
        when (round++ % 3) { 0 -> put(Piece.GATE); 1 -> put(attack); else -> { chargeX = front + 1.5f; front += 9f } }
    }
    private var chargeX = Float.MAX_VALUE

    private fun charge(b: Boss) {
        b.hurt += STEP_S
        if (b.beaten) { b.x += 2f * STEP_S; return }
        if (chargeX < Float.MAX_VALUE && !b.open && b.x > chargeX - 0.4f && x > chargeX - 8f) { b.open = true; b.x = max(b.x, chargeX) }
        if (!b.open) {
            val to = min(x + BOSS_AWAY, chargeX); b.x += ((to - b.x) * 3f).coerceIn(0f, 14f) * STEP_S; b.y += ((if (gate != null) 0f else 1.2f * sin(time * 1.1f)) - b.y) * STEP_S * 2; return
        }
        b.y += (y - b.y) * STEP_S * 4
        if (x < b.x - 2.1f || out < n) { hitting = 0f; return }
        // Every duck knocks one off when the last number was right the first time, and every other duck when it wasn't.
        if (hitting == 0f) { val hit = if (row > 0 || rush > 0f) n else (n + 1) / 2; tell(What.BOSS_BUMP, b.x, b.y, hit); b.charges++; b.left = max(0, b.left - hit); b.hurt = 0f }
        hitting += STEP_S
        if (b.left == 0) { b.beaten = true; b.open = false; boss = b; tell(What.BOSS_BEATEN, b.x, b.y); chargeX = Float.MAX_VALUE; clearAhead(); homeX = x + 9f }
        else if (hitting > CHARGE_S && b.charges >= b.most) { away = true; over = true; tell(What.LOST) }
        else if (hitting > CHARGE_S) { b.open = false; chargeX = Float.MAX_VALUE; front = max(front, x + 6f); hitting = 0f; tell(What.BOSS_AWAY, b.x, b.y, b.left) }
    }
    private var hitting = 0f
    /** The boss was not beaten in time. */
    var away = false; private set

    private fun clearAhead() { gates.removeAll { it.went < 0 }; gate = null; tests.removeAll { it.x > x && it.result == 0 }; bands.removeAll { it.x > x }; bars.removeAll { it.x0 > x }; movers.removeAll { it.x > x }; loose.removeAll { it.x > x } }

    /** The Long Parade: everything there is, with snappers that never stop growing. */
    private fun endless() {
        val k = round++
        when (k % 4) {
            0, 2 -> put(Piece.GATE)
            1 -> put(HAZARDS[laid.nextInt(HAZARDS.size)])
            else -> { val a = max(2, (n * (0.25f + min(0.55f, k * 0.011f))).toInt()) + k / 12; val more = max(1, a / 4); val top = laid.nextBoolean(); bands += Band(front + 0.5f, -ROAD, -0.1f, if (top) a else a + more); bands += Band(front + 0.5f, 0.1f, ROAD, if (top) a + more else a); front += 4.4f }
        }
    }

    /** Behind the flock nothing matters any more. */
    private fun forget() {
        val gone = x - tail - 14f
        while (gates.isNotEmpty() && gates[0].x < gone) gates.removeAt(0)
        while (tests.isNotEmpty() && tests[0].x < gone) tests.removeAt(0)
        while (bands.isNotEmpty() && bands[0].x < gone) bands.removeAt(0)
        while (bars.isNotEmpty() && bars[0].x1 < gone) bars.removeAt(0)
        while (movers.isNotEmpty() && movers[0].x < gone) movers.removeAt(0)
        while (loose.isNotEmpty() && loose[0].x < gone) loose.removeAt(0)
    }

    // ---- The end

    private var tens = 0
    private fun arrive() {
        homeFor += STEP_S
        val there = min(n, ((homeFor - 0.25f) / tenPace).toInt()); if (there / TEN > tens) { tens = there / TEN; tell(What.TEN, homeX + HOME_IN + tens * TEN_GAP, 0f, tens) }
        if (!won && homeFor > n * tenPace + 0.6f) { won = true; tell(What.WON, homeX + 2f, 0f, n) }
        if (homeFor > n * tenPace + 1.0f) over = true
    }
    /** How many are in their rows. */
    val counted get() = if (homeFor < 0f) 0 else min(n, max(0, ((homeFor - 0.25f) / tenPace).toInt()))

    private fun lose() { n = 0; out = 0; over = true; tell(What.LOST) }

    companion object {
        const val MOST = Sums.HARD_MOST
        /** How long a bridge is. */
        const val BRIDGE = 2.6f
        /** Between ducks, in units. */
        private const val GAP = 0.40f
        private const val GOLDEN = 2.3999632f
        /** From the end of the road to the first row of ten. */
        const val HOME_IN = 1.6f
        private val HAZARDS = arrayOf(Piece.BLOCKS, Piece.BALLS, Piece.HOLES, Piece.TOPS, Piece.MALLETS, Piece.LOOSE)
    }
}
