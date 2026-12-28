package io.github.realmrlogan.jitterbox.play

import kotlin.math.max

/** How far a beat goes, in blocks. Everything is laid out in blocks: x to the right, y up from the floor. */
const val PER_BEAT = 4f

/** How Skip gets about. [roof] is how high the room is, in blocks, or how high the ceiling hangs when Skip is upside down. */
enum class Mode(val roof: Float) {
    /** On foot: a tap hops, and holding hops on every beat. */ HOP(7f),
    /** On a record: a tap sends it from the floor to the ceiling, and back. */ SPIN(6f),
    /** On a pair of cymbals: each tap is a little hop in the air. */ FLAP(8f),
    /** On a trumpet: goes up for as long as it's held. */ FLY(8f),
    /** On a paper dart: held goes up, let go comes down, always as steep. */ ZIG(8f);
    val air get() = this >= FLAP
}

/** Something to stand on. Its sides aren't safe. */
class Solid(val x0: Float, val x1: Float, val y0: Float, val y1: Float)
/** [x] is its middle and [y] its foot. It points up, or [down]. */
class Spike(val x: Float, val y: Float, val down: Boolean, val small: Boolean)
enum class Kind { /** Throws Skip up. */ DRUM, /** A tap while touching it is another hop. */ BELL, /** To collect. */ NOTE, /** Turns up into down, and back. */ TURN }
class Thing(val kind: Kind, val x: Float, val y: Float, val down: Boolean, /** Which of the song's three, for a note. */ val index: Int = 0)
/** When to tap, in beats. [extra] ones aren't needed, but they lead to a note. */
class Cue(val beat: Float, val x: Float, val y: Float, val extra: Boolean = false)
/** A stretch of the song that starts at a flag. [chords] are a bar each, and go round. */
class Section(val from: Int, val beats: Int, val mode: Mode, val part: String, val chords: List<String>, val riffs: String) { val to get() = from + beats }

/** A song laid out as a course: made once, never changed. The lists are in order of x. */
class Chart(val sections: List<Section>, val solids: List<Solid>, val spikes: List<Spike>, val things: List<Thing>, val cues: List<Cue>, /** Where to fly, as x and y in turn. */ val way: FloatArray) {
    val beats = sections.last().to
    val notes = things.count { it.kind == Kind.NOTE }
    fun sectionAt(beat: Float): Int { var i = sections.size - 1; while (i > 0 && sections[i].from > beat) i--; return i }
    /** The height to fly at. */
    fun wayAt(x: Float): Float {
        if (way.isEmpty()) return 3f
        var i = 0; while (i + 2 < way.size && way[i + 2] < x) i += 2
        if (i + 2 >= way.size || x <= way[i]) return way[i + 1]
        return way[i + 1] + (way[i + 3] - way[i + 1]) * (x - way[i]) / (way[i + 2] - way[i])
    }
}

/** What a riff is called in a song file, how long it takes, and in which modes it can be used. */
enum class Riff(val sign: Char, val beats: Float, val says: String, private vararg val modes: Mode) {
    REST('.', 1f, "Rest", Mode.HOP, Mode.SPIN), HALF(',', .5f, "Half a rest", Mode.HOP, Mode.SPIN),
    SPIKE('^', 1f, "Spike", Mode.HOP), PAIR('M', 1f, "Two spikes", Mode.HOP), ROW('m', 1f, "Three small spikes", Mode.HOP), BOX('b', 1f, "Box", Mode.HOP),
    UP('u', 1f, "Step up", Mode.HOP), HIGH('U', 1f, "Big step up", Mode.HOP), DOWN('d', 1f, "Step down", Mode.HOP), GAP('_', 1f, "Gap", Mode.HOP),
    FLOOR('D', 2f, "Down to the floor", Mode.HOP),
    DRUM('P', 2f, "Drum over a wall", Mode.HOP), LIFT('Q', 2f, "Drum to a ledge", Mode.HOP),
    BELL('o', 2f, "Bell", Mode.HOP), BELLS('O', 3f, "Two bells", Mode.HOP),
    TURN('F', 2f, "Upside down", Mode.HOP),
    EASY('n', 2f, "Gold note", Mode.HOP, Mode.SPIN), HARD('N', 3f, "Gold note with a bell", Mode.HOP),
    FLIP('/', 1f, "Flip", Mode.SPIN), LONG('=', 2f, "Long flip", Mode.SPIN), WALL('|', 1f, "Flip past a wall", Mode.SPIN),
    G1('1', 0f, "Lowest gate"), G2('2', 0f, "Low gate"), G3('3', 0f, "Gate below the middle"), G4('4', 0f, "Gate in the middle"), G5('5', 0f, "Gate above the middle"), G6('6', 0f, "High gate"), G7('7', 0f, "Highest gate"),
    OPEN('~', 0f, "Nothing in the way"), CATCH('*', 0f, "Gold note in the next gate");

    fun fits(m: Mode) = if (this >= G1) m.air else m in modes
    /** In the air a gate takes as long as the way there needs. */
    fun beats(m: Mode) = if (this == CATCH) 0f else if (this >= G1) (if (m == Mode.ZIG) 1f else 2f) else beats
    companion object { fun of(c: Char) = entries.firstOrNull { it.sign == c } ?: error("No riff $c") }
}

/** Half of the opening in a gate. */
private fun opening(m: Mode) = when (m) { Mode.ZIG -> 1.75f; Mode.FLAP -> 2.05f; else -> 1.95f }

/** Lays riffs out one after the other. The distances follow from the numbers at the top of Run: a hop takes one beat, and a drum's throw one and a half. */
class ChartMaker {
    private val sections = ArrayList<Section>(); private val solids = ArrayList<Solid>(); private val spikes = ArrayList<Spike>(); private val things = ArrayList<Thing>(); private val cues = ArrayList<Cue>(); private val way = ArrayList<Float>()
    private var notes = 0
    private var beat = 0f; private val x get() = beat * PER_BEAT
    /** How high the ground is now, and since where. */
    private var h = 0f; private var since = 0f
    private var over = false; private var overSince = 0f
    private var catch = false
    private var mode = Mode.HOP

    // Upside down, everything is measured from the ceiling.
    private fun solid(x0: Float, x1: Float, y0: Float, y1: Float) { if (x1 > x0) solids += if (over) Solid(x0, x1, mode.roof - y1, mode.roof - y0) else Solid(x0, x1, y0, y1) }
    private fun spike(x: Float, y: Float, small: Boolean = false, down: Boolean = false) { spikes += if (over) Spike(x, mode.roof - y, !down, small) else Spike(x, y, down, small) }
    private fun thing(k: Kind, x: Float, y: Float) { things += Thing(k, x, if (over) mode.roof - y else y, over, if (k == Kind.NOTE) notes++ else 0) }
    private fun cue(at: Float, y: Float, extra: Boolean = false) { cues += Cue(beat + at, x + at * PER_BEAT, if (over) mode.roof - y else y, extra) }
    private fun ground(to: Float, at: Float = x) { if (h > 0f) solid(since, at, 0f, h); h = to; since = at }
    private fun pit(from: Float, to: Float) { val was = h; ground(0f, x + from); var s = x + from + .5f; while (s < x + to) { spike(s, 0f); s++ }; h = was; since = x + to }

    fun section(m: Mode, part: String, chords: List<String>, riffs: String): ChartMaker {
        check(h == 0f && !over) { "Section ${sections.size + 1} starts in the air" }
        val from = beat; mode = m; catch = false
        var side = false // which side the record is on
        if (m.air) { way += x; way += 3f }
        for (c in riffs) {
            if (c == ' ') continue
            val r = Riff.of(c); check(r.fits(m)) { "${r.says} doesn't go with $m" }
            when (r) {
                Riff.REST, Riff.HALF -> Unit
                Riff.SPIKE -> { cue(0f, h); spike(x + 2, h) }
                Riff.PAIR -> { cue(0f, h); spike(x + 1.5f, h); spike(x + 2.5f, h) }
                Riff.ROW -> { cue(0f, h); for (i in 0..2) spike(x + 1.2f + i * .8f, h, small = true) }
                Riff.BOX -> { cue(0f, h); solid(x + 1.5f, x + 2.5f, h, h + 1) }
                Riff.UP -> { cue(0f, h); ground(h + 1, x + 2.6f) }
                Riff.HIGH -> { cue(0f, h); ground(h + 2, x + 2.25f) }
                Riff.DOWN -> ground(max(0f, h - 1), x + .5f)
                Riff.FLOOR -> ground(0f, x + .5f)
                Riff.GAP -> { cue(0f, h); pit(.9f, 3.1f) }
                Riff.DRUM -> { thing(Kind.DRUM, x, h); solid(x + 2.5f, x + 3.5f, h, h + 3) }
                Riff.LIFT -> { thing(Kind.DRUM, x, h); ground(h + 3, x + 3.6f) }
                Riff.BELL -> { cue(0f, h); cue(.75f, h + 1.6f); thing(Kind.BELL, x + 3, h + 2.1f); pit(1.2f, 6.2f) }
                Riff.BELLS -> { cue(0f, h); cue(.75f, h + 1.6f); cue(1.5f, h + 3.1f); thing(Kind.BELL, x + 3, h + 2.1f); thing(Kind.BELL, x + 6, h + 3.65f); pit(1.2f, 9.8f) }
                Riff.TURN -> {
                    check(h == 0f) { "Turning upside down starts on the floor" }
                    things += Thing(Kind.TURN, x, mode.roof / 2, !over)
                    if (over) solids += Solid(overSince, x + 1, mode.roof, mode.roof + 1) else overSince = x - 2
                    over = !over; since = x
                }
                Riff.EASY -> if (m == Mode.HOP) { cue(.5f, h, extra = true); thing(Kind.NOTE, x + 4, h + 2.7f) } else {
                    cue(.25f, if (side) m.roof else 0f, extra = true); cue(1.1f, if (side) 0f else m.roof, extra = true); thing(Kind.NOTE, x + 4, if (side) .8f else m.roof - .8f)
                }
                Riff.HARD -> { cue(0f, h, extra = true); cue(.75f, h + 1.6f, extra = true); thing(Kind.BELL, x + 3, h + 2.1f); thing(Kind.NOTE, x + 5.2f, h + 4.2f) }
                Riff.FLIP, Riff.WALL, Riff.LONG -> {
                    cue(0f, if (side) m.roof else 0f)
                    if (r == Riff.WALL) { val y = if (side) m.roof - 2.6f else 0f; solid(x + 2.8f, x + 3.8f, y, y + 2.6f) }
                    else for (i in 0 until if (r == Riff.LONG) 5 else 2) spike(x + 2.6f + i, if (side) m.roof else 0f, down = side)
                    side = !side
                }
                Riff.CATCH -> catch = true
                Riff.OPEN -> Unit
                else -> {
                    val y = (c - '0').toFloat(); val at = x + r.beats(m) * PER_BEAT / 2; val o = opening(m)
                    solid(at - .5f, at + .5f, 0f, y - o); solid(at - .5f, at + .5f, y + o, m.roof)
                    way += at - .5f; way += y; way += at + .5f; way += y
                    if (catch) { thing(Kind.NOTE, at, y + (if (y >= 4) -1f else 1f) * .7f); catch = false }
                }
            }
            beat += r.beats(m)
            if (m == Mode.HOP && over) since = max(since, overSince)
        }
        val long = beat - from
        check(long % 4 == 0f) { "Section ${sections.size + 1} is $long beats, not whole bars" }
        check(h == 0f && !over) { "Section ${sections.size + 1} ends in the air" }
        sections += Section(from.toInt(), long.toInt(), m, part, chords, riffs)
        return this
    }

    fun done() = Chart(sections.toList(), solids.sortedBy { it.x0 }, spikes.sortedBy { it.x }, things.sortedBy { it.x }, cues.sortedBy { it.beat }, way.toFloatArray())
}
