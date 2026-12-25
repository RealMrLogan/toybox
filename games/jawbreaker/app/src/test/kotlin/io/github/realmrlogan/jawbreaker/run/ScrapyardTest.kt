package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ScrapyardTest {
    private val tracks = (0 until Scrapyard.size).map(Scrapyard::track)

    @Test fun `every track can earn its second star`() {
        for (t in tracks) assertTrue(t.name, t.eatTarget in 1..t.enemyCount)
    }

    @Test fun `every wave arrives with room to fight before the finish`() {
        for (t in tracks.filter { !it.hasBoss }) assertTrue(t.name, t.waves.all { it.x < t.finishX - 60f })
    }

    @Test fun `hints are short and in order`() {
        for (t in tracks) {
            assertTrue(t.name, t.hints.all { it.text.length <= 50 })
            assertEquals(t.name, t.hints.map { it.x }.sorted(), t.hints.map { it.x })
        }
    }

    @Test fun `the ground has no sudden steps`() {
        for (t in tracks) {
            var x = -20f
            while (x < t.finishX) { assertTrue("${t.name} at $x", abs(t.groundY(x + 0.25f) - t.groundY(x)) < 0.75f); x += 0.25f }
        }
    }

    @Test fun `new kinds of enemy arrive one track at a time`() {
        val seen = HashSet<Kind>()
        for (t in tracks) {
            val fresh = t.waves.flatMap { it.kinds.toList() }.toSet() - seen
            assertTrue("${t.name} brings $fresh", fresh.size <= 1)
            seen += fresh
        }
    }
}
