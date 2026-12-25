package io.github.realmrlogan.sandyclaws.play

import java.io.File
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The level format, and every level the game ships with. */
class LevelTest {
    // Unit tests run in the app folder, or in the repository's when run by hand.
    private val folder = listOf("src/main/assets/levels", "app/src/main/assets/levels").map(::File).first { it.isDirectory }

    private fun eachLevel(check: (name: String, level: Level) -> Unit) {
        for (beach in 1..2) parseLevels(File(folder, "$beach.txt").readText()).forEachIndexed { i, l -> check("$beach-${i + 1}", l) }
    }

    @Test fun eachBeachHasTwelveLevels() {
        for (beach in 1..2) assertEquals(12, parseLevels(File(folder, "$beach.txt").readText()).size)
    }

    @Test fun everythingFitsOnTheScreenAndClearOfTheSlingshot() = eachLevel { name, level ->
        for (s in level.spots) {
            assertTrue("$name: ${s.kind} at ${s.x}", s.x - s.kind.w / 2 > SLING_X + 2 && s.x + s.kind.w / 2 <= VIEW_W)
            assertTrue("$name: ${s.kind} too high", s.y + s.kind.h < 7)
        }
    }

    @Test fun everyLevelStandsByItself() = eachLevel { name, level ->
        val p = Play(level)
        val before = p.things.map { it to (it.x(1.0) to it.y(1.0)) }
        p.aim(MISS)
        p.release() // time only runs while a shell flies: throw one away from the castle
        for ((t, _) in before) t.body.isAtRest = false // wake it, as a hit nearby would
        while (p.phase == Phase.FLYING) p.step(1 / 60f)
        for ((t, at) in before) {
            val moved = hypot(t.x(1.0) - at.first, t.y(1.0) - at.second)
            assertTrue("$name: ${t.kind} moved $moved m", moved < 0.1)
            assertEquals("$name: ${t.kind} wore down by itself", 1.0, t.health, 0.0)
        }
        assertEquals(name, level.crabs, p.crabsLeft)
    }

    /**
     * Known throws that win each level and its golden starfish. If a tuning change breaks one, find new throws, or the
     * level got too hard.
     */
    private val wins = mapOf(
        "1-1" to listOf(Throw(13.0, 1.0)),
        "1-2" to listOf(Throw(19.0, 1.0)),
        "1-3" to listOf(Throw(0.0, 0.95)),
        "1-4" to listOf(Throw(10.0, 0.9)),
        "1-5" to listOf(Throw(9.0, 0.9)),
        "1-6" to listOf(Throw(3.0, 0.9)),
        "1-7" to listOf(Throw(19.0, 1.0, 0.5)),
        "1-8" to listOf(Throw(15.0, 1.0, 0.55)),
        "1-9" to listOf(Throw(13.0, 1.0)),
        "1-10" to listOf(Throw(2.0, 0.95)),
        "1-11" to listOf(Throw(7.0, 1.0, 0.45)),
        "1-12" to listOf(Throw(12.0, 1.0), Throw(62.0, 0.9, 1.35)),
        "2-1" to listOf(Throw(10.0, 0.85), Throw(75.0, 0.9)),
        "2-2" to listOf(Throw(13.0, 1.0), Throw(27.0, 0.85)),
        "2-3" to listOf(Throw(11.0, 1.0), Throw(28.0, 1.0)),
        "2-4" to listOf(Throw(15.0, 1.0)),
        "2-5" to listOf(Throw(74.0, 1.0), Throw(22.0, 1.0)),
        "2-6" to listOf(Throw(13.0, 0.95)),
        "2-7" to listOf(Throw(9.0, 1.0, 0.55)),
        "2-8" to listOf(Throw(6.0, 1.0, 0.3)),
        "2-9" to listOf(Throw(47.0, 1.0), Throw(23.0, 1.0, 0.5)),
        "2-10" to listOf(Throw(8.0, 1.0, 0.55)),
        "2-11" to listOf(Throw(72.0, 1.0), Throw(14.0, 0.9, 0.45)),
        "2-12" to listOf(Throw(2.0, 1.0), Throw(15.0, 1.0, 0.55)),
    )

    @Test fun everyLevelCanBeWonWithItsStarfish() = eachLevel { name, level ->
        val p = Play(level)
        for (t in wins.getValue(name)) p.make(t)
        assertEquals(name, Phase.WON, p.phase)
        assertTrue("$name: no golden starfish", p.gotStar)
    }

    @Test fun thingsRestOnWhatIsListedBefore() {
        val l = parseLevels("""
            level # one
            throws cockle whelk
            sand pillar 9
            wood slab 9   # on the pillar
            crab 9
            star 12
            king 9 @0.5
        """).single()
        assertEquals(listOf(Ammo.COCKLE, Ammo.WHELK), l.throws)
        assertEquals(listOf(0.0, 1.3, 1.64, 0.0, 0.5), l.spots.map { Math.round(it.y * 100) / 100.0 })
        assertEquals(Block(Material.WOOD, Shape.SLAB), l.spots[1].kind)
        assertEquals(2, l.crabs)
    }

    @Test fun mistakesNameTheirLine() {
        fun mistake(text: String) = assertThrows(LevelFormatException::class.java) { parseLevels(text) }.message!!
        assertTrue(mistake("level\nthrows cockle\nsand pilar 9").startsWith("line 3:"))
        assertTrue(mistake("level\nthrows cockle\nwood turret 9").startsWith("line 3:"))
        assertTrue(mistake("level\nthrows cockle\ncrab x").startsWith("line 3:"))
        assertTrue(mistake("crab 9").startsWith("line 1:"))
        assertTrue(mistake("level\ncrab 9\nstar 10").contains("throws"))
        assertTrue(mistake("level\nthrows cockle\nstar 10").contains("crabs"))
        assertTrue(mistake("level\nthrows cockle\ncrab 9").contains("star"))
    }
}
