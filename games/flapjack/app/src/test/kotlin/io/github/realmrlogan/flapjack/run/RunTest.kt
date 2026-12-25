package io.github.realmrlogan.flapjack.run

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun run() = Run(1280f, 800f, Random(1))
    private fun Run.stepFor(seconds: Float) = repeat((seconds * 60).toInt()) { step(1 / 60f) }
    private fun Run.stepUntilDead() { while (phase != Phase.DEAD) step(1 / 60f) }

    /** Moves every pipe far away so only what the test sets up can be touched. */
    private fun Run.clearPipes() { for (i in 0 until n) px[i] = 1e6f + i * 1e3f }

    @Test fun waitsForFirstTap() {
        val r = run()
        val y = r.birdY
        r.stepFor(1f)
        assertEquals(Phase.READY, r.phase)
        assertEquals(y, r.birdY)
    }

    @Test fun freezesWhereItHitsTheGround() {
        val r = run()
        r.clearPipes()
        r.tap()
        r.stepFor(3f)
        assertEquals(Phase.DEAD, r.phase)
        assertEquals(r.groundY - r.radius, r.birdY)
        assertEquals(r.groundY, r.hit[1])
        r.stepFor(1f)
        assertEquals(r.groundY - r.radius, r.birdY) // stays put
    }

    @Test fun restartNeedsTheDelay() {
        val r = run()
        r.clearPipes()
        r.tap()
        r.stepUntilDead()
        r.tap()
        assertEquals(Phase.DEAD, r.phase)
        assertFalse(r.canRestart)
        r.step(RESTART_DELAY_S)
        assertTrue(r.canRestart)
        r.tap()
        assertEquals(Phase.READY, r.phase)
    }

    @Test fun collectsACoinOnce() {
        val r = run()
        r.clearPipes()
        r.tap()
        r.step(0f)
        // Put slot 0's coin right on the ball (its pipe sits safely to the left).
        r.px[0] = r.birdX - (r.coinX(0) - r.px[0])
        r.coinY[0] = r.birdY
        r.coinValue[0] = 1
        r.step(0.001f)
        r.step(0.001f)
        assertEquals(1, r.coins)
        assertTrue(r.coinTaken[0])
    }

    @Test fun restartClearsScoreAndCoins() {
        val r = run()
        r.clearPipes()
        r.tap(); r.step(0f)
        r.px[0] = r.birdX - (r.coinX(0) - r.px[0]); r.coinY[0] = r.birdY
        r.step(0.001f)
        r.stepFor(3f)
        r.step(RESTART_DELAY_S)
        r.tap()
        assertEquals(0, r.coins)
        assertEquals(0, r.score)
    }
}

class RunLookTest {
    private fun run() = Run(1280f, 800f, kotlin.random.Random(1)).also { r -> for (i in 0 until r.n) r.px[i] = 1e6f + i * 1e3f }

    @Test fun eachTapBeatsTheWingOnce() {
        val r = run()
        assertEquals(0f, r.wingLiftDeg)
        r.tap()
        r.step(FLAP_S / 2)
        assertEquals(WING_BEAT_DEG, r.wingLiftDeg, 0.5f) // top of the beat
        r.step(FLAP_S)
        assertEquals(0f, r.wingLiftDeg)
        r.tap()
        r.step(FLAP_S / 4)
        assertTrue(r.wingLiftDeg > 0f) // a new tap, a new beat
    }

    @Test fun hatFloatsWhileFallingAndSettlesAfterAFlap() {
        val r = run()
        r.tap()
        r.step(0.05f)
        assertEquals(0f, r.hatLift, 0.01f) // rising: hat on the head
        repeat(30) { r.step(1 / 60f) }       // past the top of the hop, falling
        val floating = r.hatLift
        assertTrue(floating > 0.3f)
        r.tap()
        repeat(12) { r.step(1 / 60f) }
        assertTrue(r.hatLift < floating / 2) // flapped: settling back down
    }
}

class RunTiltTest {
    @Test fun tiltEasesInsteadOfSnappingOnATap() {
        val r = Run(1280f, 800f, kotlin.random.Random(1)).also { r -> for (i in 0 until r.n) r.px[i] = 1e6f + i * 1e3f }
        r.tap()
        repeat(45) { r.step(1 / 60f) } // well into the fall: nose down
        val falling = r.tiltDeg
        assertTrue(falling > 20f)
        r.tap()
        r.step(1 / 60f)
        assertTrue(r.tiltDeg > 0f)           // one frame after the tap: still turning, not snapped to -25
        assertTrue(r.tiltDeg < falling)
        repeat(20) { r.step(1 / 60f) }
        assertTrue(r.tiltDeg < 0f)           // a third of a second later: nose up
    }
}

class BonusCoinTest {
    @Test fun mostCoinsAreOnesWithSomeTwosAndThrees() {
        assertEquals(3, coinValueFor(0f))
        assertEquals(2, coinValueFor(0.1f))
        assertEquals(1, coinValueFor(0.5f))
        val values = (0 until 1000).map { coinValueFor(it / 1000f) }
        assertEquals(50, values.count { it == 3 })
        assertEquals(120, values.count { it == 2 })
    }

    @Test fun aBonusCoinAddsItsValueAndIsBigger() {
        val r = Run(1280f, 800f, Random(1))
        for (i in 0 until r.n) r.px[i] = 1e6f + i * 1e3f
        r.tap(); r.step(0f)
        r.px[0] = r.birdX - (r.coinX(0) - r.px[0])
        r.coinY[0] = r.birdY
        r.coinValue[0] = 3
        assertTrue(r.coinRadius(0) > r.coinR)
        r.step(0.001f)
        assertEquals(3, r.coins)
    }
}

class RunPauseTest {
    private fun run(w: Float = 1280f, h: Float = 800f) =
        Run(w, h, kotlin.random.Random(1)).also { r -> for (i in 0 until r.n) r.px[i] = 1e6f + i * 1e3f }

    @Test fun pauseHoldsStillAndATapCarriesOn() {
        val r = run()
        r.tap(); r.step(0.1f)
        r.pause()
        val y = r.birdY
        r.step(1f)
        assertEquals(Phase.PAUSED, r.phase)
        assertEquals(y, r.birdY)
        r.tap()
        assertEquals(Phase.PLAYING, r.phase)
    }

    @Test fun coinsArePaidOnce() {
        val r = run()
        r.tap(); r.step(0f)
        r.px[0] = r.birdX - (r.coinX(0) - r.px[0]); r.coinY[0] = r.birdY; r.coinValue[0] = 2
        r.step(0.001f)
        assertEquals(2, r.takeUnpaid())
        assertEquals(0, r.takeUnpaid())
    }

    @Test fun aCrashIsNotAPass() {
        val r = run()
        r.tap(); r.step(0f)
        r.px[0] = r.birdX - r.pipeW - 1f // centre just past the pipe, circle still over its edge
        r.gapTop[0] = r.birdY + r.radius * 3 // inside the top pipe
        r.step(0.001f)
        assertEquals(Phase.DEAD, r.phase)
        assertEquals(0, r.score)
    }

    @Test fun rotationKeepsTheRunPaused() {
        val old = run(1280f, 800f)
        old.tap(); old.step(0.1f)
        old.px[0] = old.birdX + 200f; old.gapTop[0] = 300f
        val r = Run(800f, 1280f, kotlin.random.Random(2))
        r.continueFrom(old)
        val k = 1280f / 800f
        assertEquals(Phase.PAUSED, r.phase)
        assertEquals(old.birdY * k, r.birdY, 1e-3f)
        assertEquals(r.birdX + 200f * k, r.px[0], 1e-3f) // nearest pipe keeps its distance, scaled
        assertEquals(300f * k, r.gapTop[0], 1e-3f)
        for (j in 1 until r.n) assertTrue(r.px[j] > r.px[j - 1]) // still in order, so recycling stays even
    }
}

class RunEasingTest {
    private val w = 1280f
    private val h = 800f

    private class Pipe(val gap: Float, val spacing: Float)

    /** Flies [r] through the middle of every opening until [count] pipes have been passed, noting each as it is passed. */
    private fun fly(r: Run, count: Int): List<Pipe> {
        val seen = ArrayList<Pipe>()
        r.tap()
        while (r.score < count) {
            val next = (0 until r.n).filter { r.px[it] + r.pipeW + r.radius >= r.birdX }.minBy { r.px[it] }
            if (r.birdY > r.gapTop[next] + r.gap[next] - r.radius * 2.2f && r.vel > 0f) r.tap()
            val x = r.px.copyOf()
            val score = r.score
            r.step(1 / 120f)
            assertEquals("crashed after $score", Phase.PLAYING, r.phase)
            for (i in 0 until r.n) if (r.px[i] > x[i]) assertTrue("popped up on screen", r.px[i] >= r.w)
            if (r.score > score) {
                val i = (0 until r.n).filter { r.px[it] + r.pipeW < r.birdX }.maxBy { r.px[it] }
                val after = (0 until r.n).filter { r.px[it] > r.px[i] }.minOf { r.px[it] }
                seen += Pipe(r.gap[i] / r.h, (after - r.px[i]) / r.h)
            }
        }
        return seen
    }

    @Test fun startsRoomyTightensAndThenHolds() {
        val pipes = fly(Run(w, h, Random(1)), EASE_PIPES + 20)
        assertEquals(0.36f, pipes.first().gap, 1e-3f)
        assertEquals(0.8f, pipes.first().spacing, 1e-3f)
        for ((a, b) in pipes.zipWithNext().take(EASE_PIPES)) {
            assertTrue(b.gap < a.gap)
            assertTrue(b.spacing < a.spacing)
        }
        for (p in pipes.drop(EASE_PIPES)) {
            assertEquals(0.27f, p.gap, 1e-3f)
            assertEquals(0.6f, p.spacing, 1e-3f)
        }
    }

    @Test fun pipesNeverPopUpOnScreenOnWidePhones() { fly(Run(2400f, 1080f, Random(3)), EASE_PIPES + 20) }

    @Test fun aNewRunIsRoomyAgain() {
        val r = Run(w, h, Random(1))
        fly(r, EASE_PIPES + 5)
        while (r.phase != Phase.DEAD) r.step(1 / 60f)
        r.step(RESTART_DELAY_S)
        r.tap()
        assertEquals(0.36f * h, r.gap[0], 1e-2f)
    }

    @Test fun rotationKeepsHowTightItIs() {
        val old = Run(w, h, Random(1))
        fly(old, 10)
        for (size in listOf(800f to 1280f, 2400f to 1080f)) {
            val r = Run(size.first, size.second, Random(2))
            r.continueFrom(old)
            val gaps = r.gap.map { it / r.h }
            for ((a, b) in gaps.zipWithNext()) assertEquals(0.09f / EASE_PIPES, a - b, 1e-4f) // one even step per pipe
            for (j in 1 until r.n) assertEquals(r.px[j - 1] + r.spacing[j - 1], r.px[j], 0.1f)
        }
    }
}
