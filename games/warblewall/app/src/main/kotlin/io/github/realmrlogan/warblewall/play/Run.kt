package io.github.realmrlogan.warblewall.play

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

// ---- Tuning
/** How far down the wall the gold line is, out of 1. */
const val LINE = 0.76f
const val HEARTS = 3
/** This share of tiles tapped on the gold line earns the third star. */
const val GOLD_SHARE = 0.75f
private const val GOLD_S = 0.13f       // either side of the gold line, however fast it goes
private const val EDGE = 0.2f          // a tap this far outside a lane still counts, in lanes
private const val BOUNCE_S = 0.13f     // a second touch of the same lane this soon is a wobbly finger
private const val SAFE_S = 0.9f        // after a slip nothing else counts against you for a moment
private const val BACK_S = 0.5f        // how long the wall takes to roll back to a missed tile
private const val SECOND_AT = 14; private const val THIRD_AT = 40; private const val WARMEST = 60 // how warm it must be for the choir's birds to join in
private const val EASIER = 0.07f       // how much slower each lost try makes it
private const val FLOAT_FROM = 0.30f; private const val FLOAT_TO = 0.58f // where a tile moves across, on its way down to the line
const val BUD_OPENS = 0.52f

enum class State { WAITING, PLAYING, BACK, WON, LOST }
enum class What { HIT, GOLD, RUNG, HELD, WRONG, CAT, MISSED, CHOIR, BLOOM, WON, LOST }

/** Something the screen and the speakers want to know. Used again and again, so don't keep it. */
class Event { var what = What.HIT; var lane = 0; var n = 0; var row: Row? = null }

/** One go at a song. It makes nothing new while it goes on. */
class Run(val song: Song?, val encore: Boolean, val chart: Chart, tries: Int = 0) {
    /** Null [song] is the Long Song. */
    val long get() = song == null
    val ease = 1f - EASIER * min(tries, 4)
    val most = HEARTS + if (tries >= 3) 1 else 0
    var hearts = most; private set
    var state = State.WAITING; private set
    /** Where the gold line is in the song. */
    var at = 0f; private set
    /** Seconds since the run began, for things that only move. */
    var clock = 0f; private set
    /** The row that has to be played next. */
    var next = 0; private set
    /** What was done to each row: 0 not yet, 1 played, 2 played on the gold line. */
    val done = ByteArray(chart.rows.size)
    /** When it was played, by [clock]. */
    val when_ = FloatArray(chart.rows.size)
    /** Which tiles of the next row are played, as bits, and how many times its bell has rung. */
    var part = 0; private set
    var rings = 0; private set
    var gold = 0; private set
    var played = 0; private set
    var slips = 0; private set
    var streak = 0; private set
    var bestStreak = 0; private set
    private var warm = 0
    /** How many of the choir's three birds are singing. */
    val choir get() = if (warm >= THIRD_AT) 3 else if (warm >= SECOND_AT) 2 else 1
    val warmth get() = warm / WARMEST.toFloat()
    /** The row being held, and until when it wants to be. */
    var holding = -1; private set
    private var holdLane = -1; private var firstGold = false
    private var safe = 0f; private var sinceHit = 9f; private var hitLane = -1
    private var back = 0f; private var backFrom = 0f; private var backTo = 0f
    private val fingers = IntArray(LANES)
    var paid = false

    val over get() = state == State.WON || state == State.LOST
    val won get() = state == State.WON
    /** How far through the song, from 0 to 1. */
    val through get() = next / chart.rows.size.toFloat()
    val share get() = if (played == 0) 0f else gold / played.toFloat()
    /** Bits: 1 played to the end, 2 without a slip, 4 enough on the gold line. */
    val stars get() = if (!won || long) 0 else 1 or (if (slips == 0) 2 else 0) or (if (share >= GOLD_SHARE) 4 else 0)

    /** Song seconds a second, now. */
    val speed get() = chart.speedAt(at) * ease
    /** From the gold line up to the top of the wall, and down to its foot, in song seconds. */
    val above = chart.look
    val below = chart.look * (1 - LINE) / LINE

    init { at = chart.rows[0].at + chart.tall / 2 - above * 0.4f }

    // ---- What sounds: the notes of the last tap, until the next one

    private var row: Row? = null; private var sound = 0; private var soundEnd = 0; private var since = 0f

    private fun sing(r: Row, tap: Int) { row = r; sound = r.from[tap]; soundEnd = r.from[tap + 1]; since = 0f }

    /** Hands over each note that is due now. */
    inline fun eachSound(play: (Sound) -> Unit) { while (true) play(nextSound() ?: return) }
    fun nextSound(): Sound? {
        val r = row ?: return null
        while (sound < soundEnd) { val s = r.sounds[sound]; if (s.at > since + 0.004f) return null; sound++; if (s.layer < choir) return s }
        return null
    }

    // ---- Events

    private val events = Array(32) { Event() }; private var count = 0
    private fun tell(what: What, lane: Int = -1, n: Int = 0, row: Row? = null) { if (count < events.size) events[count++].let { it.what = what; it.lane = lane; it.n = n; it.row = row } }
    inline fun eachEvent(see: (Event) -> Unit) { for (i in 0 until pending()) see(event(i)); clear() }
    fun pending() = count
    fun event(i: Int) = events[i]
    fun clear() { count = 0 }

    // ---- Time

    fun step(dt: Float) {
        clock += dt; sinceHit += dt; safe = max(0f, safe - dt)
        since += dt * speed
        when (state) {
            State.PLAYING -> {
                at += dt * speed
                slide()
                if (holding >= 0) { val r = chart.rows[holding]; if (at >= r.at + r.long + chart.tall / 2) { holding = -1; warmer(2); tell(What.HELD, holdLane, row = r) } }
                if (next >= chart.rows.size) { if (sinceHit > 0.9f && holding < 0) end(State.WON) }
                else if (at > chart.rows[next].at + chart.tall + below) missed()
            }
            State.BACK -> {
                back += dt / BACK_S; val k = min(1f, back); at = backFrom + (backTo - backFrom) * k * k * (3 - 2 * k)
                if (back >= 1f) state = State.WAITING
            }
            else -> Unit
        }
    }

    private fun end(s: State) { state = s; holding = -1; tell(if (s == State.WON) What.WON else What.LOST) }

    // ---- The player

    /** Where a floating tile is between its two lanes, from 0 to 1. */
    fun across(r: Row): Float {
        if (!r.floats) return 0f
        val down = 1f - (r.at + chart.tall / 2 - at) / above
        val k = ((down - FLOAT_FROM) / (FLOAT_TO - FLOAT_FROM)).coerceIn(0f, 1f); return k * k * (3 - 2 * k)
    }

    /** Where a tile is on its way down: 0 at the top, 1 on the gold line. */
    fun down(r: Row) = 1f - (r.at + chart.tall / 2 - at) / above

    private fun fits(r: Row, lane: Int): Boolean = when {
        r.kind == Kind.PAIR -> lane == r.lane && part and 1 == 0 || lane == r.other && part and 2 == 0
        r.floats -> { val k = across(r); lane == r.lane && k < 0.75f || lane == r.other && k > 0.25f }
        else -> lane == r.lane
    }

    private fun near(r: Row, x: Float): Int {
        val lane = floor(x).toInt().coerceIn(0, LANES - 1)
        if (fits(r, lane)) return lane
        val left = x - lane
        if (left < EDGE && lane > 0 && fits(r, lane - 1)) return lane - 1
        if (left > 1 - EDGE && lane < LANES - 1 && fits(r, lane + 1)) return lane + 1
        return -1
    }

    /** A finger comes down at [x], counted in lanes from the left edge of the wall. */
    fun touch(x: Float) {
        if (state != State.PLAYING && state != State.WAITING || next >= chart.rows.size) return
        val lane = floor(x).toInt().coerceIn(0, LANES - 1); fingers[lane]++
        val r = chart.rows[next]
        if (r.at - at > above) return // not to be seen yet
        val hit = near(r, x)
        if (hit >= 0) { play(r, hit); return }
        if (state == State.WAITING || safe > 0f || lane == hitLane && sinceHit < BOUNCE_S || lane == hitLane && chart.rows[max(0, next - 1)].kind == Kind.RING && sinceHit < 0.5f) return
        slipped(if (r.cat == lane) What.CAT else What.WRONG, lane)
    }

    /** The finger at [x] moved there from [old]. On a ribbon that is as good as a tap. */
    fun move(old: Float, x: Float) {
        val a = floor(old).toInt().coerceIn(0, LANES - 1); val b = floor(x).toInt().coerceIn(0, LANES - 1); if (a == b) return
        fingers[a] = max(0, fingers[a] - 1); fingers[b]++
        if (holding >= 0 && holdLane == a && abs(x - (a + 0.5f)) > 0.5f + EDGE) letGo()
    }

    fun lift(x: Float) {
        val lane = floor(x).toInt().coerceIn(0, LANES - 1); fingers[lane] = max(0, fingers[lane] - 1)
        if (holding >= 0 && holdLane == lane && fingers[lane] == 0) letGo()
    }

    /** All fingers are gone, as when the game is paused. */
    fun handsOff() { fingers.fill(0); holding = -1 }

    private fun letGo() { holding = -1 }

    /** A ribbon's tiles play themselves when a finger is on them as they reach the gold line. */
    private fun slide() {
        if (next >= chart.rows.size || next == 0) return
        val r = chart.rows[next]
        if (r.kind == Kind.GLIDE && fingers[r.lane] > 0 && chart.rows[next - 1].kind == Kind.GLIDE && at >= r.at + chart.tall * 0.3f) play(r, r.lane)
    }

    private fun play(r: Row, lane: Int) {
        val middle = r.at + chart.tall / 2; val onGold = abs(at - middle) <= max(chart.tall * 0.45f, GOLD_S * speed)
        val waited = state == State.WAITING
        if (waited) state = State.PLAYING
        sinceHit = 0f; hitLane = lane; holding = -1
        if (r.kind == Kind.PAIR) {
            if (part == 0) { firstGold = onGold || waited; sing(r, 0) }
            part = part or (if (lane == r.lane) 1 else 2)
            if (part != 3) { tell(What.RUNG, lane, 1, r); return }
        } else if (r.kind == Kind.RING) {
            if (rings == 0) firstGold = onGold || waited
            sing(r, rings); rings++
            if (rings < r.taps) { tell(What.RUNG, lane, rings, r); return }
        } else { firstGold = onGold || waited; sing(r, 0) }
        part = 0; rings = 0
        done[next] = if (firstGold) 2 else 1; when_[next] = clock
        played++; streak++; bestStreak = max(bestStreak, streak); if (firstGold) gold++
        warmer(if (firstGold) 2 else 1)
        if (r.kind == Kind.HOLD) { holding = next; holdLane = lane }
        next++
        tell(if (firstGold) What.GOLD else What.HIT, lane, streak, r)
        if (streak % 25 == 0) tell(What.BLOOM, lane, streak)
    }

    private fun warmer(by: Int) { val was = choir; warm = min(WARMEST, warm + by); if (choir > was) tell(What.CHOIR, n = choir) }

    private fun slipped(what: What, lane: Int) {
        slips++; streak = 0; warm /= 2; hearts--; safe = SAFE_S; tell(what, lane, hearts, chart.rows[next])
        if (hearts <= 0) end(State.LOST)
    }

    private fun missed() {
        val r = chart.rows[next]; holding = -1; part = 0; rings = 0
        slipped(What.MISSED, r.lane)
        if (state == State.LOST) return
        state = State.BACK; back = 0f; backFrom = at; backTo = r.at + chart.tall / 2 - above * 0.3f
    }
}
