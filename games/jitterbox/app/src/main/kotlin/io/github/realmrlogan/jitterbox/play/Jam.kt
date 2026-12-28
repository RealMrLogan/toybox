package io.github.realmrlogan.jitterbox.play

import kotlin.random.Random

private const val LONG = 90      // parts in a jam session: over ten minutes, so that nobody runs out
private const val WARM_UP = 4    // parts from the first two songs
const val JAM_TAKES = 3

private val chords = listOf("C6")
private fun plain(riffs: String) = riffs.replace("n", "..").replace("N", "...").replace("*", "")

/** Parts of all the songs in a new order every time, harder as it goes on. There are no notes to collect. */
fun jam(songs: List<Song>, dice: Random): Chart {
    val make = ChartMaker(); var last: Section? = null
    for (k in 0 until LONG) {
        // Further into the list of songs, and further into each song, it gets harder.
        val most = if (k < WARM_UP) 2 else (2 + (k - WARM_UP) * .9f).toInt().coerceAtMost(songs.size); val least = (k / 6).coerceAtMost(most - 2)
        var s: Section
        do { val song = songs[dice.nextInt(least, most)]; s = song.chart.sections[dice.nextInt(song.chart.sections.size)] } while (s === last || last != null && k < WARM_UP && s.mode != Mode.HOP)
        make.section(s.mode, "jam", chords, plain(s.riffs)); last = s
    }
    return make.done()
}

/** The course behind the first screen, which plays itself. */
fun demo(songs: List<Song>): Chart { val make = ChartMaker(); for (s in songs.take(4)) for (p in s.chart.sections) if (p.mode == Mode.HOP) make.section(p.mode, p.part, chords, plain(p.riffs)); return make.done() }

/** Taps exactly on time. Only for courses on foot. */
class Autopilot(private val run: Run) {
    private var next = 0
    fun step() {
        val cues = run.chart.cues
        while (next < cues.size && cues[next].extra) next++
        if (next < cues.size && run.beat >= cues[next].beat - 1f / 60) { run.press(); run.lift(); next++ }
    }
}
