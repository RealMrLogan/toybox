package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** How the pedals and gadgets feel, on a long flat road unless a test says otherwise. */
class ControlsTest {
    private fun road(waves: List<Wave> = emptyList(), decks: List<Deck> = emptyList(), springs: List<Float> = emptyList(), gates: List<Float> = emptyList(), shredder: Float = 0f) =
        Track.of(listOf(flat(900f)), waves, decks = decks, springs = springs.map { Spring(it) }, gates = gates, shredder = shredder)
    private fun run(track: Track = road(), gadget: Gadget = Gadget.MINES) = Run(track, specOf(Kind.BREAKER), gadget = gadget).also { it.start() }
    private fun Run.drive(seconds: Float) = repeat((seconds / DT).toInt()) { step(DT) }

    @Test fun `boost drives without the gas pedal`() {
        val run = run()
        run.controls.boost = true
        run.drive(1f)
        assertTrue(run.player.vx > 8f)
    }

    @Test fun `braking stops first and backs up only when it is held`() {
        val run = run()
        run.controls.gas = true; run.drive(2f)
        run.controls.gas = false; run.controls.brake = true
        while (run.player.vx > 0.5f) run.step(DT)
        val stopped = run.player.x
        run.drive(0.3f)
        assertTrue(abs(run.player.x - stopped) < 0.5f)
        run.drive(2f)
        assertTrue(run.player.vx < -1f)
    }

    @Test fun `with no pedal down a tilted machine levels itself in the air`() {
        val m = run().player
        m.y -= 25f; m.angle = 0.9f
        repeat(120) { m.step(DT, 0f, false, road()) }
        assertTrue(m.airborne)
        assertTrue("still at ${m.angle}", abs(m.angle) < 0.2f)
    }

    @Test fun `after the pause card nothing moves until a pedal is pressed`() {
        val run = run()
        run.controls.gas = true; run.drive(1f)
        run.pause(); run.resume()
        val x = run.player.x
        run.drive(1f)
        assertEquals(x, run.player.x, 0f)
        run.start(); run.drive(1f)
        assertTrue(run.player.x > x)
    }

    @Test fun `a spring reaches the upper road and its end leads back down`() {
        val run = run(road(springs = listOf(40f), decks = listOf(Deck(43f, 73f, -3.2f))))
        run.controls.gas = true
        var up = false
        while (run.player.x < 100f) { run.step(DT); up = up || run.player.deck != null && !run.player.airborne }
        assertTrue(up)
        assertEquals(null, run.player.deck)
        assertTrue(run.player.y > -3f)
    }

    @Test fun `who drives underneath stays underneath`() {
        val run = run(road(decks = listOf(Deck(43f, 73f, -3.2f))))
        run.controls.gas = true
        while (run.player.x < 90f) { run.step(DT); assertEquals(null, run.player.deck) }
    }

    @Test fun `scrap stops a slow machine until it is eaten and a boosting one smashes it`() {
        val slow = run(road(gates = listOf(12f)))
        slow.controls.gas = true; slow.drive(1.5f)
        assertEquals(1, slow.gates.size)
        assertTrue(slow.player.x < 12f)
        slow.drive(6f)
        assertEquals(0, slow.gates.size)
        val fast = run(road(gates = listOf(12f)))
        fast.controls.boost = true; fast.drive(1.6f)
        assertEquals(0, fast.gates.size)
    }

    @Test fun `standing still for the shredder hurts but never holds on`() {
        val run = run(road(shredder = 0.6f))
        run.drive(6f)
        assertTrue(run.player.armour < run.player.spec.armour)
        assertTrue(run.player.x > 5f)
    }

    @Test fun `every gadget does its job and comes back`() {
        val hop = run(gadget = Gadget.SPRINGS)
        hop.drive(0.5f); hop.useGadget(); hop.drive(0.2f)
        assertTrue(hop.player.airborne)
        val left = hop.charges
        hop.useGadget() // not in the air
        assertEquals(left, hop.charges)
        hop.drive(Gadget.SPRINGS.refillS + 0.1f)
        assertEquals(Gadget.SPRINGS.charges, hop.charges)

        val shield = run(gadget = Gadget.SHIELD)
        shield.useGadget(); shield.harm(50f)
        assertEquals(shield.player.spec.armour, shield.player.armour, 0f)

        val shock = run(road(waves = listOf(Wave(0f, Kind.NIPPER))), Gadget.SHOCK)
        while (shock.enemies.none { abs(it.x - shock.player.x) < 5f } && shock.time < 20f) shock.step(DT)
        val before = shock.enemies.first().armour
        shock.useGadget()
        assertTrue(shock.enemies.isEmpty() || shock.enemies.first().armour < before)
    }
}
