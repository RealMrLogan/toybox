package io.github.realmrlogan.jitterbox.play

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// The numbers that tune the game. Time is in beats, so that every song plays the same at its own speed; lengths are in blocks.
private const val STEPS = 96          // steps in a beat: the rules never depend on the frame rate
private const val STEP = 1f / STEPS
private const val GRAVITY = 16.8f
private const val HOP = GRAVITY / 2          // comes down exactly one beat later, 2.1 blocks high in between
private const val THROW = GRAVITY * .75f     // a drum: one and a half beats, 4.7 blocks high
private const val SPIN_GRAVITY = 32f         // across the room in a little over half a beat
private const val FLAP_GRAVITY = 14f; private const val FLAP = 5.8f; private const val FLAP_FALL = 6.5f
private const val FLY_UP = 13f; private const val FLY_DOWN = 11f; private const val FLY_MOST = 4.6f
private const val ZIG = 4f
private const val EARLY = .26f        // a tap this long before landing, or before a bell, still counts
private const val LATE = .10f         // so does one this long after walking off an edge
private const val SNAP = .34f         // toes this far under an edge still get up
private const val WIDE = .46f         // half as wide as Skip's feet
private const val SOFT = .34f         // half as wide as what can get hurt: a near miss is a miss
private const val REACH = 1.15f       // how far a bell or note can be from Skip's middle
private const val CRASH_S = .75f      // seconds until the next take
const val AFTER_WON = 4f              // beats Skip runs on after the end

enum class What { HOP, LAND, BELL, DRUM, NOTE, TURN, FLIP, FLAP, MODE, FLAG, CRASH, AGAIN, WON }
enum class State { PLAYING, CRASHED, WON }

/**
 * One go at a song. Skip never stops: where they are follows from the beat. After a crash the next take starts at the last flag.
 * [p] is the height above the ground under Skip's feet, which is the ceiling when they're [over]: gravity is always down in that view.
 */
class Run(val chart: Chart, val bpm: Float, startAt: Int = 0, /** How many takes there are, when they run out. */ val takes: Int = Int.MAX_VALUE) {
    var state = State.PLAYING; private set
    var beat = 0f; private set
    val x get() = beat * PER_BEAT
    var mode = Mode.HOP; private set
    var over = false; private set
    var p = 0f; private set
    private var was = 0f
    var v = 0f; private set
    var grounded = true; private set
    /** The section that Skip is in, and the flag they start again from. */
    var section = startAt; private set
    var take = 1; private set
    /** Crashes since the last flag. */
    var stuck = 0; private set
    /** The player skipped a part, so this isn't one take. */
    var helped = startAt > 0; private set
    val lost get() = state == State.CRASHED && take >= takes
    val oneTake get() = take == 1 && !helped
    /** Bits: the notes that are safe, and with them those picked up since the last flag. */
    var kept = 0; private set
    var notes = 0; private set
    var held = false; private set
    private var fresh = 0f // how much longer a tap still counts
    private var edge = 0f  // and how much longer Skip may still hop after an edge
    private var used = -1; private var drummed = -1; private var turned = -1
    private var left = 0f; private var wait = 0f
    private var firstSolid = 0; private var firstSpike = 0; private var firstThing = 0

    /** Skip's foot, up from the floor. Between two steps it is worked out, so that it moves evenly at any frame rate. */
    val y: Float get() { val q = was + (p - was) * (left * STEPS).coerceIn(0f, 1f); return if (over) mode.roof - 1 - q else q }
    val bars get() = (beat / 4).toInt()
    val through get() = min(1f, beat / chart.beats)

    // ---- What happened, for the drawing and the sounds
    private val happened = arrayOfNulls<What>(32); private var count = 0
    private fun tell(w: What) { if (count < happened.size) happened[count++] = w }
    /** Hands over what happened since the last time. */
    fun each(f: (What) -> Unit) { var i = 0; while (i < count) f(happened[i++]!!); count = 0 }

    init { begin(startAt) }

    private fun begin(at: Int) {
        val s = chart.sections[at]
        section = at; beat = s.from.toFloat(); mode = s.mode; over = false; v = 0f; p = if (mode.air) 2.5f else 0f; was = p; grounded = !mode.air
        left = 0f; notes = kept; used = -1; drummed = -1; turned = -1; fresh = 0f; edge = 0f; firstThing = 0; state = State.PLAYING
        // What the part before ends with can't hurt anybody who starts here.
        firstSolid = chart.solids.indexOfFirst { it.x1 > x + 1 }.let { if (it < 0) chart.solids.size else it }; firstSpike = chart.spikes.indexOfFirst { it.x > x + 1 }.let { if (it < 0) chart.spikes.size else it }
    }

    fun press() { if (state != State.PLAYING) return; held = true; fresh = EARLY; act() }
    fun lift() { held = false }

    /** On to the next flag, for somebody who is stuck. */
    fun skip() {
        if (state == State.WON) return
        helped = true; stuck = 0
        if (section + 1 < chart.sections.size) { begin(section + 1); tell(What.AGAIN) } else win()
    }

    fun step(dt: Float) {
        if (state == State.CRASHED) { wait -= dt; if (wait <= 0f && !lost) { take++; begin(section); tell(What.AGAIN) }; return }
        left += dt * bpm / 60
        while (left >= STEP && state != State.CRASHED) { left -= STEP; tick() }
    }

    private fun tick() {
        was = p; beat += STEP
        if (state == State.WON) { if (mode == Mode.HOP) fall(GRAVITY); return }
        if (section + 1 < chart.sections.size && beat >= chart.sections[section + 1].from) pass()
        if (beat >= chart.beats) { win(); return }
        when (mode) {
            Mode.HOP -> fall(GRAVITY)
            Mode.SPIN -> fall(SPIN_GRAVITY)
            Mode.FLAP -> { v = max(-FLAP_FALL, v - FLAP_GRAVITY * STEP); p += v * STEP }
            Mode.FLY -> { v = (v + (if (held) FLY_UP else -FLY_DOWN) * STEP).coerceIn(-FLY_MOST, FLY_MOST); p += v * STEP }
            Mode.ZIG -> { v = if (held) ZIG else -ZIG; p += v * STEP }
        }
        val air = !grounded; grounded = false
        if (p <= 0f) { p = 0f; ground(air) } else if (mode.air && p > mode.roof - 1) { p = mode.roof - 1; v = min(v, 0f) }
        solids(air); if (state == State.CRASHED) return
        if (!grounded && !air) edge = LATE
        if (grounded)
        spikes(); if (state == State.CRASHED) return
        things(); act()
        fresh -= STEP; edge -= STEP
    }

    private fun fall(g: Float) { p += v * STEP - g * STEP * STEP / 2; v -= g * STEP }
    private fun ground(air: Boolean) { v = max(0f, v).let { if (mode == Mode.HOP || mode == Mode.SPIN) 0f else it }; grounded = true; if (air && !mode.air) tell(What.LAND) }

    private fun pass() {
        section++; stuck = 0; kept = notes; tell(What.FLAG)
        val m = chart.sections[section].mode
        val h = if (over) mode.roof - 1 - p else p
        if (over || m != mode) { over = false; p = h.coerceIn(0f, m.roof - 1); was = p; if (m != mode) { v = 0f; fresh = 0f; if (!m.air) held = false; tell(What.MODE) } /* a tap meant for the last ride isn't one for this */; mode = m; grounded = p == 0f }
    }

    /** Does what the last tap asked for, as soon as it can be done. */
    private fun act() {
        when (mode) {
            Mode.HOP -> if (fresh > 0f && ring()) Unit else if ((grounded || edge > 0f) && (held || fresh > 0f)) { v = HOP; leave(); tell(What.HOP) }
            Mode.SPIN -> if (grounded && fresh > 0f) { turnOver(); leave(); tell(What.FLIP) }
            Mode.FLAP -> if (fresh > 0f) { v = FLAP; fresh = 0f; tell(What.FLAP) }
            else -> Unit
        }
    }
    private fun leave() { grounded = false; fresh = 0f; edge = 0f }
    private fun turnOver() { p = mode.roof - 1 - p; was = p; v = -v; over = !over; grounded = false }

    private fun ring(): Boolean {
        if (grounded) return false
        for (i in firstThing until chart.things.size) {
            val t = chart.things[i]; if (t.x > x + REACH) break
            if (t.kind == Kind.BELL && i != used && near(t)) { used = i; v = HOP; leave(); tell(What.BELL); return true }
        }
        return false
    }
    private fun near(t: Thing): Boolean { val q = if (over) mode.roof - 1 - p else p; return abs(t.x - x) < REACH && abs(t.y - q - .5f) < REACH }

    // Where something is in Skip's own view, which is upside down on the ceiling.
    private fun low(y0: Float, y1: Float) = if (over) mode.roof - y1 else y0
    private fun high(y0: Float, y1: Float) = if (over) mode.roof - y0 else y1

    private fun solids(air: Boolean) {
        val list = chart.solids
        while (firstSolid < list.size && list[firstSolid].x1 < x - 40) firstSolid++
        for (i in firstSolid until list.size) {
            val s = list[i]; if (s.x0 > x + 1) break
            if (s.x1 < x - WIDE || s.x0 > x + WIDE) continue
            val lo = low(s.y0, s.y1); val hi = high(s.y0, s.y1)
            if (p >= hi || p + 1 <= lo) continue
            if (p >= hi - SNAP && v <= 0f) { p = hi; ground(air); continue }
            if (mode.air && p + 1 <= lo + SNAP) { p = lo - 1; v = min(0f, v); continue }
            if (s.x0 < x + SOFT && s.x1 > x - SOFT && p + .3f < hi && p + .7f > lo) { crash(); return }
        }
    }

    private fun spikes() {
        val list = chart.spikes
        while (firstSpike < list.size && list[firstSpike].x < x - 2) firstSpike++
        for (i in firstSpike until list.size) {
            val s = list[i]; if (s.x > x + 2) break
            val tall = if (s.small) .34f else .72f; val wide = (if (s.small) .2f else .17f) + SOFT
            val lo = if (s.down) low(s.y - tall, s.y) else low(s.y, s.y + tall); val hi = if (s.down) high(s.y - tall, s.y) else high(s.y, s.y + tall)
            if (abs(s.x - x) < wide && p + .1f < hi && p + .9f > lo) { crash(); return }
        }
    }

    private fun things() {
        val list = chart.things
        while (firstThing < list.size && list[firstThing].x < x - 3) firstThing++
        for (i in firstThing until list.size) {
            val t = list[i]; if (t.x > x + 2) break
            when (t.kind) {
                Kind.NOTE -> if (notes shr t.index and 1 == 0 && near(t)) { notes = notes or (1 shl t.index); tell(What.NOTE) }
                Kind.DRUM -> if (i != drummed && x >= t.x - .3f && x < t.x + 1 && grounded) { drummed = i; v = THROW; leave(); tell(What.DRUM) }
                Kind.TURN -> if (i != turned && x >= t.x && x < t.x + 1 && over != t.down) { turned = i; turnOver(); v = min(0f, v); tell(What.TURN) }
                Kind.BELL -> Unit
            }
        }
    }

    private fun crash() { state = State.CRASHED; wait = CRASH_S; held = false; stuck++; notes = kept; tell(What.CRASH) }
    private fun win() { state = State.WON; kept = notes; held = false; tell(What.WON); if (mode != Mode.HOP) { if (over) turnOver(); mode = Mode.HOP; v = 0f } }
}
