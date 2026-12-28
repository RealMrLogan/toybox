package io.github.realmrlogan.skiddlefrost.play

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A house with windows, and what is outside them. Saved by its place in the list, so only add at the end. */
enum class Place(val title: String) {
    COTTAGE("The Cottage"), TRAIN("The Night Train"), GREENHOUSE("The Greenhouse"), LIGHTHOUSE("The Lighthouse"), CLOCK("The Clock Tower"), DOME("The Star Dome"),
}

/** What sticks to the glass. Saved windows keep the names, so never rename one. */
enum class ThingKind {
    MALLOW, MUG,
    /** A suction cup, which bounces the sled away. */
    CUP,
    /** A burr of ice. It tumbles Teasel off the sled. */
    BURR,
    /** A burr on a chain that swings. */
    SWING,
    /** A draught through a crack, from ([Thing.x], [Thing.y]) over [Thing.x2] by [Thing.y2] units. */
    DRAFT,
    BELL,
    /** A bar from ([Thing.x], [Thing.y]) to ([Thing.x2], [Thing.y2]), until a bell rings. */
    BAR,
    /** Two keyholes: in at one, out at the other. */
    HOLE,
}

class Thing(val kind: ThingKind, val x: Float, val y: Float, val x2: Float = 0f, val y2: Float = 0f, val a: Float = 0f, val b: Float = 0f) {
    /** A marshmallow that's picked up, or a bell that has rung. */
    var done = false
    /** When something last happened to it, by the clock of the run. */
    var at = -9f

    /** Where the burr on the chain is at [time]: [x2] long, [y2] degrees to each side, once in [a] seconds, [b] of the way through at the start. */
    fun swingX(time: Float) = x + x2 * sin(turn(time))
    fun swingY(time: Float) = y + x2 * cos(turn(time))
    fun turn(time: Float) = y2 / 180 * PI.toFloat() * sin(2 * PI.toFloat() * (time / a + b))
}

/** A line of the way that is sure to work: x, y, x, y. */
class Guide(val ink: Ink, val points: FloatArray)

const val PER_PLACE = 8

/** One window. Everything on it is written as text, with ";" between things and points as "x,y". */
class Level(
    val index: Int, val place: Place, val w: Float, val h: Float, start: String, private val mug: String, private val mallows: String = "",
    ice: String = "", warm: String = "", private val things: String = "", way: String = "", val mode: Mode = Mode.WINDOW,
) {
    enum class Mode { WINDOW, /** A big pane to draw on, with no aim. */ FREE, /** Goes on until the thaw wins. */ ENDLESS }

    private val from = numbers(start); val startX = from[0]; val startY = from[1]
    val ice = parts(ice).map { val p = numbers(it); if (p.size > 4) curve(p) else p }
    /** Where the frost has melted, so that no line holds: x, y and radius. */
    val warm = parts(warm).map(::numbers)
    /** The lines that lead home, past all three marshmallows. The tests ride them. */
    val way = parts(way).map { s -> val at = s.indexOf(' '); Guide(Ink.valueOf(s.substring(0, at).uppercase()), curve(numbers(s.substring(at + 1)))) }
    val wayLong = this.way.sumOf { long(it.points).toDouble() }.toFloat()
    /** The most warmth that wins the third star, and all there is. */
    val thrifty = ceil(wayLong * 1.5f + 4); val warmth = ceil(wayLong * 2.5f + 20)
    val inks: List<Ink> = when { mode != Mode.WINDOW -> listOf(Ink.SLIDE, Ink.ZIP, Ink.BOUNCE); place == Place.COTTAGE -> listOf(Ink.SLIDE); place == Place.TRAIN -> listOf(Ink.SLIDE, Ink.ZIP); else -> listOf(Ink.SLIDE, Ink.ZIP, Ink.BOUNCE) }

    /** New ones for every run, as they change during it. */
    fun make(): ArrayList<Thing> {
        val all = ArrayList<Thing>()
        for (s in parts(things)) {
            val at = s.indexOf(' '); val v = numbers(s.substring(at + 1)).copyOf(6)
            all += Thing(ThingKind.valueOf(s.substring(0, at).uppercase()), v[0], v[1], v[2], v[3], v[4], v[5])
        }
        for (s in parts(mallows)) { val v = numbers(s); all += Thing(ThingKind.MALLOW, v[0], v[1]) }
        if (mug.isNotEmpty()) { val v = numbers(mug); all += Thing(ThingKind.MUG, v[0], v[1]) }
        return all
    }

    companion object {
        private fun parts(s: String) = s.split(';').map(String::trim).filter(String::isNotEmpty)
        fun numbers(s: String) = s.split(',', ' ').filter(String::isNotEmpty).map(String::toFloat).toFloatArray()
        fun long(p: FloatArray): Float { var s = 0f; for (i in 2 until p.size - 1 step 2) { val dx = p[i] - p[i - 2]; val dy = p[i + 1] - p[i - 1]; s += sqrt(dx * dx + dy * dy) }; return s }

        val FREE = Level(-1, Place.COTTAGE, 320f, 180f, "24,20", "", mode = Mode.FREE)
        val ENDLESS = Level(-2, Place.COTTAGE, 1e7f, 1e7f, "0,0", "", mode = Mode.ENDLESS)
        /** What goes on behind the first screen: the lines draw themselves, and Teasel rides them. A card covers the left of it, or the top and bottom when it's [upright]. */
        fun show(place: Place, upright: Boolean) =
            if (upright) Level(-3, place, 25f, 42f, "3,15", "90,90", way = "slide 4.5,16 8,20.5 13,23.5 17,22.8; zip 17,22.8 21,21.5 25,21.8 32,22")
            else Level(-3, place, 40f, 25f, "23,5", "90,90", way = "slide 24.5,6 27,10.5 30.5,13.8 34,13.4; zip 34,13.4 37,12 41,12.2 48,12.5")

        /** What a player should hear about a window, the first time something is on it. */
        fun tip(l: Level): String? {
            fun first(k: ThingKind) = ALL.first { q -> q.make().any { it.kind == k } } === l
            return when {
                l.index == 0 -> "Draw along the dots, from Teasel to the cocoa!"
                l.index == 1 -> "Draw a way to the cocoa, then press Go!"
                l === ALL.first { it.warm.isNotEmpty() } -> "No frost there! Lines only stick where it's frosty."
                first(ThingKind.CUP) -> "Suction cups go boing!"
                first(ThingKind.BURR) -> "Keep away from the prickly ice!"
                first(ThingKind.SWING) -> "Look out, that one swings!"
                first(ThingKind.DRAFT) -> "Feel that? The wind pushes the sled."
                first(ThingKind.BELL) -> "Ring the bell to open the bar!"
                first(ThingKind.HOLE) -> "In at one keyhole, out at the other!"
                l === ALL.first { Ink.ZIP in it.inks } -> "New: the orange line is fast!"
                l === ALL.first { Ink.BOUNCE in it.inks } -> "New: the pink line bounces!"
                else -> null
            }
        }
        val ALL: List<Level> get() = WINDOWS
    }
}
