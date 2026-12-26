package io.github.realmrlogan.toybox.library

/** One stretch of play, as the `Meter` in gamekit reported it: one name=value a line. Lines it doesn't know are left alone. */
class PlayReport private constructor(private val lines: Map<String, String>) {
    private fun number(name: String) = lines[name]?.toLongOrNull()
    val version get() = lines["version"].orEmpty()
    val device get() = lines["device"].orEmpty()
    val android get() = lines["android"].orEmpty()
    val hz = number("hz") ?: 0
    val frames = number("frames") ?: 0
    val turns = number("turns") ?: 0
    val worstSecond = number("worstSecond") ?: 0
    val longestMs = number("longestMs") ?: 0

    companion object {
        /** Null when it isn't a report. */
        fun from(text: String) = PlayReport(text.lines().filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') })
            .takeIf { it.hz in 24..480 && it.turns > 0 && it.frames in 0..it.turns && it.worstSecond in 0..it.hz && it.longestMs >= 0 }
    }
}

enum class Verdict(val words: String) { SMOOTH("Smooth"), HICCUPS("Small hiccups"), STUTTERS("Stutters") }

/** The least a game should manage on a real tablet. docs/performance.md says why. */
private const val SMOOTH_SHARE = 0.95; private const val SMOOTH_WORST = 0.75; private const val SMOOTH_LONGEST_MS = 100
private const val FAIR_SHARE = 0.85; private const val FAIR_WORST = 0.5; private const val FAIR_LONGEST_MS = 250

/** How smoothly the newest version of a game has run so far, from its last few [plays], the newest last. */
class Speed(plays: List<PlayReport>) {
    private val plays = plays.filter { it.version == plays.last().version && it.device == plays.last().device && it.hz == plays.last().hz }
    val version = plays.last().version
    val device = plays.last().device
    val android = plays.last().android
    val hz = plays.last().hz

    private val share = this.plays.sumOf { it.frames } / this.plays.sumOf { it.turns }.toDouble()
    /** Pictures a second, on average. */
    val fps = Math.round(share * hz)
    val worstSecond = this.plays.minOf { it.worstSecond }
    val longestMs = this.plays.maxOf { it.longestMs }
    val minutes = this.plays.sumOf { it.turns } / hz / 60.0

    val verdict = when {
        share >= SMOOTH_SHARE && worstSecond >= SMOOTH_WORST * hz && longestMs <= SMOOTH_LONGEST_MS -> Verdict.SMOOTH
        share >= FAIR_SHARE && worstSecond >= FAIR_WORST * hz && longestMs <= FAIR_LONGEST_MS -> Verdict.HICCUPS
        else -> Verdict.STUTTERS
    }

    /** For the list in Settings. */
    val details get() = "$fps of $hz pictures a second, $worstSecond in the slowest second. Longest pause: ${seconds(longestMs)}."
}

private fun seconds(ms: Long) = "${ms / 1000}.${"%02d".format(ms % 1000 / 10)} s"

/** The scoreboard as text, to send to somebody: the stuttering games first. */
fun scoreboard(speeds: List<Pair<String, Speed>>): String = buildString {
    appendLine("How smoothly the Toybox games run")
    for (d in speeds.map { "${it.second.device}, Android ${it.second.android}, ${it.second.hz} Hz" }.distinct()) appendLine(d)
    for ((name, s) in speeds) {
        appendLine()
        appendLine("$name ${s.version}: ${s.verdict.words}")
        appendLine("${s.details} Played ${"%.1f".format(s.minutes)} min.")
    }
}.trimEnd()

/** The ones that stutter most first. */
fun byNeed(speeds: List<Pair<String, Speed>>) = speeds.sortedWith(
    compareByDescending<Pair<String, Speed>> { it.second.verdict }.thenBy { it.second.fps.toDouble() / it.second.hz }.thenBy { it.first.lowercase() })
