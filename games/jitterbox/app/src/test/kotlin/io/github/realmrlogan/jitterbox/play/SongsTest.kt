package io.github.realmrlogan.jitterbox.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

/** Plays every course there is. */
class SongsTest {
    @Test fun `every song can be played in one take, with all its notes`() {
        for (s in songs) {
            val r = Run(s.chart, s.bpm.toFloat()); finish(r, Bot(r, greedy = true))
            assertEquals("${s.title} at ${r.beat}", State.WON, r.state); assertTrue(s.title, r.oneTake); assertEquals("${s.title}'s notes", 7, r.kept)
        }
    }

    @Test fun `somebody who isn't very exact gets there too`() {
        for (s in songs) { val r = Run(s.chart, s.bpm.toFloat()); finish(r, Bot(r, .055f, seed = 4), most = 25); assertEquals(s.title, State.WON, r.state) }
    }

    @Test fun `songs are as they should be`() {
        assertEquals(Song.NAMES.size, songs.map { it.title }.toSet().size)
        for (s in songs) {
            assertEquals(s.title, 3, s.chart.notes); assertTrue("${s.title} is ${s.seconds} s", s.seconds in 60f..100f)
            for (p in s.chart.sections) assertEquals("${s.title} from ${p.from}", 16, p.beats)
        }
    }

    /** How long a recording is, in seconds: an Ogg file ends with the number of its last sample. */
    private fun length(name: String): Float {
        val b = File("src/main/assets/music/$name.ogg").readBytes()
        fun find(s: String, from: IntProgression) = from.first { i -> s.indices.all { b[i + it] == s[it].code.toByte() } }
        val page = find("OggS", b.size - 30 downTo 0); val at = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        return at.getLong(page + 6) / at.getInt(find("vorbis", 0..200) + 11).toFloat()
    }

    @Test fun `the music is as long as the course`() {
        for (s in songs) assertEquals(s.title, (s.chart.beats + AFTER_WON) * 60 / s.bpm, length(s.name), .15f)
        assertEquals("the jam goes round on a whole bar", 96 * 60 / 118f, length("jam"), .01f)
    }

    @Test fun `a jam session can go on and on, and starts gently`() {
        for (seed in 1..12) {
            val c = jam(songs, Random(seed)); val r = Run(c, 118f, takes = JAM_TAKES); finish(r, most = JAM_TAKES)
            assertEquals("jam $seed at ${r.beat}", State.WON, r.state); assertEquals(1, r.take); assertEquals(0, c.notes); assertTrue(c.sections.take(4).all { it.mode == Mode.HOP })
        }
    }

    @Test fun `the course on the first screen plays itself`() { val r = Run(demo(songs), 126f); val pilot = Autopilot(r); while (r.state == State.PLAYING) { pilot.step(); r.step(FRAME); r.each {} }; assertEquals(State.WON, r.state) }
}
