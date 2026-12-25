package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WorldsTest {
    private val tracks = (0 until Worlds.size).map(Worlds::track)

    @Test fun `every track can earn its second star`() {
        for (t in tracks) assertTrue(t.name, t.eatTarget in 1..t.enemyCount)
    }

    @Test fun `every wave arrives with room to fight before the finish`() {
        for (t in tracks.filter { it.boss == null }) assertTrue(t.name, t.waves.all { it.x <= t.finishX - 60f })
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

    @Test fun `every world has eight named tracks and ends in its own boss`() {
        for (w in Worlds.all) assertEquals(w.title, Worlds.TRACKS, w.names.size)
        assertEquals(tracks.size, tracks.map { it.name }.toSet().size)
        assertEquals(BossKind.entries, tracks.filterIndexed { i, _ -> i % Worlds.TRACKS == Worlds.TRACKS - 1 }.map { it.boss })
        assertEquals(Worlds.all.size, tracks.count { it.boss != null })
    }

    @Test fun `each world looks like itself`() {
        tracks.forEachIndexed { i, t -> assertEquals(t.name, Theme.entries[i / Worlds.TRACKS], t.theme) }
    }

    @Test fun `nothing dangerous waits at the start`() {
        for (t in tracks) {
            assertTrue(t.name, t.fixtures.all { it.x > 30f })
            assertTrue(t.name, t.drums.all { it > 30f })
            assertTrue(t.name, t.patches.all { it.from > 20f })
        }
    }

    @Test fun `new kinds of hazard are explained when they first appear`() {
        val seen = HashSet<Any>()
        for (t in tracks) {
            val fresh = (t.patches.map { it.footing } + t.fixtures.map { it.rig }).filter { it !in seen }.toSet()
            assertTrue("${t.name} brings $fresh", fresh.size <= 1 && (fresh.isEmpty() || t.hints.isNotEmpty()))
            seen.addAll(fresh)
        }
    }
}
