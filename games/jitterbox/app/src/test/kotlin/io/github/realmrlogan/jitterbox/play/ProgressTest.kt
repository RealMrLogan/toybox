package io.github.realmrlogan.jitterbox.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapStore(val numbers: HashMap<String, Int> = HashMap(), val texts: HashMap<String, String> = HashMap()) : ProgressStore {
    override fun get(name: String) = numbers[name] ?: 0
    override fun set(name: String, value: Int) { numbers[name] = value }
    override fun words(name: String) = texts[name] ?: ""
    override fun set(name: String, value: String) { texts[name] = value }
}

class ProgressTest {
    private val store = MapStore(); private val p = Progress(store)
    private fun won(i: Int, greedy: Boolean = true): Run { val r = Run(song(i).chart, song(i).bpm.toFloat()); return finish(r, Bot(r, greedy = greedy)) }

    @Test fun `a song earns its stars once and opens the next two`() {
        assertTrue(p.open(0)); assertFalse(p.open(1)); val r = won(0)
        assertEquals(listOf(Look.TABBY), p.keep(0, r)); assertEquals(7, p.stars(0)); assertEquals(1, p.fewest(0)); assertTrue(p.keep(0, r).isEmpty()); assertEquals(3, p.allStars)
        assertTrue(p.open(1) && p.open(2)); assertFalse(p.open(3)); assertEquals(1, p.furthest)
    }

    @Test fun `notes add up over several goes`() {
        val chart = song(0).chart; val r = Run(chart, 120f); val bot = Bot(r, greedy = true); while (r.kept == 0) { bot.step(FRAME); r.step(FRAME) }
        p.keep(0, r); assertEquals(1, p.notes(0)); assertEquals("not played to the end", 0, p.stars(0))
        p.keep(0, won(0, greedy = false)); assertEquals(5, p.stars(0)); p.keep(0, won(0)); assertEquals(7, p.stars(0))
    }

    @Test fun `with help it still counts, but isn't one take`() { val r = Run(song(0).chart, 120f); r.skip(); finish(r); p.keep(0, r); assertEquals(1, p.stars(0) and 5); assertEquals(0, p.fewest(0)) }

    @Test fun `later things open when they should`() {
        store.set("stars0", 1); store.set("stars1", 1); assertFalse(p.jamOpen); store.set("stars2", 1); assertTrue(p.jamOpen)
        for (i in Song.NAMES.indices) store.set("stars$i", 7); assertEquals(Look.entries.last().stars, p.allStars); assertTrue(Look.entries.all(p::owns)); assertEquals(0, p.furthest)
        assertEquals(Look.entries.sortedBy { it.stars }, Look.entries)
    }

    @Test fun `nonsense in the store does no harm`() { store.set("look", 99); assertEquals(Look.SKIP, p.look); store.set("look", 9); assertEquals("not won yet", Look.SKIP, p.look); store.set("stars3", 255); assertEquals(3, p.starCount(3)); store.set("own0", "%$ :"); assertTrue(p.own(0).empty) }

    @Test fun `the names of what is saved stay the same`() {
        p.keep(0, won(0)); p.look = Look.TABBY; p.muted = true; p.noMusic = true; p.learn(Lesson.SPIN); p.keepJam(won(0)); p.keepOwn(1, Own(Place.SPACE, listOf(Line(Mode.HOP, "^"))))
        assertEquals(setOf("stars0", "notes0", "takes0", "look", "muted", "noMusic", "lessons", "jam"), store.numbers.keys.toSet()); assertEquals(mapOf("own1" to "SPACE HOP:^"), store.texts.toMap())
        assertEquals(4, store.get("lessons")); assertEquals("CITY BEACH NIGHT FAIR SPACE HALL", Place.entries.joinToString(" ")); assertEquals("HOP SPIN FLAP FLY ZIG", Mode.entries.joinToString(" "))
        assertEquals("., ^MmbuUd_DPQoOFnN/=|1234567~*", Riff.entries.map { it.sign }.joinToString("").replaceFirst(",", ", "))
    }
}
