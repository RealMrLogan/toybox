package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HazardsTest {
    /** A flat run over whatever [build] puts on it. */
    private fun run(kind: Kind = Kind.BREAKER, spec: Spec = specOf(kind), boss: BossKind? = null, build: Layout.() -> Unit) =
        Run(Layout().apply { build(); flat(400f) }.track("Test", Theme.FOUNDRY, 0, 1f, boss), spec, kind).apply { start() }

    private fun Run.seconds(s: Float, each: Run.() -> Unit = {}) = repeat((s / DT).toInt()) { each(); step(DT) }
    private val Run.lost get() = player.spec.armour - player.armour

    @Test fun `molten metal burns and the digger minds it least`() {
        fun burnt(kind: Kind) = run(kind, specOf(kind).copy(armour = 9999f)) { slag(60f) }.apply { seconds(2f) }.lost
        assertTrue(burnt(Kind.BREAKER) > 20f)
        assertTrue(burnt(Kind.DIGGER) < burnt(Kind.BREAKER) / 2)
    }

    @Test fun `a jump at speed clears the molten metal`() {
        // As fast as three engine upgrades, which is how players arrive in the Foundry.
        val run = run(spec = specOf(Kind.BREAKER).copy(topSpeed = 15.1f, pull = 13.4f)) { flat(60f); jump(3f, slag = 5f) }
        run.seconds(10f, goodDriver)
        assertTrue("at ${run.player.x}", run.player.x > 85f)
        assertEquals(0f, run.lost, 0f)
    }

    @Test fun `flatcars carry a machine that isn't driving`() {
        val run = run { flat(10f); flatcars(80f, 6f) }
        run.seconds(12f) { controls.gas = player.x < 14f }
        assertTrue("at ${run.player.x} doing ${run.player.vx}", run.player.vx > 4f)
    }

    @Test fun `flatcars running backwards slow a machine down`() {
        fun distance(speed: Float) = run { flatcars(300f, speed) }.apply { seconds(8f) { controls.gas = true } }.player.x
        assertTrue(distance(-6f) < distance(6f) - 40f)
    }

    @Test fun `oil makes braking take longer`() {
        fun slide(build: Layout.() -> Unit) = run { flat(60f); build() }.let { r ->
            while (r.player.x < 62f) { r.controls.gas = true; r.step(DT) }
            r.controls.gas = false; r.controls.brake = true
            while (r.player.vx > 1f) r.step(DT)
            r.player.x
        }
        assertTrue(slide { oil(80f) } > slide { flat(80f) } + 8f)
    }

    @Test fun `a ladle and a train hurt only while they act and warn first`() {
        for (rig in listOf(Rig.LADLE, Rig.CROSSING)) {
            val run = run { if (rig == Rig.LADLE) ladle() else crossing() }
            val fixture = run.track.fixtures.single()
            var warned = false
            while (run.lost == 0f && run.time < 10f) {
                warned = warned || fixture.stage(run.time) == Fixture.Stage.WARN
                run.step(DT)
                run.player.x = 0f
            }
            assertTrue("$rig", warned && run.lost > 0f)
            assertEquals(Fixture.Stage.ACT, fixture.stage(run.time))
        }
    }

    @Test fun `steam throws a machine up without hurting it`() {
        val run = run { vent() }
        var top = 0f
        run.seconds(5f) { top = maxOf(top, -player.y) }
        assertTrue("rose to $top", top > 4f)
        assertEquals(0f, run.lost, 0f)
    }

    @Test fun `a drum hurts whoever stays and not whoever drives on`() {
        fun lost(gas: (Run) -> Boolean) = run { flat(50f); drum() }.apply { seconds(12f) { controls.gas = gas(this); controls.brake = !controls.gas && player.vx > 0.3f } }.lost
        assertEquals(0f, lost { true }, 0f)
        assertTrue(lost { it.player.x < 46f } > 0f)
    }

    @Test fun `drums set each other off`() {
        val run = run { flat(50f); drum(); flat(4f); drum(); flat(4f); drum() }
        run.seconds(1f)
        run.drums[0].fuse = 0.1f
        run.seconds(1f)
        assertTrue(run.drums.isEmpty())
    }

    @Test fun `a torch burns a player who stays in front of it`() {
        val run = run(spec = specOf(Kind.BREAKER).copy(armour = 9999f)) { wave(Kind.TORCH) }
        var fired = false
        run.seconds(20f) { controls.gas = true; fired = fired || enemies.any { it.firing }; events.removeAll { it.effect != Effect.BURN } }
        assertTrue(fired)
        assertTrue(run.events.any { it.effect == Effect.BURN })
    }

    @Test fun `a sapper drops charges that go off by themselves`() {
        val run = run { wave(Kind.SAPPER) }
        var seen = false
        run.seconds(6f) { seen = seen || drums.any { it.charge } }
        assertTrue(seen && run.events.any { it.effect == Effect.BOOM })
    }

    @Test fun `the smelter only gives while its door is open`() {
        val run = run(spec = specOf(Kind.BREAKER).copy(armour = 9999f), boss = BossKind.SMELTER) { flat(900f) }
        val boss = run.boss!!
        while (boss.hearts == Boss.HEARTS && run.time < 120f) {
            val before = boss.health; val open = boss.open
            run.controls.gas = true; run.step(DT)
            if (boss.health < before) assertTrue(open || boss.open)
        }
        assertEquals(Boss.HEARTS - 1, boss.hearts)
    }

    @Test fun `a keg batted back opens the refiner`() {
        val run = run(spec = specOf(Kind.BREAKER).copy(armour = 9999f), boss = BossKind.REFINER) { flat(900f) }
        val boss = run.boss!!
        assertFalse(boss.open)
        while (!boss.open && run.time < 60f) { run.controls.gas = true; run.step(DT) }
        assertTrue(boss.open)
        assertTrue(run.events.any { it.effect == Effect.CLANG_BACK })
    }

    @Test fun `the express loses a wagon at a time`() {
        val run = run(spec = specOf(Kind.BREAKER).copy(armour = 9999f), boss = BossKind.EXPRESS) { flat(2000f) }
        val boss = run.boss!!
        val length = boss.x - boss.wallX
        while (boss.hearts == Boss.HEARTS && run.time < 120f) { run.controls.gas = true; run.controls.boost = true; run.step(DT) }
        assertEquals(length - Express.WAGON, boss.x - boss.wallX, 0.01f)
    }
}
