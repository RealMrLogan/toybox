package io.github.realmrlogan.sandyclaws.play

import kotlin.math.abs
import kotlin.math.hypot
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

    @Test fun aDroppedCoconutCracksPebbleMoreThanAPlainHit() {
        fun health(tapAt: Double) = Play(level("coconut", "stone slab 8", "crab 14")).run {
            make(Throw(73.0, 1.0, tapAt)); blocks().sumOf { it.health }
        }
        val aboveIt = (0..40).minOf { health(1.0 + it * 0.05) }
        assertTrue("$aboveIt against ${health(0.0)}", aboveIt < health(0.0) - 0.1)
    }

    @Test fun aConchsGustPushesEverythingNearIt() {
        val p = Play(level("conch", "wood block 9", "ball 9", "stone block 14", "crab 14"))
        val ball = p.things.first { it.kind == Ball }
        val far = p.blocks().last()
        val x = ball.x(1.0)
        p.fly(Throw(10.0), 0.35)
        assertTrue(p.usePower())
        repeat(20) { p.step(1 / 60f) }
        assertTrue(ball.x(1.0) > x + 0.5)
        assertEquals(14.0, far.x(1.0), 0.01)
    }

    // ---- Wind and tide ----

    @Test fun theDotsAllowForTheWind() {
        val windy = Play(parseLevels("level\nthrows cockle\nwind -3\nstar 15\ncrab 14").single())
        windy.aim(Throw(50.0, 0.8))
        val x = windy.aimX(1.0)
        windy.release()
        repeat(60) { windy.step(1 / 60f) }
        assertEquals(x, windy.shells().single().x(windy.blend), 0.2)
        val still = Play(level("cockle", "crab 14"))
        still.aim(Throw(50.0, 0.8))
        assertEquals(1.5, still.aimX(1.0) - x, 1e-9)
    }

    @Test fun theTideSoaksOnlyTheBottomSandAfterEachThrow() {
        val p = Play(parseLevels("level\nthrows cockle cockle\ntide 0.4\nstar 15\nsand block 9\nwood pillar 12\nsand block 12\ncrab 14").single())
        assertEquals(0.0, p.water, 0.0)
        p.make(MISS)
        assertEquals(0.4, p.water, 1e-9)
        assertEquals(listOf(true, false, false), p.blocks().map { it.soggy })
        p.make(MISS)
        assertEquals(0.8, p.water, 1e-9)
    }

    @Test fun softSandGivesWayUnderTwoBlocks() {
        val p = Play(parseLevels("level\nthrows cockle\ntide 0.4\nstar 15\nsand block 9\nsand block 9\nsand block 9\ncrab 9").single())
        p.make(MISS)
        assertEquals(Phase.WON, p.phase)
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

    @Test fun aHermitCrabSitsOutAKnockButNotAFall() {
        val low = Play(level("cockle", "stone pillar 9", "stone pillar 9.42", "stone pillar 9.84", "hermit 9.42", "wood block 11 @1.3"))
        val hermit = low.things.first { it.kind is Critter }
        low.fly(Throw(8.0), 0.55)
        assertTrue(low.shells().single().touched)
        assertEquals(1, hermit.bumps)
        val high = Play(level("cockle", "glass block 9", "hermit 9"))
        high.make(Throw(-3.0))
        assertEquals(Phase.WON, high.phase)
    }

    @Test fun aBeachBallNeverBreaks() {
        val p = Play(level("cockle", "ball 9", "stone block 12", "crab 14"))
        p.fly(Throw(-4.0), 1.0)
        assertTrue(p.shells().single().touched)
        assertEquals(1, p.things.count { it.kind == Ball })
    }

    @Test fun nothingHangsInTheAirWhenItsBlockBreaks() {
        val p = Play(level("cockle", "glass block 9", "wood block 9", "crab 9"))
        val top = p.blocks().last()
        p.make(Throw(-3.0))
        assertTrue("${top.y(1.0)}", top.y(1.0) < 1)
    }

    @Test fun aSignSwingsFromItsPost() {
        val p = Play(level("cockle cockle", "sign 7 @1.4", "crab 14"))
        val sign = p.blocks().single()
        val reach = SIGN_POST_H - 1.8
        p.fly(Throw(2.0), 0.6)
        assertTrue(abs(sign.angle(1.0)) > 0.02)
        assertEquals(reach, hypot(sign.x(1.0) - 7, sign.y(1.0) - SIGN_POST_H), 0.05)
        while (p.phase == Phase.FLYING) { p.step(1 / 60f); assertTrue(abs(sign.angle(1.0)) < 1.6) }
        assertEquals("hangs straight again for the next throw", 0.0, sign.angle(1.0), 0.1)
    }
}
