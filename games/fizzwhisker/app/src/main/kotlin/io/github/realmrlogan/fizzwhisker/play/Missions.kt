package io.github.realmrlogan.fizzwhisker.play

/** Something to do. [once] means that it has to be done in a single run. */
class Mission(val stat: Stat, val n: Int, val once: Boolean) {
    val text: String get() {
        val end = if (once) " in one run" else ""
        return when (stat) {
            Stat.METRES -> "Fly $n metres$end"
            Stat.CAPS -> "Pick up $n caps$end"
            Stat.FOAMED -> "Foam $n robots$end"
            Stat.WHISKERS -> if (n == 1) "Get past a trap by a whisker" else "Get past $n traps by a whisker$end"
            Stat.RIDES -> if (n == 1) "Find a crate and take the ride" else "Take $n rides$end"
            Stat.SMASHED -> "Smash $n traps$end"
            Stat.BOSS_HITS -> "Hit bosses $n times$end"
            Stat.BOSSES -> if (n == 1) "Beat a boss" else "Beat $n bosses$end"
            Stat.FIZZES -> if (n == 1) "Have FIZZ TIME" else "Have FIZZ TIME $n times$end"
            Stat.DODGED -> "Dodge $n corks and beams$end"
            Stat.PLACES -> if (n == 1) "Get to a new place" else "Get to $n new places$end"
            Stat.FLOOR -> "Run $n metres on the floor$end"
            Stat.CEILING -> "Rub along the ceiling for $n metres$end"
            Stat.POOR -> "Fly $n metres without picking up a cap"
            Stat.RIDDEN -> "Go $n metres in a ride$end"
            Stat.GIFTS -> "Grab $n gifts$end"
            Stat.PERFECTS -> if (n == 1) "Hit the middle in a last gasp" else "Hit the middle in $n last gasps"
        }
    }

    companion object {
        private infix fun Stat.run(n: Int) = Mission(this, n, true)
        private infix fun Stat.all(n: Int) = Mission(this, n, false)
        /** Three for each issue. After the last, a new volume begins, and everything takes half as much again. Saved by their place, so only change them with care. */
        val ALL = listOf(
            Stat.METRES run 200, Stat.CAPS all 100, Stat.FOAMED all 10,
            Stat.WHISKERS all 3, Stat.RIDES all 1, Stat.METRES run 420,
            Stat.CAPS run 120, Stat.FLOOR run 60, Stat.BOSS_HITS all 3,
            Stat.DODGED all 10, Stat.GIFTS all 8, Stat.FOAMED run 20,
            Stat.BOSSES all 1, Stat.WHISKERS run 5, Stat.RIDDEN all 500,
            Stat.PLACES all 2, Stat.CEILING run 40, Stat.CAPS run 250,
            Stat.FIZZES all 2, Stat.POOR all 60, Stat.METRES run 700,
            Stat.PERFECTS all 1, Stat.RIDES run 3, Stat.SMASHED all 30,
            Stat.FOAMED run 45, Stat.DODGED run 12, Stat.BOSSES run 2,
            Stat.CAPS all 2000, Stat.FLOOR run 150, Stat.WHISKERS all 40,
            Stat.METRES run 1100, Stat.GIFTS run 10, Stat.BOSS_HITS run 8,
            Stat.RIDDEN run 600, Stat.CEILING all 300, Stat.FOAMED all 200,
            Stat.SMASHED run 30, Stat.POOR run 120, Stat.PLACES run 3,
            Stat.WHISKERS run 20, Stat.FIZZES run 2, Stat.CAPS run 700,
            Stat.BOSSES all 10, Stat.PERFECTS all 5, Stat.METRES run 1600,
            Stat.DODGED run 30, Stat.RIDES all 25, Stat.FOAMED run 90,
            Stat.BOSS_HITS run 14, Stat.FLOOR all 1500, Stat.GIFTS all 80,
            Stat.PLACES run 4, Stat.CAPS run 1100, Stat.CEILING run 150,
            Stat.SMASHED all 250, Stat.RIDDEN run 1000, Stat.WHISKERS run 35,
            Stat.METRES run 2600, Stat.FIZZES run 4, Stat.BOSSES run 5,
        )
        const val AT_ONCE = 3
        val ISSUES = ALL.size / AT_ONCE
    }
}
