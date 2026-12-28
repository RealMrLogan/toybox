package io.github.realmrlogan.jitterbox.play

import kotlin.math.abs

private const val BEATS = 16f      // in a line
private const val HIGHEST = 4      // how far up steps may go
private const val STEEP = 3       // from one gate to the next on a dart
const val MOST_LINES = 6

/** One part of a song the player makes: what they put down, without the rests at its start and what tidies up its end. */
class Line(val mode: Mode, val riffs: String = "") {
    private val start get() = if (mode == Mode.ZIG) "~~" else if (mode.air) "~" else ".."
    private val beats: Float get() = (start + riffs).sumOf { Riff.of(it).beats(mode).toDouble() }.toFloat()
    private fun height(): Int { var h = 0; for (c in riffs) h = when (Riff.of(c)) { Riff.UP -> h + 1; Riff.HIGH -> h + 2; Riff.LIFT -> h + 3; Riff.DOWN -> maxOf(0, h - 1); Riff.FLOOR -> 0; else -> h }; return h }
    private val over get() = riffs.count { it == Riff.TURN.sign } % 2 == 1
    /** Back to the floor, and the right way up. */
    private fun ending() = (if (height() > 0) "D" else "") + if (over) "F" else ""
    /** How much of the line is taken, from 0 to 1. */
    val full get() = ((beats + ending().sumOf { Riff.of(it).beats.toDouble() }.toFloat()) / BEATS).coerceAtMost(1f)

    /** The line with one more riff, or null if that doesn't fit. */
    fun with(r: Riff): Line? {
        if (!r.fits(mode) || r == Riff.EASY || r == Riff.HARD || r == Riff.CATCH) return null
        if (r == Riff.TURN && height() > 0) return null
        if ((r == Riff.DOWN || r == Riff.FLOOR) && height() == 0) return null
        if (mode == Mode.ZIG && r != Riff.OPEN) { // a dart is only so steep
            val gap = riffs.reversed().takeWhile { it == Riff.OPEN.sign }.length; val from = riffs.trimEnd(Riff.OPEN.sign).lastOrNull()?.digitToInt() ?: 4
            if (abs(r.sign.digitToInt() - from) > STEEP * (gap + 1)) return null
        }
        val next = Line(mode, riffs + r.sign)
        return next.takeIf { it.height() <= HIGHEST && it.beats + it.ending().sumOf { c -> Riff.of(c).beats.toDouble() }.toFloat() <= BEATS }
    }
    fun less() = Line(mode, riffs.dropLast(1))
    /** The whole line, 16 beats of it. */
    fun whole(): String {
        var s = start + riffs + ending(); val rest = if (mode == Mode.ZIG || !mode.air) 1f else 2f
        fun left() = BEATS - s.sumOf { Riff.of(it).beats(mode).toDouble() }.toFloat()
        if (left() % 1f != 0f) s += ','
        while (left() >= rest) s += if (mode.air) '~' else '.'
        return s
    }
}

/** A song the player made in the studio. It plays to the music of the jam session. */
class Own(val place: Place, val lines: List<Line>) {
    val empty get() = lines.all { it.riffs.isEmpty() }
    fun chart(): Chart = ChartMaker().also { m -> for (l in lines) m.section(l.mode, "own", listOf("C6"), l.whole()) }.done()

    /** As it is saved: `FAIR HOP:^^M SPIN://|`. */
    override fun toString() = place.name + lines.joinToString("") { " ${it.mode}:${it.riffs}" }

    companion object {
        val NEW get() = Own(Place.CITY, listOf(Line(Mode.HOP)))
        /** Never fails: whatever can't be read is left out. */
        fun read(text: String): Own {
            val words = text.split(' '); val place = Place.entries.firstOrNull { it.name == words[0] } ?: return NEW
            val lines = words.drop(1).take(MOST_LINES).mapNotNull { w ->
                val mode = Mode.entries.firstOrNull { it.name == w.substringBefore(':') } ?: return@mapNotNull null
                w.substringAfter(':', "").fold(Line(mode)) { l, c -> Riff.entries.firstOrNull { it.sign == c }?.let(l::with) ?: l }
            }
            return if (lines.isEmpty()) NEW else Own(place, lines)
        }
    }
}
