package io.github.realmrlogan.warblewall.play

/** How the notes under a tune move. */
enum class Under { MARCH, WALTZ, ALBERTI, ROLL, JIG, HABANERA, BELL, STILL }

/** A hall of the palace. Each brings its own kind of tile, and later ones use the earlier kinds too. Saved by its place, so only add at the end. */
enum class Hall(val title: String, val brings: String) {
    FOUNTAIN("Fountain Court", "Hold the long tiles"),
    MARKET("Market Steps", "Tap both together. Let sleeping cats lie"),
    HARBOUR("Harbour Wall", "Some tiles float across"),
    GARDEN("Moonlit Garden", "Buds open late"),
    TOWER("Bell Tower", "Ring it as often as it says"),
    PALACE("Golden Gallery", "Slide along the ribbons"),
}

const val PER_HALL = 5

/**
 * One tune. Ticks are sixteenths unless a tune says otherwise in how long its [bar] is.
 *
 * A tune is written as `c'4`: the note, `#` or `b`, a `'` for each octave up or `,` down from middle C, and how many ticks it lasts, which
 * stays the same until another number comes. `r` is a rest and `|` ends a bar. [form] says which parts follow each other; `A+5` is A, five
 * semitones up.
 */
class Song(
    val index: Int, val title: String, val by: String, val bird: Bird, val bar: Int,
    /** Ticks a second at the start. */ val pace: Float,
    /** Tiles come no closer than this, in seconds. Notes between them sound by themselves. */ val gap: Float,
    /** Seconds a tile takes to come down to the gold line. */ val look: Float,
    /** How much faster the end is than the start. */ val hurry: Float,
    val under: Under, val form: String, val parts: Map<String, Pair<String, String>>,
) {
    val hall get() = Hall.entries[index / PER_HALL]
    /** The last song of a hall, which the cat won't leave alone. */
    val boss get() = index % PER_HALL == PER_HALL - 1
    val next: Song? get() = ALL.getOrNull(index + 1)

    companion object { val ALL: List<Song> = songbook() }
}

/** One note of a tune, in ticks. */
class Note(val at: Int, val long: Int, val pitch: Int)

/** Reads the notation above. */
fun readNotes(text: String, up: Int = 0): List<Note> {
    val out = ArrayList<Note>(); var at = 0; var long = 4
    for (word in text.split(' ', '\n').filter { it.isNotBlank() && it != "|" }) {
        val digits = word.takeLastWhile { it.isDigit() }; if (digits.isNotEmpty()) long = digits.toInt()
        val name = word.dropLast(digits.length)
        if (name != "r") out += Note(at, long, pitchOf(name) + up)
        at += long
    }
    return out
}

private val STEPS = mapOf('c' to 0, 'd' to 2, 'e' to 4, 'f' to 5, 'g' to 7, 'a' to 9, 'b' to 11)

private fun pitchOf(name: String): Int {
    var p = 60 + (STEPS[name[0]] ?: error("no such note: $name"))
    for (c in name.drop(1)) p += when (c) { '#' -> 1; 'b' -> -1; '\'' -> 12; ',' -> -12; else -> error("no such note: $name") }
    return p
}

/** What a chord is made of, as steps above its root, and the root itself from 0 to 11. */
class Chord(val root: Int, val third: Int, val fifth: Int)

fun readChord(name: String): Chord {
    var i = 1; var root = STEPS[name[0].lowercaseChar()] ?: error("no such chord: $name")
    while (i < name.length && name[i] in "#b") { root += if (name[i] == '#') 1 else -1; i++ }
    return Chord((root + 12) % 12, if (name.endsWith("m")) 3 else 4, 7)
}
