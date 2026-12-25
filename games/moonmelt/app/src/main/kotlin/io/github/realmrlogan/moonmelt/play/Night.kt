package io.github.realmrlogan.moonmelt.play

const val PER_PLACE = 6

/** Where the jar stands. Each place changes how glass moves. [afloat] turns the jar over: glass rises to its top. */
enum class Place(val title: String, val pull: Float, val drag: Float, val afloat: Boolean = false, val sway: Float = 0f) {
    ROOFTOPS("Lamplight Roofs", 30f, 0.15f),
    POND("Frosty Pond", 30f, 0.15f),
    TOWER("Clock Tower", 30f, 0.15f),
    LAGOON("Floating Lagoon", 11f, 1.1f, afloat = true),
    HARBOUR("Cloud Harbour", 28f, 0.15f, sway = 0.17f),
}

/** What wins a night. */
sealed interface Goal { val n: Int }
/** Melt glass until there have been [n] of [glim]. */
class Make(val glim: Glim, override val n: Int = 1) : Goal
/** Thaw [n] frosted animals. */
class Thaw(override val n: Int) : Goal
/** Burn away [n] lumps of soot. */
class Burn(override val n: Int) : Goal

/**
 * One night, which is one level. [biggest] is the biggest animal that's handed out, counted from 1 for a Spark.
 * [par] is how many drops the second star allows, and [streak] how many melts in a row win the third.
 * [frost] animals and [soot] lumps lie in the jar from the start, and another lump falls every [sootEvery] drops.
 */
class Night(
    val goal: Goal, val jar: Jar, val biggest: Int, val par: Int, val streak: Int = 4,
    val frost: Int = 0, val soot: Int = 0, val sootEvery: Int = 0, val pegs: List<Peg> = emptyList(), val start: List<Glim> = emptyList(),
) {
    var index = 0; private set
    val place get() = if (index < 0) Place.ROOFTOPS else Place.entries[index / PER_PLACE]
    val step get() = index % PER_PLACE
    val title get() = "Night ${index + 1}"

    companion object {
        private fun gear(x: Float, y: Float, r: Float, spin: Float) = Peg(x, y, r, spin)
        private fun peg(x: Float, y: Float, r: Float) = Peg(x, y, r)

        /** Thirty nights, as long as the Moon takes to grow full. Progress is saved by place in this list. */
        val ALL = listOf(
            // Lamplight Roofs: how melting works.
            Night(Make(Glim.SNAIL), Jar.TUMBLER, 2, par = 9, streak = 2),
            Night(Make(Glim.BAT), Jar.TUMBLER, 3, par = 15, streak = 3),
            Night(Make(Glim.FROG), Jar.BOWL, 3, par = 24),
            Night(Make(Glim.BAT, 3), Jar.TWIN, 3, par = 34),
            Night(Make(Glim.FISH), Jar.VASE, 4, par = 29, streak = 5),
            Night(Make(Glim.BUNNY), Jar.PEAR, 4, par = 48, streak = 5),
            // Frosty Pond: hot glass thaws frost.
            Night(Thaw(6), Jar.TUB, 3, par = 10, frost = 6),
            Night(Make(Glim.FISH), Jar.TUMBLER, 4, par = 23, frost = 5),
            Night(Thaw(8), Jar.BOWL, 4, par = 12, streak = 5, frost = 8),
            Night(Make(Glim.FROG, 3), Jar.TWIN, 4, par = 38, streak = 5, frost = 6),
            Night(Thaw(12), Jar.PEAR, 4, par = 18, streak = 5, frost = 12),
            Night(Make(Glim.OWL), Jar.TUMBLER, 5, par = 48, streak = 5, frost = 8),
            // Clock Tower: gears that turn, and soot to burn away.
            Night(Make(Glim.FISH), Jar.TUMBLER, 4, par = 40, pegs = listOf(gear(0f, 2.2f, 1.3f, 0.22f))),
            Night(Burn(8), Jar.BOWL, 4, par = 16, streak = 3, soot = 5, sootEvery = 5),
            Night(Make(Glim.FROG, 3), Jar.TUB, 4, par = 54, streak = 5, pegs = listOf(gear(-2.7f, 2.6f, 1.05f, 0.25f), gear(2.7f, 2.6f, 1.05f, -0.25f))),
            Night(Burn(9), Jar.TUMBLER, 4, par = 26, soot = 5, sootEvery = 6, pegs = listOf(gear(0f, 1.2f, 1.7f, -0.2f))),
            Night(Make(Glim.BUNNY), Jar.BELL, 5, par = 48, streak = 5, pegs = listOf(peg(-2.6f, 5.2f, 0.5f), peg(2.6f, 5.2f, 0.5f), peg(0f, 3.4f, 0.5f))),
            Night(Make(Glim.OWL), Jar.TUB, 5, par = 66, streak = 5, soot = 3, sootEvery = 12, pegs = listOf(gear(0f, 1.4f, 1.6f, 0.2f))),
            // Floating Lagoon: glass floats up.
            Night(Make(Glim.FISH), Jar.BOWL, 4, par = 40),
            Night(Thaw(8), Jar.TWIN, 4, par = 18, frost = 8),
            Night(Make(Glim.BUNNY), Jar.VASE, 4, par = 58, streak = 5, soot = 3),
            Night(Burn(10), Jar.PEAR, 4, par = 31, soot = 6, sootEvery = 7),
            Night(Make(Glim.FISH, 4), Jar.TUB, 5, par = 82, streak = 5, pegs = listOf(gear(0f, 3f, 1.1f, 0.2f))),
            Night(Make(Glim.OWL), Jar.BOWL, 5, par = 58, streak = 5, frost = 6, soot = 3),
            // Cloud Harbour: the jar rocks.
            Night(Make(Glim.BUNNY), Jar.TUMBLER, 4, par = 46, streak = 5),
            Night(Burn(15), Jar.BOWL, 4, par = 34, soot = 9, sootEvery = 5),
            Night(Thaw(12), Jar.TUB, 5, par = 17, streak = 5, frost = 12),
            Night(Make(Glim.OWL), Jar.PEAR, 5, par = 64, streak = 5, soot = 3, sootEvery = 14),
            Night(Make(Glim.CAT), Jar.TUMBLER, 5, par = 60, streak = 6, frost = 5, start = listOf(Glim.OWL)),
            Night(Make(Glim.MOON), Jar.TUB, 5, par = 45, streak = 6, start = listOf(Glim.CAT, Glim.OWL, Glim.BUNNY, Glim.FISH)),
        ).onEachIndexed { i, n -> n.index = i }

        /** The Long Night: no goal but the best score. */
        val LONG = Night(Make(Glim.MOON, Int.MAX_VALUE), Jar.TUMBLER, 5, par = 0).apply { index = -1 }
    }
}
