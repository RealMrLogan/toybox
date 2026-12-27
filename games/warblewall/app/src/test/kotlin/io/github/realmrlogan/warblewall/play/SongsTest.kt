package io.github.realmrlogan.warblewall.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SongsTest {
    @Test fun `every bar is full and has a chord`() {
        for (s in Song.ALL) for ((name, part) in s.parts) {
            val bars = part.first.split('|'); val chords = part.second.split('|')
            var long = 4
            for ((i, b) in bars.withIndex()) { // a length carries on into the next bar
                var sum = 0; for (w in b.trim().split(' ')) { val d = w.takeLastWhile { it.isDigit() }; if (d.isNotEmpty()) long = d.toInt(); sum += long }
                assertEquals("${s.title} $name bar ${i + 1}:$b", s.bar, sum)
            }
            assertEquals("${s.title} $name chords", bars.size, chords.size)
            for (c in chords) { val n = c.trim().split(' '); assertEquals(0, s.bar % n.size); n.forEach(::readChord) }
        }
    }

    /** A wrong note or chord usually shows as a tune that keeps missing its own harmony. */
    @Test fun `tunes sit on their chords`() {
        for (s in Song.ALL) for ((name, part) in s.parts) {
            val chords = part.second.split('|').map { it.trim().split(' ').map(::readChord) }
            var on = 0f; var all = 0f
            for (n in readNotes(part.first)) { val bar = chords[n.at / s.bar]; val c = bar[n.at % s.bar * bar.size / s.bar]; val step = (n.pitch - c.root + 120) % 12; all += n.long; if (step == 0 || step == c.third || step == c.fifth || step == 10) on += n.long }
            println("%-24s %s %.2f".format(s.title, name, on / all)); assertTrue("${s.title} $name", on / all > .45f)
        }
    }

    @Test fun `each song has a bird of its own, and each hall five songs`() {
        assertEquals(Bird.entries.toSet(), Song.ALL.map { it.bird }.toSet()); assertEquals(Bird.entries.size, Song.ALL.size)
        assertEquals(Hall.entries.size * PER_HALL, Song.ALL.size)
    }

    @Test fun `every tile can be reached and every note exists`() {
        for (s in Song.ALL) for (encore in listOf(false, true)) {
            val c = Charts.of(s, encore); var last: Row? = null
            for (r in c.rows) {
                assertTrue(r.lane in 0 until LANES && r.other in -1 until LANES && r.other != r.lane && r.cat != r.lane && (r.cat < 0 || r.cat != r.other))
                last?.let { assertTrue("${s.title} goes back", r.at > it.at + .1f); if (it.kind == Kind.HOLD) assertTrue("${s.title} needs a held lane", r.at >= it.at + it.long + .15f) }
                for (x in r.sounds) assertTrue("${s.title} ${x.pitch}", x.pitch in LOWEST..HIGHEST && x.at >= 0f)
                assertEquals(r.sounds.size, r.from.last()); last = r
            }
            assertEquals("the same again", c.rows.map { it.lane }, Charts.of(s, encore).rows.map { it.lane })
        }
    }

    @Test fun `each hall brings its own tile`() {
        fun some(h: Hall, what: (Row) -> Boolean) { for (s in Song.ALL.filter { it.hall == h }) assertTrue("${s.title} has none", Charts.of(s).rows.count(what) >= 3) }
        some(Hall.MARKET) { it.kind == Kind.PAIR }; some(Hall.HARBOUR) { it.floats }; some(Hall.GARDEN) { it.bud }
        some(Hall.TOWER) { it.kind == Kind.RING }; some(Hall.PALACE) { it.kind == Kind.GLIDE }
        assertTrue(Song.ALL.filter { it.hall == Hall.FOUNTAIN }.sumOf { s -> Charts.of(s).rows.count { it.kind == Kind.HOLD } } >= 10)
    }
}
