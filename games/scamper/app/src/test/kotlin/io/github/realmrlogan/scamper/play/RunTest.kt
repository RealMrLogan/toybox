package io.github.realmrlogan.scamper.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val FRAME = 1 / 60f

class RunTest {
    private fun play(run: Run, pilot: Autopilot = Autopilot(), forS: Float = 200f): Run {
        var t = 0f
        while (run.phase == Phase.RUNNING && t < forS) { pilot.steer(run); run.step(FRAME); t += FRAME }
        return run
    }

    private fun Run.wait(seconds: Float) { repeat((seconds / FRAME).toInt()) { step(FRAME) } }

    /** Runs up to [seconds] before the first row that has [sign] in the runner's lane, dodging everything else. */
    private fun upTo(sign: Char, run: Run, seconds: Float): Row {
        val row = run.course.rows.first { it.cells[it.guide] == sign }
        val pilot = Autopilot()
        while ((row.at - run.distance) / run.speed > seconds) {
            assertEquals(Phase.RUNNING, run.phase)
            pilot.steer(run); run.step(FRAME)
        }
        return row
    }

    @Test fun `every animal can finish every trail without a hit, with all three stars`() {
        for (trail in Trail.ALL) for (runner in Runner.entries) for (gentle in listOf(false, true)) {
            val run = play(Run(Route(trail), runner, gentle))
            val name = "${trail.title}, ${runner.title}${if (gentle) ", gentle" else ""}"
            assertEquals("$name: ${run.hits} hits by ${run.distance}", Phase.FINISHED, run.phase)
            assertEquals("$name: hits", 0, run.hits)
            assertEquals("$name: ${run.coins} of ${run.coinsOnTrail} coins", 7, run.stars)
        }
    }

    @Test fun `a Wild Run can go on and on`() {
        for (seed in 0 until 10) for (runner in Runner.entries) {
            val run = play(Run(Route(null), runner, seed = seed), forS = 300f)
            assertEquals("${runner.title}, seed $seed, at ${run.distance}", 0, run.hits)
            assertTrue(run.distance > 3500f)
        }
    }

    @Test fun `doing nothing costs hearts, then ends the run`() {
        val run = Run(Route(Trail.ALL[0]), Runner.FOX)
        run.wait(60f)
        assertEquals(Phase.OUT, run.phase)
        assertEquals(0, run.hearts)
        assertEquals(0, run.stars)
    }

    @Test fun `on Gentle the hearts never run out, but hits still lose the clean star`() {
        val run = Run(Route(Trail.ALL[0]), Runner.FOX, gentle = true)
        run.wait(120f)
        assertEquals(Phase.FINISHED, run.phase)
        assertEquals(HEARTS, run.hearts)
        assertTrue(run.hits > 3)
        assertEquals(0, run.stars and Star.CLEAN)
    }

    @Test fun `a bubble takes one hit`() {
        val run = Run(Route(Trail.ALL[0]), Runner.ARMADILLO)
        while (run.shield) run.step(FRAME)
        assertEquals(HEARTS, run.hearts)
        assertEquals(0, run.hits)
        assertTrue(run.safe > 0f)
        while (run.hearts == HEARTS) run.step(FRAME)
        assertEquals(1, run.hits)
    }

    @Test fun `an early swipe is remembered until landing`() {
        val run = Run(Route(Trail.ALL[0]), Runner.FOX)
        run.jump(); run.wait(0.5f)
        assertTrue(run.airborne)
        run.jump(); run.wait(0.3f)
        assertEquals(2, run.events.count { it == Event.JUMP })
    }

    @Test fun `a swipe down in the air lands in a slide`() {
        val run = Run(Route(Trail.ALL[0]), Runner.FOX)
        run.jump(); run.wait(0.3f)
        assertTrue(run.y > 1f)
        run.duck(); run.wait(0.12f)
        assertFalse(run.airborne)
        assertTrue(run.slide > 0f)
    }

    @Test fun `the side of a wall bumps you back for free`() {
        val run = Run(Route(Trail(Zone.RUINS, 0)), Runner.FOX)
        val row = run.course.rows.first { '^' in it.cells }
        val wall = row.cells.indexOf('^')
        val beside = if (wall == 0) 1 else wall - 1
        run.turn(beside - run.lane)
        while (run.distance < row.at + TILE) run.step(FRAME)
        run.turn(wall - beside)
        assertEquals(beside, run.lane)
        assertEquals(Event.BUMP, run.events.last())
        assertEquals(0, run.hits)
    }

    @Test fun `a wall can be run along, and left`() {
        val run = Run(Route(Trail(Zone.RUINS, 0)), Runner.FOX)
        val row = upTo('^', run, 0.1f)
        while (run.distance < row.at + TILE) run.step(FRAME)
        assertEquals(WALL_H, run.y, 0.01f)
        play(run, forS = 4f)
        assertEquals(0f, run.y, 0.01f)
        assertEquals(0, run.hits)
    }

    @Test fun `falling in a gap costs a heart and puts you back on the path`() {
        val run = Run(Route(Trail(Zone.RIVER, 0)), Runner.FOX)
        val row = upTo('g', run, 0.6f)
        while (run.distance < row.at + 8f) run.step(FRAME)
        assertEquals(HEARTS - 1, run.hearts)
        assertEquals(1, run.hits)
        assertEquals(0f, run.y, 0.01f)
        assertTrue(Event.FALL in run.events)
    }

    @Test fun `a toucan stays up longer while the finger is down`() {
        fun air(hold: Boolean): Float {
            val run = Run(Route(Trail.ALL[0]), Runner.TOUCAN)
            run.jump(); run.holding = hold
            var t = 0f
            do { run.step(FRAME); t += FRAME } while (run.airborne)
            return t
        }
        assertTrue("${air(true)} against ${air(false)}", air(true) > air(false) + 0.2f)
    }

    @Test fun `trails get harder bit by bit, and never too hard for someone who slips up a lot`() {
        val shares = Trail.ALL.map { t ->
            (0 until 100).count { play(Run(Route(t), Runner.FOX), Autopilot(0.2f, Random(it))).phase == Phase.FINISHED }
        }
        println("Each trail finished with 2 calm moves in 10 wrong, in %: $shares")
        val zones = shares.chunked(TRAILS_PER_ZONE)
        assertTrue("$shares", shares.first() >= 90)
        assertTrue("$shares", shares.min() >= 20)
        for (z in zones) assertTrue("a zone eases in: $shares", z.first() >= 65 && z.first() > z.last())
        for ((a, b) in zones.zipWithNext()) assertTrue("$shares", b.sum() < a.sum() + 25)
    }

    @Test fun `a bounce pad throws you over what no jump clears`() {
        val run = Run(Route(Trail(Zone.ISLES, 0)), Runner.FOX)
        val row = upTo('s', run, 1f)
        val pad = run.course.pads.first { it.at == row.at - BOUNCE_BEFORE && it.lane == row.guide }
        while (run.distance < pad.at + 1f) run.step(FRAME)
        assertTrue(Event.BOUNCE in run.events)
        run.duck() // no diving into it
        while (run.distance < row.at) run.step(FRAME)
        assertEquals(BOUNCE_H, run.y, 0.2f)
        play(run, forS = 1f)
        assertEquals(0, run.hits)
    }

    @Test fun `a penguin is where it looks`() {
        val run = Run(Route(Trail(Zone.PEAKS, 0)), Runner.FOX)
        val penguin = run.course.obstacles.first { it.kind == Kind.PENGUIN }
        assertEquals(laneX(penguin.from), penguin.x(0f), 0.01f)
        assertEquals(laneX(penguin.lane), penguin.x(penguin.at), 0.01f)
    }

    @Test fun `help starts a run in a bubble`() {
        assertTrue(Run(Route(Trail.ALL[0]), Runner.FOX, helped = true).shield)
    }

    @Test fun `a heart is a magnet for whoever has them all`() {
        val run = Run(Route(Trail.ALL[0]), Runner.FOX)
        val heart = Pickup(Power.HEART, 1, 0f, 0f)
        assertEquals(Power.MAGNET, run.powerOf(heart))
        while (run.hearts == HEARTS) run.step(FRAME)
        assertEquals(Power.HEART, run.powerOf(heart))
    }
}
