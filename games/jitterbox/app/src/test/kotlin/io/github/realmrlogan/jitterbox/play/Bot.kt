package io.github.realmrlogan.jitterbox.play

import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

fun song(i: Int) = Song.read(i, java.io.File("src/main/assets/songs/${Song.NAMES[i]}.txt").readText())
val songs by lazy { Song.NAMES.indices.map(::song) }

/** Plays a song from its cues, each off by about [off] seconds, as people are. In the air it steers for the middle of the gates, [off] late. */
class Bot(private val run: Run, private val off: Float = 0f, seed: Long = 1, /** Goes for the notes too. */ greedy: Boolean = false) {
    private val cues = run.chart.cues.filter { greedy || !it.extra }
    private val dice = Random(seed)
    private var next = 0; private var due = 0f; private var let = 0f; private var take = 0; private var clock = 0f; private var again = 0f
    private val beats = off * run.bpm / 60

    private fun find(from: Float) { next = cues.indexOfFirst { it.beat >= from - .001f }.let { if (it < 0) cues.size else it }; aim() }
    private fun aim() { due = if (next < cues.size) cues[next].beat + (dice.nextGaussian().toFloat() * beats).coerceIn(-2.5f * beats, 2.5f * beats) else 1e9f }

    fun step(dt: Float) {
        if (run.take != take) { take = run.take; find(run.beat); let = 0f; again = 0f; run.lift() }
        clock += dt
        if (run.state != State.PLAYING) return
        val b = run.beat
        if (!run.mode.air) {
            if (next < cues.size && cues[next].beat < b - 1) find(b)
            if (run.held && b >= let) run.lift()
            if (b >= due) { run.press(); let = b + .12f; next++; aim() }
            return
        }
        // How far off it steers: slowly wandering, as a hand does.
        val miss = off * 9 * sin(clock * 2 * PI.toFloat() * .7f + dice.nextGaussian().toFloat() * .1f)
        val want = run.chart.wayAt(run.x + .5f + 0.9f) - .5f + miss
        when (run.mode) {
            Mode.FLAP -> if (run.held) run.lift() else if (run.p < want - .55f && b >= again) { run.press(); again = b + .18f }
            Mode.FLY -> { val up = run.p + run.v * .30f < want; if (up != run.held) if (up) run.press() else run.lift() }
            else -> if (b >= again) { val up = run.p < want; if (up != run.held) { if (up) run.press() else run.lift(); again = b + .06f + beats * .5f } }
        }
    }
    init { find(run.beat) }
}

const val FRAME = 1 / 60f
/** Plays until the song is won, or [most] takes have been used. */
fun finish(run: Run, bot: Bot = Bot(run), most: Int = 1): Run {
    while (run.state != State.WON && !(run.state == State.CRASHED && run.take >= most)) { bot.step(FRAME); run.step(FRAME); run.each {} }
    return run
}
