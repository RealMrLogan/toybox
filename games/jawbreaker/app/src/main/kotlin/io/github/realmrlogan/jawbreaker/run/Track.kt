package io.github.realmrlogan.jawbreaker.run

import kotlin.math.PI
import kotlin.math.cos

/** A group of enemies that appears when the player reaches [x]. */
class Wave(val x: Float, vararg val kinds: Kind)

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
) {
    /** Loose bolts lying on the track: x, y pairs. */
    val boltX: FloatArray
    val boltY: FloatArray

    val enemyCount = waves.sumOf { it.kinds.size }

    init {
        // Strings of five, floating at jaw height, with a stretch of empty track between them.
        val xs = ArrayList<Float>()
        var x = 24f
        while (x < finishX - 20f) {
            for (i in 0 until 5) xs += x + i * 1.6f
            x += 26f
        }
        boltX = xs.toFloatArray()
        boltY = FloatArray(xs.size) { groundY(boltX[it]) - 1.5f }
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

    /** Rise over run at [x]; positive means downhill to the right. */
    fun slope(x: Float) = (groundY(x + STEP) - groundY(x - STEP)) / (2 * STEP)

    companion object {
        const val START = -80f
        private const val STEP = 0.25f

        /** Builds ground from [pieces]: each eases to a new height (metres above the start) over its length. */
        fun of(
            pieces: List<Piece>, waves: List<Wave>, name: String = "", hints: List<Hint> = emptyList(),
            eatTarget: Int = 0, toughness: Float = 1f, boss: BossKind? = null, theme: Theme = Theme.SCRAPYARD,
            patches: List<Patch> = emptyList(), fixtures: List<Fixture> = emptyList(), drums: List<Float> = emptyList(),
        ): Track {
            val out = ArrayList<Float>()
            repeat((-START / STEP).toInt()) { out += 0f }
            var h = 0f
            var length = 0f
            for (p in pieces) {
                val n = (p.length / STEP).toInt()
                for (i in 0 until n) {
                    val t = i / n.toFloat()
                    out += -(h + (p.height - h) * p.ease(t))
                }
                h = p.height
                length += n * STEP
            }
            repeat((-START / STEP).toInt()) { out += -h } // room to roll out after the finish
            return Track(out.toFloatArray(), length, waves, name, hints, eatTarget, toughness, boss, theme, patches, fixtures, drums)
        }
    }
}

/** One stretch of ground ending at [height]; [ease] shapes the way there from 0 to 1. */
class Piece(val length: Float, val height: Float, val ease: (Float) -> Float)

internal fun flat(length: Float, height: Float = 0f) = Piece(length, height) { it }
internal fun hill(length: Float, height: Float) = Piece(length, height) { (1 - cos(PI * it).toFloat()) / 2 }

/** Starts level and keeps steepening, so a machine leaves the top pointing upwards. */
internal fun ramp(length: Float, height: Float) = Piece(length, height) { it * it }
