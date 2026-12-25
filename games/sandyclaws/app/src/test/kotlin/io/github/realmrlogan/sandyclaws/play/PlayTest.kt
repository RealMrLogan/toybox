package io.github.realmrlogan.sandyclaws.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayTest {
    private fun level(throws: String, vararg things: String) =
        parseLevels((listOf("level", "throws $throws", "star 15.5") + things).joinToString("\n")).single()

    private val plain = level("cockle cockle", "sand block 10", "crab 10")

    private fun Play.blocks() = things.filter { it.kind is Block }
    private fun Play.shells() = things.filter { it.kind is Shell }

    /** Throws and steps for [seconds], without waiting for the end. */
    private fun Play.fly(t: Throw, seconds: Double) {
        aim(t)
        release()
        repeat((seconds * 60).toInt()) { step(1 / 60f) }
    }

    @Test fun aCrabThatFallsPops() {
        val inTheAir = level("cockle", "crab 12 @1")
        val held = Play(inTheAir)
        held.make(MISS)
        assertEquals(1, held.crabsLeft) // nothing touched it
        val p = Play(inTheAir)
        p.aim(MISS)
        p.release()
        for (t in p.things) t.body.isAtRest = false
        while (p.phase == Phase.FLYING) p.step(1 / 60f)
        assertEquals(Phase.WON, p.phase)
    }

    @Test fun missingWithEveryShellLoses() {
        val p = Play(plain)
        repeat(2) { assertEquals(Phase.AIMING, p.phase); p.make(MISS) }
        assertEquals(Phase.LOST, p.phase)
        assertNull(p.loaded)
        p.aim(Throw(20.0))
        assertFalse(p.release())
    }

    @Test fun aSmallPullPutsTheShellBack() {
        val p = Play(plain)
        p.pullTo(-0.1, 0.0)
        assertFalse(p.release())
        assertEquals(2, p.throwsLeft)
        assertEquals(0.0, p.pull, 0.0)
    }

    @Test fun thePullIsLimited() {
        val p = Play(plain)
        p.pullTo(-30.0, -40.0)
        assertEquals(PULL_MAX, p.pull, 1e-9)
        assertEquals(-0.6 * PULL_MAX, p.pullX, 1e-9)
    }

    @Test fun theDotsShowTheRealFlight() {
        val p = Play(level("cockle", "crab 15"))
        p.aim(Throw(50.0, 0.8))
        val x = p.aimX(0.5)
        val y = p.aimY(0.5)
        p.release()
        repeat(30) { p.step(1 / 60f) }
        val shell = p.shells().single()
        assertEquals(x, shell.x(p.blend), 0.15)
        assertEquals(y, shell.y(p.blend), 0.15)
    }

    @Test fun theDotsGetLongerAfterThreeFailedTries() {
        fun seconds(failed: Int) = Play(plain, failed).run { aim(Throw(40.0)); aimSeconds }
        assertEquals(seconds(0), seconds(2), 0.0)
        assertEquals(3 * seconds(0), seconds(3), 1e-9)
    }

    @Test fun theNextShellLoadsWithinSixSecondsAndTheOldOneIsGone() {
        val p = Play(level("cockle cockle", "wood pillar 9", "wood pillar 9", "crab 14"))
        p.aim(Throw(15.0))
        p.release()
        var frames = 0
        while (p.phase == Phase.FLYING) { p.step(1 / 60f); frames++ }
        assertTrue("$frames frames", frames <= 6 * 60 + 2)
        assertTrue(p.shells().isEmpty())
    }

    @Test fun theSameThrowsAlwaysEndTheSame() {
        fun end() = Play(plain).run { make(Throw(8.0)); things.map { it.x(1.0) to it.y(1.0) } }
        assertEquals(end(), end())
    }

    // ---- Powers ----

    @Test fun aCockleHasNoPower() {
        val p = Play(plain)
        p.fly(Throw(30.0), 0.3)
        assertFalse(p.hasPower)
        assertFalse(p.usePower())
    }

    @Test fun aScallopSplitsInThreeOnce() {
        val p = Play(level("scallop", "crab 15"))
        p.fly(Throw(30.0), 0.05)
        assertFalse("too soon after letting go", p.usePower())
        repeat(15) { p.step(1 / 60f) }
        assertTrue(p.usePower())
        assertEquals(3, p.shells().size)
        assertFalse(p.usePower())
    }

    @Test fun aPowerIsGoneOnceTheShellTouchesSomething() {
        val p = Play(level("scallop", "wood pillar 6", "crab 15"))
        p.fly(Throw(-15.0), 0.6)
        assertFalse(p.hasPower)
    }

    @Test fun aBalloonSoaksSandNearItsSplashAndNothingElse() {
        val p = Play(level("balloon cockle", "sand block 9", "wood block 10.2", "sand block 13", "crab 13"))
        val (near, wood, far) = p.blocks()
        p.fly(Throw(0.0), 1.0)
        assertTrue(near.soggy)
        assertFalse(wood.soggy)
        assertFalse(far.soggy)
        assertTrue(p.shells().isEmpty())
    }

    @Test fun aDashingWhelkBreaksDriftwoodThatStopsAPlainThrow() {
        fun left(tapAt: Double) = Play(level("whelk", "wood pillar 8", "wood pillar 8", "crab 14")).run {
            make(Throw(5.0, 1.0, tapAt)); blocks().size
        }
        assertEquals(2, left(tapAt = 0.0))
        assertEquals(1, left(tapAt = 0.2))
    }

    // ---- Materials and crabs ----

    @Test fun glassBreaksWhereWoodHolds() {
        fun left(material: String) = Play(level("cockle", "$material block 9", "crab 15")).run { make(Throw(0.0)); blocks().size }
        assertEquals(0, left("glass"))
        assertEquals(1, left("wood"))
    }

    @Test fun aBucketCrabTakesTwoKnocks() {
        var hats = 0
        val p = Play(level("cockle cockle", "bucket 9"), events = object : PlayEvents { override fun lostHat(crab: Thing) { hats++ } })
        p.fly(Throw(-5.0), 0.55)
        assertEquals(1, hats)
        assertEquals(1, p.crabsLeft)
    }

    @Test fun aKnockCollectsTheGoldenStarfishAndDoesNotEndTheTry() {
        val p = Play(parseLevels("level\nthrows cockle cockle\nstar 9\nwood block 12\nwood block 12\ncrab 15").single())
        p.make(Throw(-7.0))
        assertTrue(p.gotStar)
        assertEquals(Phase.AIMING, p.phase)
    }
}
