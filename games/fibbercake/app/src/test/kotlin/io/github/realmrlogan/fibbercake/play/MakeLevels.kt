package io.github.realmrlogan.fibbercake.play

import java.io.File
import kotlin.random.Random

/** What each level of each world is like. "?" is a round of Spot the Fibber. */
private val PLAN: List<List<Wish?>> = listOf(
    // Corner Café: one mouth, at first the right way up
    listOf(Wish(1), Wish(1), Wish(1, turn = 40f), Wish(2), null, Wish(2, turn = 40f), Wish(2, turn = 90f), Wish(2, turn = 120f), null, Wish(3, turn = 60f), Wish(3, turn = 120f), Wish(3, 2, turn = 60f, big = true)),
    // Toy Shelf: two mouths for one cake
    listOf(Wish(2, 2), Wish(2, 2, turn = 30f), Wish(2, 2, turn = 60f), Wish(3, turn = 180f), null, Wish(3, 2, turn = 45f), Wish(3, 2, turn = 90f), Wish(3, 2, turn = 120f), null, Wish(3, 2, turn = 180f), Wish(4, 2, turn = 120f), Wish(3, 3, turn = 90f, big = true)),
    // Potting Shed: hard sweets
    listOf(Wish(1, pebbles = 1), Wish(2, pebbles = 1, turn = 30f), Wish(2, pebbles = 2, turn = 60f), Wish(2, 2, pebbles = 1, turn = 40f), null, Wish(3, pebbles = 2, turn = 90f), Wish(3, 2, pebbles = 2, turn = 60f), Wish(3, 2, pebbles = 2, turn = 120f), null, Wish(3, 2, pebbles = 3, turn = 120f), Wish(4, 2, pebbles = 2, turn = 120f), Wish(3, 3, pebbles = 2, turn = 90f, big = true)),
    // Beach Hut: shy guests
    listOf(Wish(1, shy = true), Wish(2, shy = true), Wish(2, shy = true, turn = 60f), Wish(2, 2, shy = true), null, Wish(2, 2, shy = true, turn = 60f), Wish(3, shy = true, turn = 120f), Wish(3, 2, shy = true, turn = 40f), null, Wish(3, 2, shy = true, turn = 90f), Wish(4, 2, shy = true, turn = 60f), Wish(4, 3, shy = true, turn = 60f, big = true)),
    // Clockwork Attic: it turns
    listOf(Wish(1, spin = 7f), Wish(1, spin = -9f, turn = 60f), Wish(2, spin = 8f), Wish(2, spin = -10f, turn = 90f), null, Wish(2, 2, spin = 9f, turn = 60f), Wish(3, spin = 11f, turn = 120f), Wish(3, 2, spin = -11f, turn = 90f), null, Wish(3, 2, spin = 13f, turn = 180f), Wish(3, 2, spin = -14f, turn = 90f, pebbles = 1), Wish(4, 3, spin = 12f, turn = 90f, big = true)),
    // Moonlight Camp: three mouths, and everything together
    listOf(Wish(3, 3, turn = 40f), Wish(3, 3, turn = 90f), Wish(3, 2, turn = 90f, shy = true, pebbles = 1), Wish(4, 3, turn = 90f), null, Wish(4, 3, turn = 180f), Wish(3, 2, turn = 120f, spin = 12f, shy = true), Wish(4, 3, turn = 90f, pebbles = 2), null, Wish(4, 3, turn = 120f, shy = true), Wish(4, 3, turn = 120f, spin = -13f), Wish(5, 4, turn = 120f, pebbles = 1, big = true)),
)
/** Which of the world's six cakes: every one comes twice, and never twice running. */
private val CAKES = listOf(0, 1, 2, 3, 4, 5, 1, 3, 0, 5, 2, 4)

/** Writes Levels.kt. Arguments: the file, then the numbers of the levels to make again, or none for all. */
fun main(args: Array<String>) {
    val file = File(args[0]); val again = args.drop(1).map { it.toInt() - 1 }.toSet(); val old = Regex("\"\"\"\n(.*)\n\"\"\"", RegexOption.DOT_MATCHES_ALL).find(file.readText())!!.groupValues[1].lines()
    val new = (0 until 72).toList().parallelStream().map { i ->
        val world = World.entries[i / PER_WORLD]; val cake = world.cakes[CAKES[i % PER_WORLD]]; val wish = PLAN[i / PER_WORLD][i % PER_WORLD]
        if (again.isNotEmpty() && i !in again) old[i]
        else if (wish == null) cake.name
        else (0 until 60).firstNotNullOfOrNull { k ->
            val l = Maker.make(i, cake, OUTLINES[cake], wish, Random(i * 1000 + k + if (again.isEmpty()) 0 else 500), 500)
            // A player whose hand shakes has to win it nearly every time, and a steady one with every star.
            val read = Level.read(i, l.toString()); val steady = Chef().play(Stage(read.fresh(), OUTLINES[cake])); val shaky = (0 until 30).count { t -> Chef(26f, Random(t)).play(Stage(read.fresh(), OUTLINES[cake])).won }
            if (steady.stars == 7 && shaky >= 25) l.toString() else null
        } ?: error("no good level ${i + 1}")
    }.toList()
    file.writeText("package io.github.realmrlogan.fibbercake.play\n\n/** Made by MakeLevels in the tests: change that, and not this. Each line is a level; [Level] says how to read it. */\ninternal const val LEVELS = \"\"\"\n${new.joinToString("\n")}\n\"\"\"\n")
}
