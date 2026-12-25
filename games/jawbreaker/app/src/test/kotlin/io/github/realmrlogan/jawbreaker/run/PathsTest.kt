package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Roads above and below each other, loops, canisters, and what landing on the roof costs. */
class PathsTest {
    private fun run(spec: Spec = specOf(Kind.BREAKER), build: Layout.() -> Unit) =
        Run(Layout().apply { flat(40f); build(); flat(300f) }.track("Paths", Theme.SCRAPYARD, 0, 1f), spec).apply { start(); canisterTaken.fill(true) }
    private fun Run.until(x: Float, gas: Run.() -> Boolean = { true }, each: Run.() -> Unit = {}) {
        while (player.x < x && time < 60f) { controls.gas = gas(); each(); step(DT) }
        assertTrue("stuck at ${player.x}", player.x >= x)
    }

    @Test fun `at a fork speed leads over the bridge and a slow machine finds the low road`() {
        fun lowest(gas: Run.() -> Boolean): Float { var y = -99f; run { fork(6f) }.until(120f, gas) { y = maxOf(y, player.y) }; return y }
        assertTrue(lowest { true } < 0f)
        assertTrue(lowest { player.vx < 6f } > 3f)
    }

    @Test fun `loose planks hold whoever keeps moving and drop whoever stops`() {
        val fast = run { canyon(7f) }
        fast.until(110f) { assertTrue("fell at ${player.x}", player.y < 1f) }
        val slow = run { canyon(7f) }
        slow.until(60f, { player.vx < 5f })
        repeat(300) { slow.controls.gas = false; slow.controls.brake = slow.player.vx > 0.5f; slow.step(DT) }
        assertTrue(slow.player.y > 1f)
        slow.controls.brake = false
        slow.until(120f) // and there is always a way out
    }

    @Test fun `two springs lead to the highest road`() {
        var top = 0f
        run { tower() }.until(120f) { player.deck?.let { top = minOf(top, it.at(player.x)) } }
        assertTrue("$top", top < -6f)
    }

    @Test fun `a loop takes speed and gas`() {
        val round = run { loop() }
        val before = round.bolts
        round.until(100f)
        assertEquals(1, round.player.loops)
        assertTrue(round.bolts > before)
        val slow = run { loop() }
        slow.until(100f, { player.vx < 7f })
        assertEquals(0, slow.player.loops)
        val quits = run { loop() }
        quits.until(50f)
        while (quits.player.loop == null) { quits.controls.gas = true; quits.step(DT) }
        quits.controls.gas = false
        repeat(600) { quits.step(DT) }
        assertEquals(0, quits.player.loops)
        assertEquals(null, quits.player.loop)
    }

    @Test fun `each landing on the roof costs armour once and padding softens it`() {
        fun crash(spec: Spec = specOf(Kind.BREAKER)): Run = run(spec) { }.apply {
            repeat(60) { step(DT) }
            player.y -= 1.2f; player.angle = Math.PI.toFloat()
            repeat(600) { step(DT) }
        }
        val run = crash()
        assertEquals(1, run.player.crashes)
        val cost = run.player.spec.armour - run.player.armour
        assertTrue("$cost", cost in 8f..25f)
        assertEquals(cost / 2, crash(specOf(Kind.BREAKER).copy(padding = 0.5f)).let { it.player.spec.armour - it.player.armour }, 0.1f)
    }

    @Test fun `every canister does its job for a while`() {
        val run = run { }
        val byPower = Power.entries.associateWith { p -> (0 until Worlds.size).firstNotNullOf { t -> Worlds.track(t).let { track -> track.canisters.firstOrNull { it.power == p }?.let { track to it } } } }
        for ((power, found) in byPower) {
            val (track, canister) = found
            val r = Run(track, run.player.spec).apply { start(); player.armour = 40f }
            r.step(DT)
            r.player.x = canister.x; r.player.y = canister.y; r.step(DT)
            assertTrue("$power", r.canisterTaken.any { it })
            assertEquals(power.seconds, r.powers[power.ordinal], 0.02f)
            if (power == Power.FIX) assertTrue(r.player.armour > 60f)
            if (power == Power.SHIELD) assertTrue(r.shield > 4f)
        }
    }

    @Test fun `every track has more than one way and something to pick up`() {
        for (i in 0 until Worlds.size) {
            val t = Worlds.track(i)
            assertTrue(t.name, t.canisters.size >= 3)
            assertTrue(t.name, t.boss != null || t.decks.isNotEmpty())
        }
    }
}
