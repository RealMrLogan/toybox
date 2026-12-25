package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each kind of track asks for: how it is won, how it is lost, and what its second star takes. */
class GoalsTest {
    private val strong = specOf(Kind.BREAKER).copy(armour = 9999f, topSpeed = 24f, pull = 26f, bite = 90f)
    private fun run(aim: Aim, build: Layout.() -> Unit = { flat(260f) }) =
        Run(Layout().apply { flat(34f); wave(Kind.NIPPER); build(); flat(80f) }.track("Goal", Theme.SCRAPYARD, aim.need, 0.5f, aim = aim), strong).apply { start() }
    private fun Run.play(gas: Boolean, seconds: Float = 200f) = apply { controls.gas = gas; while (!over && time < seconds) step(DT) }

    @Test fun `a race is lost when the clock runs out and pays for time to spare`() {
        assertEquals(Phase.LOST, run(Aim(Goal.RACE, clock = 5f)).play(true).phase)
        assertEquals(3, run(Aim(Goal.RACE, clock = 100f)).play(true).stars)
        val close = run(Aim(Goal.RACE, clock = 100f)).play(true).time * 1.1f
        assertEquals(2, run(Aim(Goal.RACE, clock = close)).play(true).stars)
    }

    @Test fun `a last stand is won by the clock and more hunters keep coming`() {
        val run = run(Aim(Goal.SURVIVE, 3, 30f)) { flat(2000f) }.play(false)
        assertEquals(Phase.WON, run.phase)
        assertEquals(30f, run.time, 0.1f)
        assertTrue(run.enemies.isNotEmpty() || run.eaten > 0)
    }

    @Test fun `a hunt is won by eating enough and lost by the clock`() {
        val run = run(Aim(Goal.HUNT, 3, 90f)) { flat(2000f) }.apply { drive(1, goodDriver) }
        assertEquals(Phase.WON, run.phase)
        assertEquals(3, run.eaten)
        assertEquals(Phase.LOST, run(Aim(Goal.HUNT, 50, 8f)) { flat(2000f) }.play(false).phase)
    }

    @Test fun `a bolt rush counts what was picked up at the finish`() {
        assertEquals(Phase.WON, run(Aim(Goal.COLLECT, 20)).play(true).phase)
        assertEquals(Phase.LOST, run(Aim(Goal.COLLECT, 5000)).play(true).phase)
    }

    @Test fun `loops count as tricks`() {
        val run = run(Aim(Goal.STUNT, 1)) { flat(30f); loop(); flat(60f) }.play(true)
        assertEquals(1, run.player.loops)
        assertTrue(run.mastered)
        assertTrue(!run(Aim(Goal.STUNT, 1)).play(true).mastered)
    }

    @Test fun `the slag catches whoever waits`() {
        val run = Run(Worlds.track(67), strong.copy(armour = 60f)).apply { start() }.play(false)
        assertEquals(Phase.LOST, run.phase)
        assertTrue(run.time in 5f..40f)
    }

    @Test fun `a duel brings one giant and a chase one gold hauler and both are won by eating it`() {
        for (goal in listOf(Goal.DUEL, Goal.CHASE)) {
            val run = run(Aim(goal, clock = 60f)) { flat(2000f) }
            run.controls.gas = true
            repeat(240) { run.step(DT) }
            val prize = run.prize
            assertNotNull(prize)
            if (goal == Goal.DUEL) assertTrue(prize!!.spec.size > 1.5f) else assertEquals(Kind.HAULER, prize!!.kind)
            prize!!.armour = 0f
            run.step(DT)
            assertEquals(Phase.WON, run.phase)
            assertTrue(run.mastered)
        }
    }

    @Test fun `a good driver can win every track behind a boss`() {
        for (t in Worlds.front until Worlds.size) {
            val step = Worlds.world(t) + 1
            val spec = specOf(Kind.BREAKER).let { it.copy(topSpeed = it.topSpeed + 0.45f * step, pull = it.pull + 0.5f * step, bite = it.bite + 6f * step, armour = it.armour + 45f * step, boost = it.boost + 0.8f * step, repair = 3f * step) }
            assertTrue(Worlds.name(t), (0 until 12).any { seed -> Run(Worlds.track(t), spec, enemyBite = 0.6f).apply { drive(seed, goodDriver) }.phase == Phase.WON })
        }
    }
}
