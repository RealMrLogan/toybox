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
        for (beach in 1..5) parseLevels(File(folder, "$beach.txt").readText()).forEachIndexed { i, l -> check("$beach-${i + 1}", l) }
    }

    @Test fun eachBeachHasTwelveLevels() {
        for (beach in 1..5) assertEquals(12, parseLevels(File(folder, "$beach.txt").readText()).size)
    }

    @Test fun everythingFitsOnTheScreenAndClearOfTheSlingshot() = eachLevel { name, level ->
        for (s in level.spots) {
            assertTrue("$name: ${s.kind} at ${s.x}", s.x - s.kind.w / 2 > SLING_X + 2 && s.x + s.kind.w / 2 <= VIEW_W)
            assertTrue("$name: ${s.kind} too high", s.y + s.kind.h < 7)
        }
    }

    @Test fun everyLevelStandsByItself() = eachLevel { name, level ->
        val p = Play(Level(level.throws, level.spots, level.wind)) // before the tide gets at it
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
     * level got too hard. All of these also work when aimed 0.4 degrees off, so they don't hang on a lucky bounce.
     */
    private val wins = mapOf(
        "1-1" to listOf(Throw(13.0, 1.0)),
        "1-2" to listOf(Throw(20.0, 0.95)),
        "1-3" to listOf(Throw(10.0, 1.0)),
        "1-4" to listOf(Throw(10.0, 0.9)),
        "1-5" to listOf(Throw(5.0, 1.0)),
        "1-6" to listOf(Throw(20.0, 0.9), Throw(7.0, 0.95)),
        "1-7" to listOf(Throw(14.0, 0.95, 0.55)),
        "1-8" to listOf(Throw(12.0, 1.0, 0.7), Throw(74.0, 1.0, 1.9)),
        "1-9" to listOf(Throw(17.0, 1.0)),
        "1-10" to listOf(Throw(-8.0, 0.95), Throw(16.0, 1.0, 0.55)),
        "1-11" to listOf(Throw(5.0, 1.0, 0.55), Throw(23.0, 0.95)),
        "1-12" to listOf(Throw(19.0, 1.0), Throw(71.0, 1.0, 1.95)),
        "2-1" to listOf(Throw(9.0, 0.95)),
        "2-2" to listOf(Throw(8.0, 1.0), Throw(16.0, 1.0)),
        "2-3" to listOf(Throw(14.0, 0.95), Throw(66.0, 0.85)),
        "2-4" to listOf(Throw(15.0, 1.0)),
        "2-5" to listOf(Throw(0.0, 0.95), Throw(73.0, 1.0)),
        "2-6" to listOf(Throw(13.0, 1.0)),
        "2-7" to listOf(Throw(2.0, 1.0, 0.45)),
        "2-8" to listOf(Throw(6.0, 1.0, 0.3)),
        "2-9" to listOf(Throw(48.0, 1.0), Throw(10.0, 1.0, 0.25)),
        "2-10" to listOf(Throw(8.0, 1.0, 0.55)),
        "2-11" to listOf(Throw(17.0, 1.0), Throw(13.0, 0.95, 0.45), Throw(8.0, 1.0, 0.45)),
        "2-12" to listOf(Throw(18.0, 1.0), Throw(10.0, 1.0, 0.35)),
        "3-1" to listOf(Throw(76.0, 1.0, 2.5), Throw(7.0, 1.0, 0.6)),
        "3-2" to listOf(Throw(22.0, 1.0, 0.9), Throw(10.0, 1.0), Throw(0.0, 1.0)),
        "3-3" to listOf(Throw(11.0, 1.0)),
        "3-4" to listOf(Throw(8.0, 0.95), Throw(24.0, 1.0, 0.9)),
        "3-5" to listOf(Throw(5.0, 1.0)),
        "3-6" to listOf(Throw(11.0, 0.95)),
        "3-7" to listOf(Throw(12.0, 1.0)),
        "3-8" to listOf(Throw(12.0, 0.95)),
        "3-9" to listOf(Throw(76.0, 1.0, 2.35), Throw(8.0, 1.0)),
        "3-10" to listOf(Throw(12.0, 1.0), Throw(0.0, 0.95, 0.3)),
        "3-11" to listOf(Throw(-2.0, 0.9), Throw(10.0, 1.0, 0.65)),
        "3-12" to listOf(Throw(62.0, 0.9), Throw(3.0, 1.0)),
        "4-1" to listOf(Throw(21.0, 0.9, 0.8)),
        "4-2" to listOf(Throw(10.0, 1.0, 0.75)),
        "4-3" to listOf(Throw(18.0, 0.85)),
        "4-4" to listOf(Throw(7.0, 0.9, 0.6), Throw(15.0, 0.9)),
        "4-5" to listOf(Throw(14.0, 1.0)),
        "4-6" to listOf(Throw(-2.0, 1.0), Throw(67.0, 0.9, 1.4)),
        "4-7" to listOf(Throw(66.0, 0.85), Throw(11.0, 1.0)),
        "4-8" to listOf(Throw(15.0, 0.95, 0.6), Throw(21.0, 0.8)),
        "4-9" to listOf(Throw(-10.0, 1.0, 0.4), Throw(78.0, 1.0)),
        "4-10" to listOf(Throw(18.0, 1.0, 0.8), Throw(1.0, 0.85)),
        "4-11" to listOf(Throw(13.0, 1.0, 0.55), Throw(18.0, 1.0, 0.85), Throw(22.0, 1.0)),
        "4-12" to listOf(Throw(71.0, 0.95), Throw(0.0, 1.0, 0.5), Throw(16.0, 1.0, 0.75)),
        "5-1" to listOf(Throw(19.0, 0.95)),
        "5-2" to listOf(Throw(9.0, 0.95), Throw(16.0, 1.0)),
        "5-3" to listOf(Throw(24.0, 1.0)),
        "5-4" to listOf(Throw(14.0, 1.0)),
        "5-5" to listOf(Throw(66.0, 0.95, 2.3), Throw(70.0, 0.9)),
        "5-6" to listOf(Throw(64.0, 0.9, 1.9), Throw(0.0, 1.0)),
        "5-7" to listOf(Throw(12.0, 0.95), Throw(12.0, 1.0, 0.65)),
        "5-8" to listOf(Throw(20.0, 0.9)),
        "5-9" to listOf(Throw(48.0, 1.0), Throw(8.0, 1.0, 0.3)),
        "5-10" to listOf(Throw(34.0, 0.9, 0.85), Throw(4.0, 1.0), Throw(12.0, 1.0, 0.7)),
        "5-11" to listOf(Throw(0.0, 1.0, 0.35), Throw(73.0, 0.95, 2.4)),
        "5-12" to listOf(Throw(-11.0, 1.0), Throw(16.0, 0.95)),
    )

    @Test fun everyLevelCanBeWonWithItsStarfish() = eachLevel { name, level ->
        val p = Play(level)
        for (t in wins.getValue(name)) p.make(t)
        assertEquals(name, Phase.WON, p.phase)
        assertTrue("$name: no golden starfish", p.gotStar)
    }

    @Test fun onlyTheFirstTideLevelIsWonByMissing() = eachLevel { name, level ->
        val p = Play(level)
        while (p.phase == Phase.AIMING) p.make(MISS)
        assertEquals(name, if (name == "5-1") Phase.WON else Phase.LOST, p.phase)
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

    @Test fun windAndTideBelongToOneLevel() {
        val (a, b) = parseLevels("level\nthrows cockle\nwind -2\ntide 0.4\ncrab 9\nstar 12\nlevel\nthrows cockle\ncrab 9\nstar 12")
        assertEquals(-2.0, a.wind, 0.0)
        assertEquals(0.4, a.tide, 0.0)
        assertEquals(0.0, b.wind, 0.0)
        assertEquals(0.0, b.tide, 0.0)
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
        assertTrue(mistake("level\nwind 9").startsWith("line 2:"))
        assertTrue(mistake("level\ntide").startsWith("line 2:"))
        assertTrue(mistake("level\nhermit 9").contains("fall"))
        assertTrue(mistake("level\nsign 9").contains("height"))
    }
}
