package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.flat as level
import io.github.realmrlogan.jawbreaker.run.hill as rise
import io.github.realmrlogan.jawbreaker.run.ramp as kick
import kotlin.math.PI
import kotlin.math.cos

enum class Theme { SCRAPYARD, FOUNDRY, DEPOT, REFINERY, SHIPYARD, MOON, ICE, POWER }

/** Eight tracks in one place. The last one is a boss, and behind it are eight more: see [BackHalf]. */
interface World {
    val title: String
    val names: List<String>
    fun track(index: Int): Track
}

/**
 * Every world in order. Players' progress is saved by a track's number, so numbers never change: first come the front halves of
 * all the worlds, straight through, and then the back halves in the same order.
 */
object Worlds {
    /** In one half of a world. */
    const val TRACKS = 8
    const val IN_WORLD = 2 * TRACKS
    val all: List<World> = listOf(Scrapyard, Foundry, Depot, Refinery, Shipyard, Moonworks, DeepFreeze, Powerhouse)
    /** How many tracks lead from the first boss to the last. */
    val front = all.size * TRACKS
    val size = 2 * front

    fun world(index: Int) = index % front / TRACKS
    /** The place of a track in its own world, from 0 to 15. */
    fun place(index: Int) = index % TRACKS + if (index < front) 0 else TRACKS
    fun number(world: Int, place: Int) = world * TRACKS + place % TRACKS + if (place < TRACKS) 0 else front

    fun track(index: Int) = if (index < front) all[world(index)].track(index % TRACKS) else BackHalf.track(world(index), index % TRACKS)
    fun name(index: Int) = if (index < front) all[world(index)].names[index % TRACKS] else BackHalf.name(world(index), index % TRACKS)
    fun goal(index: Int) = if (index < front) Goal.FINISH else BackHalf.goals[index % TRACKS]
}

/** Turns every world after the first up or down at once. Raised twice, as playtesters found the game too easy. */
internal const val HARDER = 1.8f

/** Lays a track out from left to right: each call adds ground, or puts something where the ground ends so far. */
internal class Layout {
    private val pieces = ArrayList<Piece>()
    private val waves = ArrayList<Wave>()
    private val hints = ArrayList<Hint>()
    private val patches = ArrayList<Patch>()
    private val fixtures = ArrayList<Fixture>()
    private val drums = ArrayList<Float>()
    private val decks = ArrayList<Deck>()
    private val springs = ArrayList<Spring>()
    private val loops = ArrayList<Loop>()
    private val secrets = ArrayList<Float>()
    private val gates = ArrayList<Float>()
    /** See [Track.shredder] and [Track.meteors]. */
    var shredder = 0f
    var meteors = false
    /** See [Track.wind] and [Track.dark]. */
    var wind = false
    var dark = false
    val length get() = x
    private var x = 0f
    private var h = 0f

    private fun add(piece: Piece) { pieces += piece; x += (piece.length / Track.STEP).toInt() * Track.STEP; h = piece.height } // as [Track.of] lays it
    fun flat(length: Float) = add(level(length, h))
    fun hill(length: Float, height: Float) = add(rise(length, height))
    fun ramp(length: Float, height: Float) = add(kick(length, height))
    fun bumps(count: Int, length: Float, height: Float) { val base = h; repeat(count) { hill(length, base + height); hill(length, base) } }

    /** A ramp [rise] high, with [slag] metres of molten metal to clear behind it. */
    fun jump(rise: Float, slag: Float = 0f) {
        val base = h
        ramp(11f, base + rise); hill(4f, base)
        if (slag > 0f) slag(slag)
    }

    fun slag(length: Float) = patch(Footing.SLAG, length)
    fun oil(length: Float) = patch(Footing.OIL, length)
    fun ice(length: Float) = patch(Footing.ICE, length)
    fun rail(length: Float) = patch(Footing.RAIL, length)
    fun water(length: Float) = patch(Footing.WATER, length)
    fun flatcars(length: Float, speed: Float) = patch(Footing.FLATCARS, length, speed)
    private fun patch(footing: Footing, length: Float, speed: Float = 0f) { patches += Patch(footing, x, x + length, speed); flat(length) }

    fun ladle() = fixture(Rig.LADLE)
    fun crossing() = fixture(Rig.CROSSING)
    fun vent() = fixture(Rig.VENT)
    fun anchor() = fixture(Rig.ANCHOR)
    fun rocket() = fixture(Rig.ROCKET)
    fun icicle() = fixture(Rig.ICICLE)
    fun coil() = fixture(Rig.COIL)
    private fun fixture(rig: Rig) { fixtures += Fixture(rig, x, x * 0.37f % rig.cycleS) }

    fun drum() { drums += x }
    fun spring() { springs += Spring(x) }
    fun gate() { gates += x }
    /** An upper road [high] metres over where the ground is now, from [ahead] metres further on. */
    fun deck(length: Float, high: Float, ahead: Float = 0f) { decks += Deck(x + ahead, x + ahead + length, -h - high) }

    /** A ring to drive around. */
    fun loop(r: Float = 4.8f) { flat(10f); loops += Loop(x, r); flat(12f) }

    /**
     * The road forks. [below] lies on a low road, [deep] metres down, and a bridge carries on over it. A small ramp and a gap lead
     * onto the bridge: whoever is fast stays up, and whoever is slow goes down, where there is something to find.
     */
    fun fork(deep: Float = 5.6f, gap: Float = 6f, below: Layout.() -> Unit = { flat(26f) }) {
        val top = h; val from = x + 7f + gap
        ramp(7f, top + 0.8f); hill(11f, top - deep)
        secrets += x + 6f
        below()
        val low = h; val rise = x
        val climb = maxOf(18f, (top - low) * 3.6f)
        hill(climb, top); flat(8f)
        var t = 0f
        while ((top - low) * (1 + cos(PI.toFloat() * t)) / 2 > UNDER) t += 0.02f
        decks += Deck(from, rise + climb * t, -top)
    }

    /** A drop [deep] metres down, with loose planks across the top. They hold only somebody who keeps moving. */
    fun canyon(deep: Float = 7f, below: Layout.() -> Unit = { flat(18f) }) {
        val top = h; val from = x
        hill(13f, top - deep)
        secrets += x + 6f
        below()
        hill(maxOf(20f, (top - h) * 3.4f), top); flat(8f)
        val planks = ((x - 10f - from) / PLANK).toInt()
        for (i in 0 until planks) decks += Deck(from + i * PLANK, from + (i + 1) * PLANK - 0.05f, -top, weak = true)
    }

    /** Three roads, one above another: a spring to the first, and one on that to the second, which slopes back down. */
    fun tower(below: Layout.() -> Unit = { flat(48f) }) {
        spring()
        val first = Deck(x + 4f, x + 30f, -h - 4f)
        springs += Spring(x + 24f, first)
        decks += first
        decks += Deck(x + 29f, x + 58f, -h - 8.4f, -h - 5f)
        val end = x + 62f
        flat(4f); below()
        if (x < end) flat(end - x)
    }

    /** Up in steps, and down again in one go. */
    fun terraces(count: Int, step: Float = 3f) {
        val base = h
        for (i in 1..count) { hill(9f, base + i * step); flat(7f) }
        hill(10f + 6f * count, base); flat(8f)
    }

    /** A long climb and a steep plunge. */
    fun plunge(high: Float = 9f) { val base = h; hill(26f, base + high); flat(7f); hill(high * 2.1f, base); flat(10f) }

    fun wave(vararg kinds: Kind, toughness: Float = 0f) { waves += Wave(x, *kinds, toughness = toughness) }
    fun hint(text: String) { hints += Hint(x, text) }

    fun track(name: String, theme: Theme, eat: Int, toughness: Float, boss: BossKind? = null, endless: Boolean = false, gearless: Boolean = endless, aim: Aim = Aim()) =
        Track.of(pieces, waves, name, hints, eat, if (endless) toughness else toughness * HARDER, boss, theme, patches, fixtures, drums, decks, springs, gates, shredder, meteors, endless, wind, dark, loops, secrets, aim, gearless)

    private companion object {
        const val UNDER = 2.7f // room for a machine under a bridge
        const val PLANK = 8f
    }
}
