package io.github.realmrlogan.hopstitch.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

const val BODY = 0.26f                  // half of Purl, side to side, when something hits her
private const val KNIT_BODY = 0.18f
private const val REACH_RAFT = 0.42f    // she makes it on to a raft from this far off its edge
private const val OUT_OF_SIGHT = EDGE + 1.4f
private const val REST_S = 0.32f        // before the string reels in
private const val REEL_S = 0.14f        // for each square of it
const val LOOSE_S = 1.05f               // from the first step until a loose square drops
const val MENDED_S = 3.4f               // and until it's back
private const val ROLL_S = 1.0f         // back to the nest as a ball of wool
private const val SAFE_S = 1.4f         // after a bump on the Long Blanket
private const val KIND_AFTER = 3        // bumps on one stretch
private const val KIND_PACE = 0.72f
private const val TRAIL = 64
const val NEST_WORTH = 5                // rows for each Knit tucked in on the Long Blanket
const val HOME_BASKET = 2               // rows past the last one
const val MOST_KNITS = 8                // on the string at once

// How fast the Long Blanket comes undone, in rows a second.
private const val UNDO_SLOW = 0.45f
private const val UNDO_FAST = 1.25f
private const val UNDO_HARD = 300f      // rows until it's at its fastest
private const val UNDO_BEHIND = 8.5f    // rows it's ever behind

enum class Way(val dx: Int, val dz: Int, val turn: Float) { AHEAD(0, 1, 0f), LEFT(-1, 0, 0.25f), RIGHT(1, 0, -0.25f), BACK(0, -1, 0.5f) }

enum class Phase { PLAYING, ROLLING, HOME, OUT }

enum class Event { HOP, NUDGE, BUTTON, FOUND, NEST, BUMP, SPLASH, DROP, LOST_KNIT, WARNING, ZIP, PAW, HOME, OUT }

/**
 * One go at a [journey], or at the Long Blanket without one. Call [step] often and [hop] when the player asks for one.
 * Nothing in here is made anew while it runs, except more rows of the Long Blanket.
 */
class Run(val journey: Journey?, seed: Int) {
    private val weaver = Weaver(journey, seed)
    val rows: List<Row> get() = weaver.rows
    val knits = ArrayList<Knit>()
    /** The Knits on the string, the nearest first. */
    val string = ArrayList<Knit>(MOST_KNITS)
    val purl = Hopper()
    /** What just happened, for sounds and sights. Whoever shows them empties it. */
    val events = ArrayList<Event>()

    var phase = Phase.PLAYING; private set
    /** What the rows go by. It runs slower than real time for a player who needs it. */
    var time = 0f; private set
    /** Seconds since [phase] began. */
    var since = 0f; private set
    var buttons = 0; private set
    var tucked = 0; private set
    var bumps = 0; private set
    /** The furthest row reached. */
    var furthest = START_ROW; private set
    /** On the Long Blanket: everything below this row has come undone. */
    var undone = -20f; private set
    /** Seconds left of not being bumped. */
    var safe = 0f; private set
    /** Bits for the Knits of this journey that are home. */
    var home = 0; private set
    /** For the drawing: how long ago she tried a way that was shut, and which. */
    var nudged = 9f; private set
    var nudgedWay = Way.AHEAD; private set

    val score get() = furthest - START_ROW + tucked * NEST_WORTH
    val kind get() = bumpsHere >= KIND_AFTER
    val gold get() = phase == Phase.HOME && bumps == 0
    val lastRow = if (journey == null) Int.MAX_VALUE else rows.indexOfFirst { it.ground == Ground.HOME }

    private val trail = Array(TRAIL) { Spot() }  // where she has been, the newest at [head]
    private var head = 0
    private val nest = Spot()                    // where she comes back to
    private var bumpsHere = 0
    private var rest = 0f
    private var next: Way? = null
    private var shown = 0

    init {
        weaver.reach(AHEAD)
        hatch()
        nest.set(START_ROW, -1, 0f)
        settle(nest)
    }

    private fun trailAt(k: Int) = trail[(head - k + TRAIL) % TRAIL]

    private fun hatch() {
        while (shown < weaver.lost.size) weaver.lost[shown].let { knits += Knit((journey?.index ?: 0) * KNITS + shown, shown, it.row, it.col); shown++ }
    }

    fun x(s: Spot) = if (s.raft < 0) s.at else rows[s.row].place(s.raft, time) + s.at

    // ---- Purl

    /** Asks for a hop. One can wait for the hop before it to end. */
    fun hop(way: Way) { if (phase == Phase.PLAYING) next = way }

    private fun setOff(way: Way) {
        val from = purl.spot
        purl.facing = way.turn
        val row = from.row + way.dz
        if (row < 0 || row > lastRow || (journey == null && row < undone)) return nudge(way)
        val ground = rows[row]
        var raft = -1
        var at: Float
        val x = x(from)
        if (way.dz == 0 && from.raft >= 0) {
            raft = from.raft
            at = from.at + way.dx
            if (abs(at) > ground.longs[raft] / 2) return nudge(way) // no hopping off the side
        } else if (ground.ground == Ground.STREAM) {
            val lands = time + HOP_S
            raft = ground.over(x, lands, REACH_RAFT)
            if (raft >= 0) {
                val half = (ground.longs[raft] - 1) / 2
                at = (x - ground.place(raft, lands) + half).roundToInt().coerceIn(0, (2 * half).roundToInt()) - half
            } else at = x
        } else {
            val c = (x + way.dx).roundToInt()
            val other = if (x + way.dx > c) c + 1 else c - 1
            at = when {
                abs(c) <= EDGE && !ground.blocked(c) -> c
                // Off a raft she's often between two squares, and the other will do.
                from.raft >= 0 && abs(x - other) < 0.8f && abs(other) <= EDGE && !ground.blocked(other) -> other
                else -> return nudge(way)
            }.toFloat()
        }
        purl.spot.set(row, raft, at)
        head = (head + 1) % TRAIL
        trail[head].set(purl.spot)
        purl.leap()
        events += Event.HOP
        rest = 0f
        for (i in string.indices) follow(string[i], minOf(string[i].behind + 1, i + 1), 0.035f * (i + 1))
    }

    private fun nudge(way: Way) { nudged = 0f; nudgedWay = way; events += Event.NUDGE }

    /** Sends [k] to where Purl was [behind] hops ago. */
    private fun follow(k: Knit, behind: Int, wait: Float) {
        val to = trailAt(behind)
        k.behind = behind
        if (k.spot.row == to.row && k.spot.raft == to.raft && k.spot.at == to.at) return
        val dx = x(to) - k.x
        val dz = to.row - k.z
        k.facing = if (abs(dz) >= abs(dx)) (if (dz >= 0) 0f else 0.5f) else if (dx > 0) -0.25f else 0.25f
        k.spot.set(to)
        k.leap(wait = wait)
    }

    private fun land() {
        val s = purl.spot
        val row = rows[s.row]
        val col = s.at.roundToInt()
        when (row.ground) {
            Ground.STREAM -> if (s.raft < 0) return bump(Event.SPLASH)
            Ground.LOOSE -> if (row.stepped[col + EDGE] < 0f) row.stepped[col + EDGE] = time
            Ground.NEST -> if (nest.row < s.row) arrive(s)
            Ground.HOME -> { arrive(s); phase = Phase.HOME; since = 0f; events += Event.HOME; return }
            else -> {}
        }
        furthest = max(furthest, s.row)
        if (row.button == col && s.raft < 0) { row.button = NOBODY; buttons++; events += Event.BUTTON }
        for (k in knits) {
            if (k.fate != Fate.WAITING || k.spot.row != s.row || abs(k.x - purl.x) > 1.2f || string.size == MOST_KNITS) continue
            k.fate = Fate.FOLLOWING
            string += k
            k.behind = 0
            k.spot.set(s)
            k.leap()
            events += Event.FOUND
        }
        if (journey == null) { weaver.reach(s.row + AHEAD); hatch() }
    }

    /** A nest, or home: the string is tucked in, and she comes back here from now on. */
    private fun arrive(s: Spot) {
        nest.set(s)
        bumpsHere = 0
        if (string.isEmpty()) return
        val atHome = rows[s.row].ground == Ground.HOME
        val basket = if (atHome) 0f else rows[s.row].basket.toFloat()
        for (i in string.indices) {
            val k = string[i]
            k.fate = Fate.TUCKED
            k.spot.set(if (atHome) s.row + HOME_BASKET else s.row, -1, basket)
            k.leap(0.45f, 1.3f, 0.12f * i)
            tucked++
            if (journey != null) home = home or (1 shl k.slot)
        }
        string.clear()
        events += Event.NEST
    }

    // ---- When things go wrong

    private fun bump(what: Event) {
        events += what
        bumps++
        bumpsHere++
        next = null
        if (journey == null) {
            if (string.isEmpty()) { phase = Phase.OUT; since = 0f; events += Event.OUT; return }
            while (string.isNotEmpty()) lose(string.last())
            safe = SAFE_S
            // The last quiet row she stood on.
            var k = 0
            while (k < TRAIL - 1 && !(rows[trailAt(k).row].safe && trailAt(k).row > undone)) k++
            nest.set(trailAt(k))
            if (nest.row < undone + 1 || k == TRAIL - 1) refuge(purl.spot.row)
        }
        purl.spot.set(nest)
        purl.leap(ROLL_S, 1.1f)
        for (k in string) { k.spot.set(nest); k.behind = 0; k.leap(ROLL_S, 0.8f, 0.06f) }
        phase = Phase.ROLLING
        since = 0f
    }

    /** Sets [nest] to a free square on a quiet row at or above [row]. */
    private fun refuge(row: Int) {
        var r = row
        while (!rows[r].safe) r++
        var c = 0
        while (rows[r].blocked(c)) c = if (c > 0) -c else 1 - c
        nest.set(r, -1, c.toFloat())
    }

    /** Knocks [k] off the string. On a journey it waits on the last quiet row; on the Long Blanket it bounces off home. */
    private fun lose(k: Knit) {
        string.remove(k)
        events += Event.LOST_KNIT
        if (journey == null) { k.fate = Fate.GONE; k.spot.set(max(0, k.on - 3), -1, if (k.x > 0) 14f else -14f); k.leap(1.1f, 4f); return }
        var r = k.on
        while (!rows[r].safe) r--
        var c = k.x.roundToInt().coerceIn(-EDGE, EDGE)
        while (rows[r].blocked(c) || knits.any { it !== k && it.fate != Fate.TUCKED && it.spot.row == r && it.spot.at == c.toFloat() }) c = if (c >= EDGE) -EDGE else c + 1
        k.fate = Fate.BOUNCING
        k.spot.set(r, -1, c.toFloat())
        k.facing = 0f
        k.leap(0.7f, 1.6f)
    }

    private fun settle(s: Spot) {
        head = 0
        for (t in trail) t.set(s)
        purl.spot.set(s)
        purl.stand(x(s))
        purl.facing = 0f
        rest = 0f
    }

    /** What would knock [h] over right now, or null. */
    private fun danger(h: Hopper, body: Float): Event? {
        val row = rows[h.on]
        val still = h.hop > 0.7f
        when (row.ground) {
            Ground.ROAD -> if (row.over(h.x, time, body - 0.06f) >= 0) return Event.BUMP
            Ground.ZIP -> if (abs(row.slider(time) - h.x) < SLIDER_LONG / 2 + body) return Event.BUMP
            Ground.NEEDLES -> if (still && row.needle(h.x.roundToInt(), time) > 0.55f) return Event.BUMP
            Ground.CUSHION -> if (still && row.pawDown(time) && abs(h.x - row.pawAt(time)) < PAW_REACH) return Event.BUMP
            Ground.LOOSE -> if (still && h.x.roundToInt().let { it in -EDGE..EDGE && dropped(row, it) }) return Event.DROP
            Ground.STREAM -> if (abs(h.x) > OUT_OF_SIGHT) return Event.SPLASH
            else -> {}
        }
        return null
    }

    fun dropped(row: Row, col: Int) = row.stepped[col + EDGE].let { it >= 0f && time - it in LOOSE_S..MENDED_S }

    // ---- Time

    fun step(dt: Float) {
        since += dt
        nudged += dt
        safe -= dt
        val pace = dt * if (kind) KIND_PACE else 1f
        time += pace
        for (i in knits.indices) {
            val k = knits[i]
            if (k.fate == Fate.WAITING && k.resting) continue
            k.move(dt, x(k.spot))
            if (k.fate == Fate.BOUNCING && k.resting) k.fate = Fate.WAITING
        }
        when (phase) {
            Phase.PLAYING -> play(dt)
            Phase.ROLLING -> { purl.move(dt, x(purl.spot)); if (purl.resting) { settle(nest); phase = Phase.PLAYING; since = 0f } }
            Phase.HOME, Phase.OUT -> purl.move(dt, x(purl.spot))
        }
        mind()
    }

    private fun play(dt: Float) {
        val moving = !purl.resting
        purl.move(dt, x(purl.spot))
        if (moving && purl.resting) { land(); if (phase != Phase.PLAYING) return }
        if (safe <= 0f) danger(purl, BODY)?.let { return bump(it) }
        for (i in string.indices.reversed()) if (danger(string[i], KNIT_BODY) != null) lose(string[i])
        if (journey == null) {
            comeUndone(dt)
            if (phase != Phase.PLAYING) return
        }
        if (purl.resting) next?.let { next = null; setOff(it) }
        if (purl.resting) reel(dt)
    }

    /** While she rests off the road, the string gets shorter until they're all round her feet. */
    private fun reel(dt: Float) {
        rest += dt
        val ground = rows[purl.spot.row].ground
        if (rest < REST_S || ground == Ground.ROAD || ground == Ground.ZIP) return
        rest -= REEL_S
        for (k in string) if (k.behind > 0) follow(k, k.behind - 1, 0f)
    }

    private fun comeUndone(dt: Float) {
        if (furthest < START_ROW + 3) return
        undone = max(undone, START_ROW - 4f)
        undone += (UNDO_SLOW + (UNDO_FAST - UNDO_SLOW) * minOf(1f, furthest / UNDO_HARD)) * dt
        undone = max(undone, purl.spot.row - UNDO_BEHIND)
        for (i in string.indices.reversed()) if (string[i].spot.row < undone - 0.5f) lose(string[i])
        if (purl.spot.row < undone - 0.3f) { while (string.isNotEmpty()) lose(string.last()); bump(Event.DROP) }
    }

    /** Mends loose squares, and says when a zip or a paw nearby is about to do something. */
    private fun mind() {
        val from = max(0, purl.spot.row - 3)
        for (r in from..minOf(rows.size - 1, purl.spot.row + 6)) {
            val row = rows[r]
            when (row.ground) {
                Ground.LOOSE -> for (c in row.stepped.indices) if (row.stepped[c] >= 0f && time - row.stepped[c] > MENDED_S) row.stepped[c] = -1f
                Ground.ZIP -> {
                    if (began(row.warning(time) > 0f, row.warning(lastTime) > 0f)) events += Event.WARNING
                    if (began(row.slider(time) != NOBODY.toFloat(), row.slider(lastTime) != NOBODY.toFloat())) events += Event.ZIP
                }
                Ground.CUSHION -> if (began(row.pawDown(time), row.pawDown(lastTime))) events += Event.PAW
                else -> {}
            }
        }
        lastTime = time
    }

    private var lastTime = 0f
    private fun began(now: Boolean, then: Boolean) = now && !then

    private companion object { const val AHEAD = 26 }
}
