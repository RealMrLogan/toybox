package io.github.realmrlogan.wigglewatt.play

const val PER_DISTRICT = 9

/** The parts of the city, in the order they open. Saved by place in the list, so only add at the end. */
enum class District(val title: String) {
    NOODLE("Noodle Alley"), ARCADE("The Arcade"), HARBOUR("Glass Harbour"), FAIR("The Funfair"), STATION("Midnight Station"), TOWER("The Power House"),
}

/** What a round asks for. */
enum class Goal { GROW, SIGNS, MOTHS, CATCH, CROWN, BOSS, ENDLESS }

/** How a rival behaves. [NIBBLER] minds its own business, [DASHER] races for big sparks, [CUTTER] crosses in front of others, and [COILER] is long and wraps round them. */
enum class Temper { NIBBLER, DASHER, CUTTER, COILER }

enum class BossKind(val title: String, val hits: Int, val r: Float) {
    SLURP("Big Slurp", 4, 1.9f), TILT("Tilt", 5, 1.8f), FIZZ("Old Fizz", 5, 1.7f), WHIRL("Madame Whirl", 6, 1.8f), EXPRESS("The Night Express", 6, 1.6f), DIM("The Big Dim", 9, 2.1f),
}

/** One round. [spec] says what's in the arena, one word and a number at a time; see [ROUNDS]. */
class Level(val index: Int, val spec: String, val rush: Boolean = false, val district: District = District.entries[index % ROUNDS.size / PER_DISTRICT]) {
    val number = index % ROUNDS.size + 1
    private val words = spec.trim().split(Regex("\\s+")).chunked(2).associate { (a, b) -> a to b.toFloat() }
    fun count(word: String) = words[word]?.toInt() ?: 0

    val goal = Goal.entries.first { it.name.lowercase() in words }
    val target = count(goal.name.lowercase())
    val boss = if (goal == Goal.BOSS) BossKind.entries[target] else null
    val endless get() = goal == Goal.ENDLESS
    /** The arena is round, this far from the middle to the wall. */
    val size = words.getValue("size") * 1.12f
    /** How clever the rivals are, from 0 to 1. */
    val wit = ((words["wit"] ?: 0f) + if (rush) 0.22f else 0f).coerceAtMost(1f)
    /** Seconds to beat for the third star. */
    val par = ((words["par"] ?: 90f) * if (rush) 0.9f else 1f).toInt()
    val fuses = if (endless) 1 else if (rush) 3 else 5
    val dark = "dark" in words
    val title = if (endless) "All Night" else (if (rush) "Rush hour " else "Round ") + number

    companion object {
        val ALL: List<Level> = ROUNDS.mapIndexed { i, s -> Level(i, s) }
        /** The same rounds with quicker, cleverer rivals and fewer fuses. Opens after the last boss. */
        val RUSH: List<Level> = ROUNDS.mapIndexed { i, s -> Level(ROUNDS.size + i, s, rush = true) }
        fun endless(d: District) = Level(0, "endless 0 size 46 wit .35 nibbler 3 dasher 3 cutter 3 coiler 2 bulbs 4" + when (d) {
            District.NOODLE -> ""; District.ARCADE -> " bumpers 9"; District.HARBOUR -> " belts 6"; District.FAIR -> " spinners 4"; District.STATION -> " trains 2"; District.TOWER -> " dark 1 bumpers 4 spinners 2"
        }, district = d)
    }
}

/**
 * Every round, nine to a district. First the goal and how much of it, then:
 * size of the arena, wit of the rivals, par in seconds, how many rivals of each temper, and what stands about.
 * Never reorder or remove: stars are saved by the place in this list.
 */
val ROUNDS = """
grow 30 size 24 wit 0 par 45 nibbler 3
signs 3 size 26 wit 0 par 60 nibbler 3
grow 45 size 28 wit .05 par 60 nibbler 4 dasher 1 bulbs 1
moths 4 size 26 wit .05 par 60 nibbler 4 dasher 1
catch 3 size 26 wit .1 par 75 nibbler 5 dasher 2 bulbs 1
signs 5 size 30 wit .12 par 100 nibbler 4 dasher 2 bulbs 1
crown 30 size 28 wit .15 par 85 nibbler 4 dasher 3
catch 5 size 28 wit .2 par 100 nibbler 4 dasher 3 cutter 1 bulbs 1
boss 0 size 25 wit .1 par 90 nibbler 3

grow 60 size 30 wit .15 par 80 nibbler 4 dasher 3 bumpers 5
signs 4 size 29 wit .18 par 85 nibbler 4 dasher 2 cutter 1 bumpers 6
moths 6 size 29 wit .2 par 90 nibbler 4 dasher 3 bumpers 6 bulbs 1
catch 6 size 29 wit .22 par 100 nibbler 4 dasher 3 cutter 1 bumpers 6 bulbs 1
crown 40 size 30 wit .25 par 95 nibbler 3 dasher 4 cutter 1 bumpers 6
signs 6 size 32 wit .27 par 125 nibbler 4 dasher 3 cutter 2 bumpers 7 bulbs 1
grow 90 size 32 wit .3 par 110 nibbler 3 dasher 4 cutter 2 bumpers 8
catch 8 size 30 wit .32 par 125 nibbler 4 dasher 3 cutter 2 bumpers 9 bulbs 2
boss 1 size 27 wit .2 par 110 nibbler 3 dasher 1 bumpers 4

signs 5 size 32 wit .25 par 100 nibbler 4 dasher 2 cutter 1 belts 4
grow 85 size 33 wit .27 par 100 nibbler 4 dasher 3 cutter 1 belts 5 bulbs 1
moths 8 size 32 wit .29 par 110 nibbler 4 dasher 2 cutter 2 belts 5 bulbs 1
crown 50 size 33 wit .32 par 110 nibbler 3 dasher 3 cutter 2 belts 5
catch 8 size 32 wit .33 par 130 nibbler 4 dasher 2 cutter 2 coiler 1 belts 5 bulbs 1
signs 7 size 35 wit .36 par 145 nibbler 4 dasher 2 cutter 2 coiler 1 belts 6 bulbs 1
grow 120 size 35 wit .38 par 130 nibbler 3 dasher 3 cutter 3 coiler 1 belts 6
catch 10 size 33 wit .41 par 150 nibbler 3 dasher 3 cutter 3 coiler 1 belts 6 bulbs 2
boss 2 size 28 wit .27 par 125 nibbler 3 dasher 1 belts 3

grow 100 size 34 wit .34 par 115 nibbler 4 dasher 2 cutter 1 spinners 3 bulbs 1
moths 8 size 33 wit .36 par 115 nibbler 4 dasher 2 cutter 1 spinners 3
signs 6 size 34 wit .38 par 125 nibbler 3 dasher 3 cutter 1 coiler 1 spinners 4 bulbs 1
catch 9 size 34 wit .4 par 145 nibbler 3 dasher 3 cutter 2 coiler 1 spinners 4 bulbs 1
crown 60 size 35 wit .42 par 125 nibbler 3 dasher 3 cutter 2 coiler 1 spinners 4
grow 140 size 36 wit .44 par 145 nibbler 3 dasher 3 cutter 2 coiler 1 spinners 5 bulbs 1
signs 8 size 36 wit .47 par 165 nibbler 3 dasher 3 cutter 2 coiler 1 spinners 5 bulbs 1
catch 11 size 35 wit .48 par 175 nibbler 3 dasher 3 cutter 3 coiler 1 spinners 5 bulbs 2
boss 3 size 29 wit .34 par 140 nibbler 3 dasher 1 cutter 1 spinners 1

signs 7 size 36 wit .45 par 140 nibbler 3 dasher 3 cutter 2 coiler 1 trains 1 bulbs 1
crown 60 size 35 wit .47 par 120 nibbler 3 dasher 3 cutter 2 coiler 1 trains 1
moths 10 size 35 wit .48 par 140 nibbler 3 dasher 3 cutter 2 coiler 1 trains 2 bulbs 1
catch 10 size 35 wit .49 par 170 nibbler 3 dasher 3 cutter 3 coiler 1 trains 2 bulbs 1
grow 160 size 37 wit .51 par 160 nibbler 3 dasher 3 cutter 3 coiler 1 trains 2 bulbs 1
signs 9 size 38 wit .53 par 180 nibbler 3 dasher 3 cutter 3 coiler 1 trains 2 belts 2 bulbs 1
crown 75 size 37 wit .55 par 145 nibbler 2 dasher 4 cutter 3 coiler 1 trains 2 bumpers 4
catch 13 size 36 wit .57 par 195 nibbler 2 dasher 3 cutter 3 coiler 1 trains 3 bulbs 2
boss 4 size 31 wit .41 par 150 nibbler 3 dasher 1 cutter 1 trains 1

grow 150 size 36 wit .53 par 150 nibbler 3 dasher 3 cutter 3 coiler 1 dark 1 bulbs 1
signs 8 size 37 wit .57 par 165 nibbler 3 dasher 3 cutter 3 coiler 1 dark 1 bumpers 5 bulbs 1
moths 11 size 36 wit .59 par 155 nibbler 3 dasher 3 cutter 3 coiler 1 dark 1 spinners 3 bulbs 1
catch 13 size 36 wit .61 par 190 nibbler 2 dasher 3 cutter 3 coiler 2 dark 1 belts 4 bulbs 1
crown 80 size 38 wit .66 par 155 nibbler 2 dasher 4 cutter 3 coiler 1 dark 1 trains 1 spinners 2
signs 10 size 39 wit .68 par 210 nibbler 2 dasher 3 cutter 3 coiler 2 dark 1 trains 1 bumpers 5 bulbs 2
grow 220 size 39 wit .71 par 210 nibbler 2 dasher 4 cutter 3 coiler 2 dark 1 spinners 3 belts 3 bulbs 1
catch 16 size 38 wit .75 par 230 nibbler 2 dasher 3 cutter 4 coiler 2 dark 1 spinners 2 trains 2 bulbs 2
boss 5 size 32 wit .57 par 220 nibbler 3 dasher 1 cutter 1 dark 1 bumpers 3
""".trim().lines().filter { it.isNotBlank() }
