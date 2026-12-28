package io.github.realmrlogan.jitterbox.play

/** The six places a song can be from, each with its own music and pictures. */
enum class Place(val title: String) { CITY("Swing City"), BEACH("Bossa Beach"), NIGHT("Blue Night"), FAIR("Mambo Fair"), SPACE("Space Lounge"), HALL("Bebop Hall") }

/** What has to be said once, the first time it's needed. Saved by place in this list, so only add at the end. */
enum class Lesson(val says: String) {
    HOP("Tap to hop. Hold to keep hopping!"), BELL("Tap again when you touch a bell!"), SPIN("Tap to flip to the ceiling!"),
    FLAP("Tap, tap, tap to stay up!"), FLY("Hold to go up. Let go to come down!"), ZIG("Hold to zig up. Let go to zag down!");
    companion object {
        /** What somebody has to know to get through this section. */
        fun of(chart: Chart, section: Int): Lesson { val s = chart.sections[section]; return when (s.mode) { Mode.HOP -> if ('o' in s.riffs || 'O' in s.riffs) BELL else HOP; Mode.SPIN -> SPIN; Mode.FLAP -> FLAP; Mode.FLY -> FLY; Mode.ZIG -> ZIG } }
    }
}

const val PER_PLACE = 3

/** One song and its course, as written in assets/songs. */
class Song(val index: Int, val title: String, val bpm: Int, val chart: Chart) {
    val name get() = NAMES[index]
    val place get() = Place.entries[index / PER_PLACE]
    /** How long it takes in one take, in seconds. */
    val seconds get() = chart.beats * 60f / bpm

    companion object {
        /** The songs' files, in order. The place in this list is how progress is saved, so only add at the end. */
        val NAMES = listOf(
            "square-one", "uptown-hop", "corner-cut", "sand-samba", "coconut-clave", "high-tide", "blue-corner", "midnight-spin", "last-train",
            "hot-pepper", "cha-cha-chute", "merry-go-bang", "moon-base", "orbit", "comet-tail", "paper-chase", "hot-type", "jitterbox",
        )

        /**
         * A song's file is lines of `name value`. `title` and `bpm` come first, `chords A C6 Am7 Dm7 G7` names a round of chords, a bar each,
         * and every `play <mode> <part> <chords> <riffs>` is a section with a flag at its start. [Riff] has the signs. `#` starts a remark.
         */
        fun read(index: Int, text: String): Song {
            var title = ""; var bpm = 0; val rounds = HashMap<String, List<String>>(); val make = ChartMaker()
            for (raw in text.lineSequence()) {
                val line = raw.substringBefore('#').trim(); if (line.isEmpty()) continue
                val word = line.substringBefore(' '); val rest = line.substringAfter(' ')
                when (word) {
                    "title" -> title = rest
                    "bpm" -> bpm = rest.toInt()
                    "chords" -> rounds[rest.substringBefore(' ')] = rest.substringAfter(' ').split(' ')
                    "play" -> { val (mode, part, round, riffs) = rest.split(' ', limit = 4); make.section(Mode.valueOf(mode.uppercase()), part, rounds.getValue(round), riffs) }
                    else -> error("$word in $title")
                }
            }
            return Song(index, title, bpm, make.done())
        }
    }
}
