package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.run.flat as level
import io.github.realmrlogan.jawbreaker.run.hill as rise
import io.github.realmrlogan.jawbreaker.run.ramp as kick

enum class Theme { SCRAPYARD, FOUNDRY, DEPOT, REFINERY }

/** Eight tracks in one place. The last one is a boss. */
interface World {
    val title: String
    val names: List<String>
    fun track(index: Int): Track
}

/** Every world in order. Tracks are numbered straight through all of them. */
object Worlds {
    const val TRACKS = 8
    val all: List<World> = listOf(Scrapyard, Foundry, Depot, Refinery)
    val size = all.size * TRACKS

    fun track(index: Int) = all[index / TRACKS].track(index % TRACKS)
    fun name(index: Int) = all[index / TRACKS].names[index % TRACKS]
}

/** Lays a track out from left to right: each call adds ground, or puts something where the ground ends so far. */
internal class Layout {
    private val pieces = ArrayList<Piece>()
    private val waves = ArrayList<Wave>()
    private val hints = ArrayList<Hint>()
    private val patches = ArrayList<Patch>()
    private val fixtures = ArrayList<Fixture>()
    private val drums = ArrayList<Float>()
    private var x = 0f
    private var h = 0f

    private fun add(piece: Piece) { pieces += piece; x += piece.length; h = piece.height }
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
    fun flatcars(length: Float, speed: Float) = patch(Footing.FLATCARS, length, speed)
    private fun patch(footing: Footing, length: Float, speed: Float = 0f) { patches += Patch(footing, x, x + length, speed); flat(length) }

    fun ladle() = fixture(Rig.LADLE)
    fun crossing() = fixture(Rig.CROSSING)
    fun vent() = fixture(Rig.VENT)
    private fun fixture(rig: Rig) { fixtures += Fixture(rig, x, x * 0.37f % rig.cycleS) }

    fun drum() { drums += x }
    fun wave(vararg kinds: Kind) { waves += Wave(x, *kinds) }
    fun hint(text: String) { hints += Hint(x, text) }

    fun track(name: String, theme: Theme, eat: Int, toughness: Float, boss: BossKind?) =
        Track.of(pieces, waves, name, hints, eat, toughness, boss, theme, patches, fixtures, drums)
}
