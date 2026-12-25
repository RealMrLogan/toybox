package io.github.realmrlogan.swishtail.play

import io.github.realmrlogan.swishtail.play.Kind.*
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

const val PER_SCROLL = 6

/** Five places, each with its own way for things to move. Saved progress counts on the order, so only add at the end. */
enum class Scroll(val title: String, val motion: Motion, val fruit: List<Kind>) {
    BLOSSOM_HILL("Blossom Hill", Motion.LEAP, listOf(APPLE, ORANGE, PEAR)),
    BAMBOO_RIVER("Bamboo River", Motion.CROSS, listOf(PLUM, KIWI, ORANGE)),
    LANTERN_MARKET("Lantern Market", Motion.HANG, listOf(PEACH, FIG, APPLE)),
    SNOW_PEAKS("Snow Peaks", Motion.FALL, listOf(POMEGRANATE, PEAR, PLUM)),
    MOON_GARDEN("Moon Garden", Motion.FLOAT, listOf(DRAGONFRUIT, STARFRUIT, KIWI)),
}

/** One thing thrown. It flies in a row with others: [off] is how far it is from the row's middle, and [span] how far the row reaches. */
class Throw(val at: Float, val kind: Kind, val motion: Motion, val lane: Float, val off: Float, val span: Float, val lift: Float, val dir: Int, val circled: Boolean = false)

/** One of the 30 pictures to paint. */
class Picture private constructor(val index: Int) {
    val scroll = Scroll.entries[index / PER_SCROLL]
    val step = index % PER_SCROLL
    val title = "${scroll.title} ${step + 1}"
    val night get() = scroll == Scroll.MOON_GARDEN

    /** How many to cut in one stroke for the third seal. */
    val flourish = when { step < 3 -> 3; scroll.ordinal >= 3 && step == 5 -> 5; else -> 4 }

    /** The strokes that beat the Big Blot, in turn, as angles. Empty when it isn't here. */
    val strokes: List<Float> = if (step < PER_SCROLL - 1) emptyList() else Random(index).let { r ->
        var last = 0f
        List(3 + scroll.ordinal) { i -> // each clearly different from the one before
            val turn = if (i == 0) 0f else (0.7f + r.nextFloat() * 1.1f) * if (r.nextBoolean()) 1 else -1
            last += turn; last
        }
    }

    val hint: Hint? = when (scroll to step) {
        Scroll.BLOSSOM_HILL to 0 -> Hint.SWIPE
        Scroll.BLOSSOM_HILL to 1 -> Hint.FLOURISH
        Scroll.BLOSSOM_HILL to 2 -> Hint.BLOT
        Scroll.BLOSSOM_HILL to 3 -> Hint.MELON
        Scroll.BLOSSOM_HILL to 5 -> Hint.BIG_BLOT
        Scroll.BAMBOO_RIVER to 0 -> Hint.CROSS
        Scroll.BAMBOO_RIVER to 1 -> Hint.BAMBOO
        Scroll.LANTERN_MARKET to 1 -> Hint.PUMPKIN
        Scroll.LANTERN_MARKET to 2 -> Hint.LANTERN
        Scroll.SNOW_PEAKS to 1 -> Hint.CHESTNUT
        Scroll.MOON_GARDEN to 1 -> Hint.PEAPOD
        Scroll.MOON_GARDEN to 2 -> Hint.CIRCLING
        else -> null
    }

    /** What is thrown, in order. The same every time, so a picture can be learned. */
    val throws: List<Throw> = Waves(Random(7_000 + index * 31), scroll.motion).run {
        val s = scroll.ordinal
        val hard = s * 0.12f + step * 0.06f // 0 to 0.78
        val special = when (scroll) {
            Scroll.BLOSSOM_HILL -> if (step >= 3) listOf(MELON) else emptyList()
            Scroll.BAMBOO_RIVER -> if (step >= 1) listOf(BAMBOO) else emptyList()
            Scroll.LANTERN_MARKET -> listOfNotNull(PUMPKIN.takeIf { step >= 1 }, LANTERN.takeIf { step >= 2 })
            Scroll.SNOW_PEAKS -> listOfNotNull(CHESTNUT.takeIf { step >= 1 }, LANTERN.takeIf { step >= 3 })
            Scroll.MOON_GARDEN -> listOfNotNull(PEAPOD.takeIf { step >= 1 }, LANTERN.takeIf { step >= 3 })
        }
        val blots = if (s == 0 && step < 2) 0f else min(0.65f, 0.3f + hard * 0.5f)
        val fruit = if (s == 0 && step == 0) listOf(APPLE) else scroll.fruit
        val waves = 15 + step
        for (w in 0 until waves) {
            when {
                w < 2 && s == 0 && step == 0 -> row(fruit, 1, blot = false)
                w % 4 == 3 -> row(fruit, flourish + 1, blot = false) // a chance at the third seal
                w % 3 == 1 && special.isNotEmpty() -> special(special[(w / 3) % special.size], fruit, pairs = hard > 0.3f)
                circles(scroll, step, w) -> circled(fruit)
                else -> row(fruit, 1 + random.nextInt(1, 3 + (hard * 2.5f).toInt()), blot = random.nextFloat() < blots, among = s >= 2 && step >= 2)
            }
            rest(2.9f - hard * 0.9f)
        }
        out
    }

    /** Colour to be had from fruit alone, without flourishes. */
    val worth = throws.sumOf { it.kind.worth + if (it.kind == PEAPOD) PEAS * PEA.worth else 0 } + if (strokes.isEmpty()) 0 else BIG_BLOT_WORTH

    companion object {
        val ALL = List(Scroll.entries.size * PER_SCROLL, ::Picture)

        private fun circles(scroll: Scroll, step: Int, wave: Int) = scroll == Scroll.MOON_GARDEN && step >= 2 && wave % 4 == 2
    }
}

const val PEAS = 5
const val BIG_BLOT_WORTH = 16

/** Lays out throws, one wave after another. */
class Waves(val random: Random, var motion: Motion, private var at: Float = 0f) {
    val out = ArrayList<Throw>()

    private var side = 1
    private var sideLeft = 4

    /** Things crossing from both sides at once would meet, so the side changes only now and then, after a pause. */
    private fun side(): Int {
        if (motion != Motion.CROSS) return if (random.nextBoolean()) 1 else -1
        if (sideLeft-- == 0) { side = -side; sideLeft = 3; rest(2.4f) }
        return side
    }

    private fun add(kinds: List<Kind>, gaps: FloatArray, circled: Boolean = false) {
        val dir = side()
        var x = 0f
        val xs = FloatArray(kinds.size) { i -> if (i > 0) x += gaps[i - 1]; x }
        val span = x / 2
        val lane = random.nextFloat() * 2 - 1
        val lift = random.nextFloat()
        val bend = random.nextFloat() * 1.2f - 0.4f // the row is an arch, a dip or a line
        kinds.forEachIndexed { i, k ->
            val off = xs[i] - span
            val arch = if (span > 0f) 1 - (off / span) * (off / span) else 0f
            out += Throw(at, k, motion, lane, off, span, lift + bend * arch, dir, circled)
        }
    }

    /** [n] fruit side by side. A blot keeps well clear: beside the row, or in a wide gap [among] it. */
    fun row(fruit: List<Kind>, n: Int, blot: Boolean, among: Boolean = false) {
        val kinds = MutableList(n) { fruit[random.nextInt(fruit.size)] }
        val gaps = FloatArray(n) { 1.9f }
        if (blot) {
            val place = if (among && n >= 2) random.nextInt(1, n) else if (random.nextBoolean()) 0 else n
            kinds.add(place, BLOT)
            if (place < n) gaps[place] = 2.7f
            if (place > 0) gaps[place - 1] = 2.7f
        }
        add(kinds, gaps)
    }

    fun special(kind: Kind, fruit: List<Kind>, pairs: Boolean) = when (kind) {
        LANTERN -> { add(listOf(LANTERN), FloatArray(0)); rest(0.9f); row(fruit, 4, blot = false) }
        BAMBOO -> add(List(if (pairs) 3 else 2) { BAMBOO }, FloatArray(2) { 2.1f })
        else -> add(if (pairs) listOf(kind, fruit[random.nextInt(fruit.size)]) else listOf(kind), FloatArray(1) { 2.6f })
    }

    /** Two fruit, each with a blot going round it. */
    fun circled(fruit: List<Kind>) = add(List(2) { fruit[random.nextInt(fruit.size)] }, FloatArray(1) { 5.4f }, circled = true)

    fun rest(seconds: Float) { at += seconds }
}

/** Throws without end, a little faster and fuller all the time. Moves through the scrolls that are [open]. */
class LongScroll(private val open: Int, seed: Int) {
    private val waves = Waves(Random(seed), Motion.LEAP)
    private var count = 0

    /** Adds the next wave, and returns the throws in it. They stay valid until the next call. */
    fun next(): List<Throw> {
        val scroll = Scroll.entries[(count / 6) % open]
        val hard = min(1f, count / 45f)
        waves.out.clear()
        waves.motion = scroll.motion
        val r = waves.random
        when {
            count % 5 == 4 -> waves.row(scroll.fruit, 5, blot = false)
            count % 11 == 10 -> waves.special(LANTERN, scroll.fruit, pairs = false)
            scroll == Scroll.BAMBOO_RIVER && count % 3 == 1 -> waves.special(BAMBOO, scroll.fruit, pairs = hard > 0.5f)
            scroll == Scroll.MOON_GARDEN && count % 3 == 1 -> waves.special(PEAPOD, scroll.fruit, pairs = hard > 0.5f)
            else -> waves.row(scroll.fruit, r.nextInt(1, 3 + (hard * 3).toInt()), blot = count > 2 && r.nextFloat() < 0.3f + hard * 0.4f, among = hard > 0.4f)
        }
        waves.rest(2.7f - hard * 1.1f)
        count++
        return waves.out
    }
}

/** The angle between two lines, 0 to a quarter turn. */
fun lineAngle(a: Float, b: Float): Float {
    val half = Math.PI.toFloat()
    val d = abs(a - b) % half
    return min(d, half - d)
}
