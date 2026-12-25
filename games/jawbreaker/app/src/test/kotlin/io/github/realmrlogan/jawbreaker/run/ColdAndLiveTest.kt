package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Deep Freeze and the Powerhouse brought, and the parts and gadgets that came with them. */
class ColdAndLiveTest {
    private fun run(spec: Spec = specOf(Kind.BREAKER), gadget: Gadget = Gadget.MINES, boss: BossKind? = null, build: Layout.() -> Unit) =
        Run(Layout().apply { build(); flat(400f) }.track("Test", Theme.ICE, 0, 0.5f, boss), spec, Kind.BREAKER, gadget = gadget).apply { start() }
    private fun Run.seconds(s: Float, each: Run.() -> Unit = {}) = repeat((s / DT).toInt()) { each(); step(DT) }
    private val Run.lost get() = player.spec.armour - player.armour
    private val tough = specOf(Kind.BREAKER).copy(armour = 9999f)

    @Test fun `wheels slip on ice but boost still pushes`() {
        fun speed(build: Layout.() -> Unit, boosts: Boolean) = run { build() }.apply { seconds(1.5f) { controls.gas = true; controls.boost = boosts } }.player.vx
        val slipping = speed({ ice(200f) }, false)
        assertTrue(slipping < speed({ flat(200f) }, false) * 0.8f)
        assertTrue(speed({ ice(200f) }, true) > slipping * 1.5f)
    }

    @Test fun `an icicle slows what it hits and a coil takes boost`() {
        for (rig in listOf(Rig.ICICLE, Rig.COIL)) {
            val run = run { if (rig == Rig.COIL) coil() else icicle() }
            val fixture = run.track.fixtures.single()
            var warned = false
            while (run.lost == 0f && run.time < 10f) { warned = warned || fixture.stage(run.time) == Fixture.Stage.WARN; run.step(DT); run.player.x = 0f }
            assertTrue("$rig", warned && run.lost > 0f)
            if (rig == Rig.COIL) assertTrue(run.boost < 0.8f) else assertTrue(run.player.chill > 0f)
        }
    }

    @Test fun `a live rail fills the boost`() {
        val run = run { flat(150f); rail(200f) }
        run.canisterTaken.fill(true) // one of them fills the boost as well
        while (run.boost > 0f) { run.controls.boost = true; run.step(DT) }
        run.controls.boost = false; run.controls.gas = true
        while (run.player.x < 150f) run.step(DT)
        assertTrue(run.boost < 0.6f)
        run.seconds(2.5f)
        assertTrue(run.boost > 0.95f)
    }

    @Test fun `wind blows both ways and only where it is windy`() {
        val gusts = run { wind = true }.track.let { t -> List(1000) { i -> t.gust(i * 0.01f) } }
        assertTrue(gusts.max() > 0.9f && gusts.min() < -0.9f && gusts.count { it == 0f } > 300)
        assertEquals(0f, run { }.track.gust(4f), 0f)
    }

    @Test fun `only a boosting or falling jaw dents a plough`() {
        fun eats(boosts: Boolean): Boolean {
            val run = run(tough.copy(boostSeconds = 99f)) { flat(4f); wave(Kind.PLOUGH) }
            run.seconds(20f) { controls.gas = enemies.none { it.x < player.x + 2f }; controls.boost = boosts && controls.gas }
            return run.eaten == 1
        }
        assertFalse(eats(false))
        assertTrue(eats(true))
    }

    @Test fun `a zapper warns and then steals boost`() {
        val run = run(tough) { flat(4f); wave(Kind.ZAPPER) }
        var warned = false
        while (run.boost > 0.8f && run.time < 20f) { run.controls.gas = true; run.step(DT); warned = warned || run.enemies.any { it.lighting } }
        assertTrue(warned && run.boost < 0.8f)
    }

    @Test fun `boost smashes a snowball and a plain jaw doesn't`() {
        fun lost(boosts: Boolean) = run { }.apply {
            shots += Shot(Shot.Load.SNOWBALL, 14f, -1f, -3f, 0f)
            seconds(3f) { controls.gas = true; controls.boost = boosts }
            assertTrue(shots.isEmpty())
        }
        assertEquals(0f, lost(true).lost, 0f)
        assertEquals(1, lost(true).smashed)
        assertTrue(lost(false).lost > 0f)
    }

    @Test fun `ramming the dynamo drains it faster than waiting`() {
        fun opens(rams: Boolean): Float {
            val run = run(tough.copy(boostSeconds = 99f), boss = BossKind.DYNAMO) { flat(300f) }
            while (!run.boss!!.open && run.time < 60f) { run.controls.gas = true; run.controls.boost = rams; run.step(DT) }
            return run.time
        }
        assertTrue("${opens(true)} ${opens(false)}", opens(true) < opens(false) - 2f)
        assertTrue(opens(false) < 25f)
    }

    @Test fun `a saw cuts scrap and each hunter once, and may finish a boss`() {
        val run = run(gadget = Gadget.SAW) { flat(12f); gate() }
        run.enemies += Machine(Kind.HAULER, specOf(Kind.HAULER), 9f, run.track)
        run.useGadget()
        run.seconds(1.2f)
        assertTrue(run.gates.isEmpty())
        assertEquals(specOf(Kind.HAULER).armour - 42f, run.enemies.single().armour, 0.5f)
        assertEquals(1, run.gadgetsUsed)
        val fight = run(gadget = Gadget.SAW, boss = BossKind.AVALANCHE) { flat(300f) }
        while (!fight.boss!!.open) fight.step(DT)
        while (!fight.boss!!.beaten) if (fight.boss!!.bitten(500f) && fight.boss!!.hearts == 0) break
        fight.useGadget(); fight.useGadget()
        fight.seconds(1f) // must not trip over the shots it clears
    }

    @Test fun `fix mends and keeps its charge when there is nothing to mend`() {
        val run = run(gadget = Gadget.FIX) { }
        run.useGadget()
        assertEquals(1, run.charges)
        run.player.armour = 40f
        run.useGadget()
        assertEquals(70f, run.player.armour, 0.5f)
        assertEquals(0, run.charges)
    }

    @Test fun `padding softens crashes and spikes hurt biters`() {
        fun crash(padding: Float) = run(specOf(Kind.BREAKER).copy(padding = padding)) { ladle() }.apply { while (lost == 0f && time < 9f) { step(DT); player.x = 0f } }.lost
        assertEquals(crash(0f) / 2, crash(0.5f), 0.01f)
        val run = run(tough.copy(spikes = 20f, bite = 0f)) { flat(4f); wave(Kind.RAM) }
        while (run.lost == 0f && run.time < 20f) { run.controls.gas = true; run.step(DT) }
        val ram = run.enemies.single()
        assertTrue(ram.spec.armour - ram.armour >= 20f)
    }
}
