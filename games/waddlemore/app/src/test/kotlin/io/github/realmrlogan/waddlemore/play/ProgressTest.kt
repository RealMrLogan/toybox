package io.github.realmrlogan.waddlemore.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private class Memory : ProgressStore { val kept = HashMap<String, Int>(); override fun get(name: String) = kept[name] ?: 0; override fun set(name: String, value: Int) { kept[name] = value } }

    @Test fun `a road pays once, and opens the next`() {
        val p = Progress(Memory()).player; p.stage = Stage.ADD; assertTrue(p.open(Road.ALL[0])); assertFalse(p.open(Road.ALL[1]))
        val r = Bot(Run(Road.ALL[0], p.learner()), 2, 1f).play(); assertTrue(r.won); p.keep(r); val home = p.home; assertEquals(r.n, home); p.keep(r); assertEquals(home, p.home)
        assertTrue(p.open(Road.ALL[1])); assertEquals(1, p.furthest.index); assertTrue(p.asked(Skill.ADD) + p.asked(Skill.MORE) > 0); assertTrue(p.points(Stage.ADD) > 0); assertEquals(0, p.points(Stage.COUNT))
    }

    @Test fun `players don't share anything`() {
        val all = Progress(Memory()); all.players[0].stage = Stage.TIMES; all.who = 1; assertFalse(all.player.begun); all.player.stage = Stage.COUNT; assertEquals(Stage.TIMES, all.players[0].stage); assertEquals(Stage.COUNT, all.player.stage)
    }

    @Test fun `nonsense in the store is not a crash`() {
        val m = Memory(); m.kept["who"] = 99; m.kept["p3stage"] = 77; m.kept["p3flock"] = -4; m.kept["p3points0"] = 9999; val p = Progress(m).player; assertEquals(Stage.COUNT, p.stage); assertEquals(Flock.DUCK, p.flock); assertEquals(5, p.learner().rung)
    }

    @Test fun `eggs add up over several runs`() {
        val m = Memory(); val p = Player(m, 0); val road = Road.ALL[10]; assertEquals(2, road.nests); m.set("p0eggs10", 1); p.stage = Stage.COUNT
        var seed = 0; while (p.eggs(road) != 3) p.keep(Bot(Run(road, p.learner(), 0, seed++), seed, 0.8f).play()); assertEquals(2, p.stars(road) and 2)
    }
}
