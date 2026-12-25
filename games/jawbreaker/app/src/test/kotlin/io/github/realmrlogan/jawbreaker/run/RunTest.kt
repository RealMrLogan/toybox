package io.github.realmrlogan.jawbreaker.run

import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.MemoryStore
import io.github.realmrlogan.jawbreaker.garage.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private val flat = Track.of(listOf(Piece(300f, 0f) { it }), emptyList())

    private fun settle(m: Machine, track: Track, seconds: Float, throttle: Float = 0f) =
        repeat((seconds / DT).toInt()) { m.step(DT, throttle, false, track) }

    @Test fun `a parked machine rests on its wheels`() {
        val m = Machine(Kind.BREAKER, specOf(Kind.BREAKER), 10f, flat)
        settle(m, flat, 3f)
        assertEquals(0f, m.speed, 0.05f)
        assertEquals(0f, m.angle, 0.03f)
        assertFalse(m.airborne)
    }

    @Test fun `gas approaches top speed and brake stops then reverses`() {
        val m = Machine(Kind.BREAKER, specOf(Kind.BREAKER), 0f, flat)
        settle(m, flat, 6f, 1f)
        assertTrue("speed ${m.vx}", m.vx > 11f && m.vx <= 13f)
        settle(m, flat, 3f, -1f)
        assertTrue("speed ${m.vx}", m.vx < -1f)
    }

    @Test fun `a machine on its roof rights itself`() {
        val m = Machine(Kind.BREAKER, specOf(Kind.BREAKER), 10f, flat)
        m.y -= 1f; m.angle = Math.PI.toFloat()
        settle(m, flat, 4f)
        assertEquals(0f, m.angle, 0.05f)
    }

    @Test fun `held gas doesn't keep a righted machine on its roof`() {
        for (kind in listOf(Kind.BREAKER, Kind.HOPPER)) {
            val m = Machine(kind, specOf(kind), 10f, flat)
            m.y -= 1f; m.angle = Math.PI.toFloat()
            settle(m, flat, 6f, 1f)
            assertTrue("$kind at ${m.x}", m.x > 25f)
        }
    }

    @Test fun `only the jaw behind bites`() {
        val back = Machine(Kind.NIPPER, specOf(Kind.NIPPER), 10f, flat)
        val front = Machine(Kind.BREAKER, specOf(Kind.BREAKER), 13f, flat)
        assertTrue(back.reaches(front))
        assertFalse(front.reaches(back))
    }

    @Test fun `a mine hurts the machine that drives onto it`() {
        val run = Run(Track.of(listOf(Piece(300f, 0f) { it }), listOf(Wave(0f, Kind.NIPPER))), specOf(Kind.BREAKER))
        run.start()
        run.step(DT)
        run.dropMine()
        repeat(600) { run.step(DT) }
        assertEquals(1, run.eaten)
        assertEquals(specOf(Kind.NIPPER).bolts, run.bolts)
    }

    @Test fun `pausing freezes the run and bolts are paid once`() {
        val run = Run(Scrapyard.track(2), specOf(Kind.BREAKER))
        run.start(); run.controls.gas = true
        repeat(600) { run.step(DT) }
        assertTrue(run.bolts > 0)
        assertEquals(run.bolts, run.takeUnpaid())
        assertEquals(0, run.takeUnpaid())
        run.pause()
        val x = run.player.x
        run.step(DT)
        assertEquals(x, run.player.x, 0f)
    }

    @Test fun `a full flip off a ramp counts`() {
        val run = Run(Scrapyard.track(2), specOf(Kind.BREAKER))
        val m = run.player
        m.y -= 9f
        repeat(400) { if (m.flips == 0) m.step(DT, if (m.spin > -6f || m.airborne) 1f else 0f, false, run.track) }
        assertEquals(1, m.flips)
    }

    @Test fun `a magnet holds the player back`() {
        fun distance(vararg waves: Wave): Float {
            val run = Run(Track.of(listOf(Piece(900f, 0f) { it }), waves.toList()), specOf(Kind.BREAKER).copy(armour = 9999f))
            run.start(); run.controls.gas = true
            repeat(1200) { run.step(DT) }
            return run.player.x
        }
        assertTrue(distance(Wave(20f, Kind.MAGNET)) < distance() - 4f)
    }

    @Test fun `the press can only be bitten while it is stuck`() {
        val run = Run(Scrapyard.track(7), specOf(Kind.BREAKER).copy(armour = 9999f))
        val boss = run.boss!!
        run.start(); run.controls.gas = true
        while (boss.pistons == Crusher.PISTONS && run.time < 200f) {
            val before = boss.health
            run.step(DT)
            if (boss.health < before && boss.pistons == Crusher.PISTONS) assertEquals(Crusher.State.STUCK, boss.state)
        }
        assertEquals(Crusher.PISTONS - 1, boss.pistons)
    }

    @Test fun `standing under the press hurts`() {
        val run = Run(Scrapyard.track(7), specOf(Kind.BREAKER))
        run.start(); run.controls.gas = true
        while (run.time < 30f && run.events.none { it.effect == Effect.SLAM }) run.step(DT)
        assertTrue(run.player.armour < run.player.spec.armour)
    }
}
