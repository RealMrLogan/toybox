package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WorldsTest {
    private val tracks = (0 until Worlds.size).map(Worlds::track)

    @Test fun `every track can earn its second star`() {
        for (t in tracks) when (t.aim.goal) {
            Goal.RACE, Goal.CHASE, Goal.DUEL -> assertTrue(t.name, t.aim.clock > 30f)
            Goal.COLLECT -> assertTrue(t.name, t.aim.need * 4 / 3 < t.boltX.size * 0.9f)
            Goal.STUNT -> assertTrue(t.name, t.aim.need in 3..8)
            else -> assertTrue(t.name, t.eatTarget in 1..t.enemyCount)
        }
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
        for (t in tracks.take(Worlds.front)) {
            val fresh = t.waves.flatMap { it.kinds.toList() }.toSet() - seen
            assertTrue("${t.name} brings $fresh", fresh.size <= 1)
            seen += fresh
        }
    }

    @Test fun `every world has sixteen named tracks with its own boss half way`() {
        for (w in Worlds.all) assertEquals(w.title, Worlds.TRACKS, w.names.size)
        assertEquals(tracks.size, tracks.map { it.name }.toSet().size)
        assertEquals(BossKind.entries, tracks.take(Worlds.front).filterIndexed { i, _ -> i % Worlds.TRACKS == Worlds.TRACKS - 1 }.map { it.boss })
        for (i in tracks.indices) { assertEquals(Worlds.name(i), tracks[i].name); assertEquals(Worlds.goal(i), tracks[i].aim.goal); assertEquals(i, Worlds.number(Worlds.world(i), Worlds.place(i))) }
        for (w in Worlds.all.indices) assertEquals(Goal.entries.toSet(), (0 until Worlds.IN_WORLD).map { Worlds.goal(Worlds.number(w, it)) }.toSet())
        assertEquals(Worlds.all.size, tracks.count { it.boss != null })
    }

    @Test fun `each world looks like itself`() {
        tracks.forEachIndexed { i, t -> assertEquals(t.name, Theme.entries[Worlds.world(i)], t.theme) }
    }

    @Test fun `every track hides three golden gears within reach`() {
        for (t in tracks) {
            assertEquals(t.name, Track.GEARS, t.gearX.size)
            for (i in 0 until Track.GEARS) {
                assertTrue(t.name, t.gearX[i] in 20f..t.finishX - 10f)
                assertTrue("${t.name} $i at ${t.gearX[i]}: ${t.floorY(t.gearX[i], t.gearY[i]) - t.gearY[i]}", t.floorY(t.gearX[i], t.gearY[i]) - t.gearY[i] in 1f..4f)
            }
        }
        assertEquals(0, Endless.track(1).gearX.size)
    }

    @Test fun `a machine fits under every upper road`() {
        for (t in tracks + Endless.track(3)) for (d in t.decks.filter { !it.weak }) {
            var x = d.from
            while (x < d.to) { assertTrue("${t.name} at $x", t.groundY(x) - d.at(x) > 2.4f || t.groundY(x) <= d.at(x)); x += 0.5f }
        }
    }

    @Test fun `the first tracks have not moved`() { // stars are saved by position
        assertEquals(listOf("First Bite", "The Crusher", "The Smelter", "The Refiner", "Low Tide", "The Overlord", "Black Ice", "The Dynamo", "Tick Tock Lot", "Thunderhead"), listOf(0, 7, 15, 31, 32, 47, 48, 63, 64, 127).map(Worlds::name))
    }

    @Test fun `the endless run is the same for the same seed and gets harder`() {
        val a = Endless.track(7); val b = Endless.track(7)
        assertEquals(a.finishX, b.finishX, 0f)
        assertEquals(a.waves.map { it.toughness }, a.waves.map { it.toughness }.sorted())
        assertTrue(a.finishX > 5000f)
    }

    @Test fun `nothing dangerous waits at the start`() {
        for (t in tracks) {
            assertTrue(t.name, t.fixtures.all { it.x > 30f })
            assertTrue(t.name, t.drums.all { it > 30f })
            assertTrue(t.name, t.gates.all { it > 30f })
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
