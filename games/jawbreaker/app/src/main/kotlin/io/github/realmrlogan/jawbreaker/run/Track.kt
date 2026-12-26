package io.github.realmrlogan.jawbreaker.run

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A group of enemies that appears when the player reaches [x]. */
class Wave(val x: Float, vararg val kinds: Kind, /** Overrides the track's own when it isn't 0. */ val toughness: Float = 0f)

/** A line of advice shown when the player first reaches [x]. */
class Hint(val x: Float, val text: String)

/** Ground, loot and enemies for one run. Metres; x grows to the right and y grows downwards, like the screen. */
class Track(
    private val heights: FloatArray,
    val finishX: Float,
    val waves: List<Wave>,
    val name: String = "",
    val hints: List<Hint> = emptyList(),
    /** How many machines to eat for the second star. */
    val eatTarget: Int = 0,
    /** Scales the armour and bites of every enemy, so later tracks ask for upgrades. */
    val toughness: Float = 1f,
    /** A boss track has no finish line: it ends when the boss is beaten. */
    val boss: BossKind? = null,
    val theme: Theme = Theme.SCRAPYARD,
    /** Ground that isn't plain steel. */
    val patches: List<Patch> = emptyList(),
    val fixtures: List<Fixture> = emptyList(),
    /** Where fuel drums stand. */
    val drums: List<Float> = emptyList(),
    /** Upper roads. */
    val decks: List<Deck> = emptyList(),
    /** Pads that throw machines up. */
    val springs: List<Spring> = emptyList(),
    /** Heaps of scrap that block the way until they are eaten or rammed. */
    val gates: List<Float> = emptyList(),
    /** How fast the shredder comes after the player, as a share of the player's top speed; 0 for none. */
    val shredder: Float = 0f,
    /** Rocks fall from the sky. */
    val meteors: Boolean = false,
    /** Goes on for longer than anyone will drive. */
    val endless: Boolean = false,
    /** Gusts blow along the road, one way and then the other. */
    val wind: Boolean = false,
    /** The only light is the player's own. */
    val dark: Boolean = false,
    /** See [Overdrive]. */
    val overdrive: Boolean = false,
    /** Rings of track to drive around the inside of. */
    val loops: List<Loop> = emptyList(),
    /** Places on low roads that are worth the detour. */
    val secrets: List<Float> = emptyList(),
    val aim: Aim = Aim(),
    /** Has no golden gears, as nobody would find the same ones twice. */
    val gearless: Boolean = endless,
    /** What each part of its boss is made of, where that isn't up to the boss. */
    val heart: Float? = null,
) {
    val gravity = if (theme == Theme.MOON) 0.62f else 1f

    /** How hard the wind blows at [time] seconds, from -1 (in the face) to 1. */
    fun gust(time: Float): Float {
        if (!wind) return 0f
        val t = time % GUST_EVERY_S - (GUST_EVERY_S - GUST_S)
        return if (t < 0f) 0f else sin(PI.toFloat() * t / GUST_S) * if ((time / GUST_EVERY_S).toInt() % 2 == 0) 1 else -1
    }

    /** The same road for a second go. It keeps its bolts and gears where they were. */
    internal fun overdriven(waves: List<Wave>, eatTarget: Int, toughness: Float) = Track(
        heights, finishX, waves, name, emptyList(), eatTarget, toughness, boss, theme, patches, fixtures, drums, decks, springs, gates,
        shredder, meteors, endless, wind, dark, overdrive = true, loops, secrets, aim, gearless,
    )

    /** The same road with hunters of another [toughness], and a boss with [heart] armour on each part. */
    internal fun retuned(toughness: Float, heart: Float? = this.heart, gearless: Boolean = this.gearless) = Track(
        heights, finishX, waves, name, hints, eatTarget, toughness, boss, theme, patches, fixtures, drums, decks, springs, gates,
        shredder, meteors, endless, wind, dark, overdrive, loops, secrets, aim, gearless, heart,
    )

    /** Canisters to drive through. */
    val canisters: List<Canister>

    /** Loose bolts lying on the track: x, y pairs. */
    val boltX: FloatArray
    val boltY: FloatArray

    val enemyCount = waves.sumOf { it.kinds.size }

    init {
        // Strings of five, floating at jaw height, with a stretch of empty track between them.
        val xs = ArrayList<Float>()
        val ys = ArrayList<Float>()
        var x = 24f
        while (x < finishX - 20f) {
            for (i in 0 until 5) { xs += x + i * 1.6f; ys += groundY(xs.last()) - 1.5f }
            x += if (aim.goal == Goal.COLLECT) 12f else 26f
        }
        for (d in decks) { // and a longer one along each upper road, which is why it's worth the jump
            x = d.from + 3f
            while (x < d.to - 1f) { xs += x; ys += d.at(x) - 1.5f; x += 1.6f }
        }
        for (l in loops) for (i in 1 until LOOP_BOLTS) { // and around each loop
            val a = 2 * PI.toFloat() * i / LOOP_BOLTS
            xs += l.x + (l.r - 1.1f) * sin(a); ys += groundY(l.x) - l.r + (l.r - 1.1f) * cos(a)
        }
        boltX = xs.toFloatArray()
        boltY = ys.toFloatArray()
        canisters = canistersOf(this)
    }

    /** Three golden gears: one on a low road, the others on the highest upper roads, and otherwise over the tops of hills. */
    val gearX = FloatArray(if (gearless) 0 else GEARS)
    val gearY = FloatArray(gearX.size)

    init {
        // On a road that goes on until the goal is met, a run is over long before its end.
        val gearsTo = minOf(finishX, if (aim.goal.roams) 330f else MAX_GEAR_X)
        for (i in gearX.indices) {
            val from = 30f + (gearsTo - 60f) * i / GEARS
            val to = 30f + (gearsTo - 60f) * (i + 1) / GEARS
            val low = secrets.firstOrNull { it in from..to }
            if (i == 1 && low != null) { gearX[i] = low + 5f; gearY[i] = groundY(low + 5f) - 1.7f; continue }
            val deck = decks.filter { !it.weak && it.middle in from..to }.minByOrNull { it.at(it.middle) }
            if (deck != null) { gearX[i] = deck.middle; gearY[i] = deck.at(deck.middle) - 1.7f; continue }
            var top = from
            var x = from
            while (x < to) { if (groundY(x) < groundY(top) - 0.05f) top = x; x += 1f }
            gearX[i] = if (top == from) (from + to) / 2 else top
            gearY[i] = (decks.filter { gearX[i] in it.from..it.to }.map { it.at(gearX[i]) } + groundY(gearX[i])).min() - 2.7f
        }
    }

    fun groundY(x: Float): Float {
        val f = (x - START) / STEP
        if (f <= 0f) return heights.first()
        val i = f.toInt()
        if (i >= heights.size - 1) return heights.last()
        return heights[i] + (heights[i + 1] - heights[i]) * (f - i)
    }

    /** What is special about the ground at [x], or null for plain steel. */
    fun patchAt(x: Float): Patch? {
        for (i in patches.indices) if (x >= patches[i].from && x < patches[i].to) return patches[i]
        return null
    }

    // The upper roads by the stretch of ground they reach over, as machines ask for them all the time and an endless road has hundreds.
    private val byCell = Array(((finishX - START * 2) / CELL).toInt() + 1) { i ->
        val from = START + i * CELL
        decks.filter { it.to >= from && it.from <= from + CELL }.toTypedArray()
    }

    /** The upper roads that may lie over [x]. */
    fun decksNear(x: Float) = byCell[((x - START) / CELL).toInt().coerceIn(0, byCell.size - 1)]

    /** The highest upper road over [x] that is below [y], or null when only the ground is. */
    fun deckUnder(x: Float, y: Float): Deck? {
        var best: Deck? = null
        for (d in decksNear(x)) {
            if (d.covers(x) && d.at(x) > y && (best == null || d.at(x) < best.at(x))) best = d
        }
        return best
    }

    /** What something at [y] over [x] would land on: an upper road that is below it, or the ground. */
    fun floorY(x: Float, y: Float): Float {
        val deck = deckUnder(x, y - 0.1f) ?: return groundY(x)
        return minOf(deck.at(x), groundY(x))
    }

    /** Rise over run at [x]; positive means downhill to the right. */
    fun slope(x: Float) = (groundY(x + STEP) - groundY(x - STEP)) / (2 * STEP)

    companion object {
        const val START = -80f
        const val GEARS = 3
        private const val CELL = 32f
        private const val LOOP_BOLTS = 12
        private const val MAX_GEAR_X = 460f // bosses' tracks go on for much longer than the fight
        private const val LOFTY = 3.3f      // ramps at least this high lead to an upper road
        internal const val STEP = 0.25f
        private const val GUST_EVERY_S = 5f
        private const val GUST_S = 2.6f

        /** Builds ground from [pieces]: each eases to a new height (metres above the start) over its length. */
        fun of(
            pieces: List<Piece>, waves: List<Wave>, name: String = "", hints: List<Hint> = emptyList(),
            eatTarget: Int = 0, toughness: Float = 1f, boss: BossKind? = null, theme: Theme = Theme.SCRAPYARD,
            patches: List<Patch> = emptyList(), fixtures: List<Fixture> = emptyList(), drums: List<Float> = emptyList(),
            decks: List<Deck> = emptyList(), springs: List<Spring> = emptyList(), gates: List<Float> = emptyList(),
            shredder: Float = 0f, meteors: Boolean = false, endless: Boolean = false, wind: Boolean = false, dark: Boolean = false,
            loops: List<Loop> = emptyList(), secrets: List<Float> = emptyList(), aim: Aim = Aim(), gearless: Boolean = endless,
        ): Track {
            val out = ArrayList<Float>()
            repeat((-START / STEP).toInt()) { out += 0f }
            var h = 0f
            var length = 0f
            val lips = ArrayList<Deck>()
            for (p in pieces) {
                if (p.lip && p.height - h >= LOFTY) lips += Deck(length + p.length + 5f, length + p.length + 27f, -p.height - 0.2f)
                val n = (p.length / STEP).toInt()
                for (i in 0 until n) {
                    val t = i / n.toFloat()
                    out += -(h + (p.height - h) * p.ease(t))
                }
                h = p.height
                length += n * STEP
            }
            repeat((-START / STEP).toInt()) { out += -h } // room to roll out after the finish
            val ground = out.toFloatArray()
            val lofts = if (boss != null) emptyList() else lips.mapNotNull { fit(it, ground, length) }
            return Track(ground, length, waves, name, hints, eatTarget, toughness, boss, theme, patches, fixtures, drums,
                (decks + lofts).sortedBy { it.from }, springs, gates, shredder, meteors, endless, wind, dark, loops = loops, secrets = secrets, aim = aim, gearless = gearless)
        }

        /** Shortens [deck] to where a machine still fits under it. Too short a road isn't worth having. */
        private fun fit(deck: Deck, ground: FloatArray, length: Float): Deck? {
            var to = deck.from
            while (to < minOf(deck.to, length - 12f) && ground[((to - START) / STEP).toInt()] > deck.y + HEADROOM) to += STEP
            return if (to - deck.from < 10f) null else Deck(deck.from, to, deck.y)
        }
        private const val HEADROOM = 2.6f
    }
}

/** One stretch of ground ending at [height]; [ease] shapes the way there from 0 to 1. */
class Piece(val length: Float, val height: Float, val lip: Boolean = false, val ease: (Float) -> Float)

internal fun flat(length: Float, height: Float = 0f) = Piece(length, height) { it }
internal fun hill(length: Float, height: Float) = Piece(length, height) { (1 - cos(PI * it).toFloat()) / 2 }

/** Starts level and keeps steepening, so a machine leaves the top pointing upwards. */
internal fun ramp(length: Float, height: Float) = Piece(length, height, lip = true) { it * it }

/**
 * A road above the ground, [y] high where it starts and [endY] where it ends. Machines can come up through it from below
 * but not fall through it. A [weak] one gives way soon after somebody drives onto it.
 */
class Deck(val from: Float, val to: Float, val y: Float, val endY: Float = y, val weak: Boolean = false) {
    val middle get() = (from + to) / 2
    val slope = (endY - y) / (to - from)
    /** Seconds since somebody first drove onto a weak road; 0 until then. */
    var strain = 0f
    val gone get() = strain > HOLDS_S

    fun covers(x: Float) = x >= from && x <= to && !gone
    fun at(x: Float) = y + (x - from) * slope

    companion object { const val HOLDS_S = 0.75f }
}

/** A pad at [x] that throws machines up. It lies on the ground, or on an upper road. */
class Spring(val x: Float, val deck: Deck? = null) { fun y(track: Track) = deck?.at(x) ?: track.groundY(x) }

/** A ring of track with its lowest point at [x]. */
class Loop(val x: Float, val r: Float)
