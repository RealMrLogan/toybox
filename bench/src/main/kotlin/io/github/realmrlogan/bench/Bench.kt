package io.github.realmrlogan.bench

import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.Locale

/** The tablet the numbers are for: an Amazon Fire HD 10 (2023), on its side. */
const val FIRE_HD_10 = "w1280dp-h800dp-land-hdpi"

/** What a game may use in its busiest second. docs/performance.md says why. */
object Targets {
    const val GARBAGE = 1024.0      // bytes a frame
    const val SCREENS = 4.0         // times the whole screen is painted
    const val CALLS = 250.0         // things drawn a frame, flat
    const val PATHS = 25.0          // shapes among them
    const val SLOW = 1.0            // blurs, soft shadows and layers a frame
    const val DRAWS = 100.0         // 3D: things sent to the graphics chip a frame
    const val TRIANGLES = 100_000.0 // 3D: triangles a frame
}

private const val SECOND = 60
private const val LOOK = 20 // one frame in so many is looked at closely, to say which lines draw the most

/**
 * Plays scenes of one game and writes what they cost to build/bench.json, which tools/performance.py makes the scoreboard from.
 * Each number is the average over the busiest second, because a game that is smooth on average can still stutter.
 */
class Bench(private val game: String = RuntimeEnvironment.getApplication().packageName.removeSuffix(".debug")) {
    private class Scene(val name: String, val numbers: Map<String, Double>, val garbage: List<String>)
    private val scenes = ArrayList<Scene>()

    /**
     * Before each frame [play] does what a player would, and says whether the scene still goes on. Then [frame] moves the game on and
     * draws it. This takes [seconds] twice, once for what is drawn and how long it takes and once for the garbage, after a warm-up.
     */
    fun scene(name: String, seconds: Int = 10, play: () -> Boolean = { true }, frame: (Easel) -> Unit) {
        val metrics = RuntimeEnvironment.getApplication().resources.displayMetrics
        val easel = Easel(metrics.widthPixels, metrics.heightPixels); val screen = metrics.widthPixels.toDouble() * metrics.heightPixels
        val n = seconds * SECOND
        var on = true; var warm = 0
        while (on && warm++ < n / 2) { on = play(); frame(easel) }
        check(on) { "$name was over before it could be measured" }
        val rows = ArrayList<DoubleArray>()
        while (on && rows.size < n) {
            Chip.clear(); easel.load.clear()
            on = play(); val from = System.nanoTime(); frame(easel); val took = System.nanoTime() - from
            val l = easel.load
            rows += doubleArrayOf(l.pixels / screen, l.paths.toDouble(), l.slow.toDouble(), l.calls.toDouble(), took / 1e6, Chip.draws.toDouble(), Chip.triangles.toDouble())
        }
        var frames = 0
        val blame = HashMap<String, DoubleArray>(); var looks = 0
        val found = Garbage.during(game) {
            while (on && frames < n) { on = play(); if (frames++ % LOOK == 0) { easel.load.blame = blame; looks++ }; frame(easel); easel.load.blame = null }
        }
        check(frames >= SECOND) { "$name was over after ${rows.size} and $frames frames" }
        val names = listOf("screens", "paths", "slow", "calls", "ms", "draws", "triangles")
        val numbers = LinkedHashMap<String, Double>()
        for ((i, k) in names.withIndex()) numbers[k] = busiest(rows, i)
        numbers["garbage"] = found.bytes.toDouble() / frames
        scenes += Scene(name, numbers, found.places.take(8).map { (where, bytes) -> "$where ${bytes / frames} B" })
        println("bench $name: " + numbers.entries.joinToString { (k, v) -> "$k ${String.format(Locale.ROOT, "%.2f", v)}" })
        for (g in scenes.last().garbage) println("bench    $g")
        for ((i, what) in listOf("screens", "calls").withIndex()) println("bench    most $what: " + blame.entries.sortedByDescending { it.value[i] }.take(8).joinToString { "${it.key} ${String.format(Locale.ROOT, "%.2f", it.value[i] / looks)}" })
    }

    private fun busiest(rows: List<DoubleArray>, i: Int): Double {
        val w = minOf(SECOND, rows.size); var sum = 0.0; var most = 0.0
        for (k in rows.indices) { sum += rows[k][i]; if (k >= w) sum -= rows[k - w][i]; if (k >= w - 1) most = maxOf(most, sum / w) }
        return most
    }

    private val limits = listOf("garbage" to Targets.GARBAGE, "screens" to Targets.SCREENS, "calls" to Targets.CALLS, "paths" to Targets.PATHS, "slow" to Targets.SLOW, "draws" to Targets.DRAWS, "triangles" to Targets.TRIANGLES)

    /** Writes the numbers down, then fails if the game does more than the tablet can take. Time isn't checked: it depends on the computer. */
    fun finish() {
        val out = scenes.joinToString(",\n  ", "[\n  ", "\n]\n") { s ->
            "{\"scene\": \"${s.name}\", " + s.numbers.entries.joinToString { (k, v) -> "\"$k\": ${String.format(Locale.ROOT, "%.2f", v)}" } + ", \"from\": [" + s.garbage.joinToString { "\"$it\"" } + "]}"
        }
        File("build").mkdirs(); File("build/bench.json").writeText(out)
        val misses = ArrayList<String>()
        for (s in scenes) for ((k, most) in limits)
            if (s.numbers.getValue(k) > most) misses += "${s.name}: $k ${String.format(Locale.ROOT, "%.1f", s.numbers.getValue(k))}, not $most"
        if (misses.isNotEmpty()) throw AssertionError("Too much for the tablet (docs/performance.md):\n" + misses.joinToString("\n"))
    }
}
