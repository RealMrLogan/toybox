package io.github.realmrlogan.wigglewatt.play

import org.junit.Assume.assumeTrue
import org.junit.Test

/** Prints how scripted players of three skills get on with every round. Run it with -Ptune=all, rush or a goal after changing a number in the rules. */
class Tune {
    @Test fun table() {
        assumeTrue(System.getProperty("tune") != null)
        val goes = 5; var longAll = 0.0
        for (l in when (val t = System.getProperty("tune")) { "all" -> Level.ALL; "rush" -> Level.RUSH; else -> (Level.ALL + Level.RUSH).filter { it.goal.name.lowercase() == t } }) {
            val line = StringBuilder("%-14s %-6s %-9s par %3d ".format(l.title, l.goal.name.lowercase(), "${l.target}", l.par))
            for (skill in floatArrayOf(0.2f, 0.55f, 0.95f)) { // tries again until it's won, and gets the help that a player would
                val by = IntArray(5)
                val all = (0 until goes).toList().parallelStream().map { i ->
                    var time = 0f; var tries = 0; var last: Arena
                    do { last = Arena(l, 100 + i * 10 + tries, easier = tries); val p = Autopilot(last, skill, i); p.play(300f); synchronized(by) { for (k in 0..4) by[k] += p.by[k] }; time += last.time; tries++ } while (last.phase != Phase.WON && tries < 7)
                    floatArrayOf(tries + if (last.phase == Phase.WON) 0f else 3f, time, last.time)
                }.toList()
                line.append("| tries %4.1f, %4.0fs, last %3.0fs %-13s".format(all.map { it[0] }.average(), all.map { it[1] }.average(), all.map { it[2] }.average(), by.joinToString(",")))
                if (skill == 0.55f) longAll += all.map { it[1] }.average()
            }
            println(line)
        }
        println("Round all: ${(longAll / 60).toInt()} minutes")
    }
}
