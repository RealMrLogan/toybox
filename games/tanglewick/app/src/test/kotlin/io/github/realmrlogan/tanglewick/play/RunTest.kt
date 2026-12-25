package io.github.realmrlogan.tanglewick.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DT = 1f / 60

/** Small mazes drawn by hand: # wall, S start, G gate, r rune, o coin, " grass, ~ tide, p pad, i ice, v vent, 1 and 2 twin whirlwinds. */
private fun drawn(vararg rows: String): Maze {
    val m = Maze(rows[0].length, rows.size); val runes = ArrayList<Int>(); val whirl = ArrayList<Int>()
    rows.forEachIndexed { y, r -> r.forEachIndexed { x, c ->
        val i = m.at(x, y); m.open[i] = c != '#'
        when (c) { 'S' -> m.start = i; 'G' -> m.gate = i; 'r' -> runes += i; 'o' -> m.coin[i] = true; '"' -> m.ground[i] = Ground.GRASS; '~' -> m.ground[i] = Ground.TIDE; 'p' -> m.ground[i] = Ground.PAD; 'i' -> m.ground[i] = Ground.ICE; 'v' -> m.ground[i] = Ground.VENT; '1' -> { m.ground[i] = Ground.WHIRL; whirl += i } }
    } }
    if (whirl.size == 2) { m.twin[whirl[0]] = whirl[1]; m.twin[whirl[1]] = whirl[0] }
    m.runes = runes.toIntArray(); return m
}
private fun run(m: Maze, vararg satchel: Int = intArrayOf(3, 3, 3, 3)) = Run(Level(World.GREENHOLLOW, Twist.NONE, 1, 0.3f), satchel, maze = m)
private fun Run.pass(s: Float) { repeat((s / DT).toInt()) { step(DT) } }
private fun Run.orc(x: Int, y: Int, kind: Kind = Kind.GRUNT, face: Int = 3, warden: Boolean = false) = Orc(maze, maze.at(x, y), kind, warden).also { it.face = face; orcs += it }
private fun Run.happened(e: Event) = (0 until events.size).any { events.what(it) == e }

class RunTest {
    private val lane = arrayOf("###############", "#S...ooo.r...G#", "###############")

    @Test fun `runes open the gate and the gate ends the maze`() {
        val r = run(drawn(*lane)); r.steer(1); r.pass(1.5f)
        assertEquals(3, r.coins); assertFalse(r.gateOpen)
        r.pass(1f); assertTrue(r.gateOpen); assertFalse(r.cleared)
        r.pass(1f); assertTrue(r.cleared); assertTrue(r.happened(Event.CLEAR))
    }

    @Test fun `a shut gate does nothing`() {
        val r = run(drawn("#######", "#S.G.r#", "#######")); r.steer(1); r.pass(0.7f); assertFalse(r.over)
        r.pass(0.6f); r.steer(3); r.pass(1f); assertTrue(r.cleared)
    }

    @Test fun `Wick turns at the next opening and stops when the finger lifts`() {
        val m = drawn("########", "#S....r#", "####.###", "####.G##", "########"); val r = run(m)
        r.steer(1); r.pass(0.3f); r.steer(2); r.pass(1.2f)
        assertEquals("took the turning by herself", m.at(4, 3), r.wick.tile)
        val s = run(m); s.steer(1); s.pass(0.3f); s.steer(-1); s.pass(1f); assertFalse(s.moving); assertTrue(s.wick.tile <= m.at(3, 1))
    }

    @Test fun `a flick walks on to the next junction`() {
        val m = drawn("########", "#S....r#", "####.###", "####.G##", "########"); val r = run(m); r.flick(1); r.pass(3f)
        assertEquals(m.at(4, 1), r.wick.tile); assertFalse(r.moving)
    }

    @Test fun `an orc's touch costs a heart, then leaves her be for a moment`() {
        val r = run(drawn(*lane)); r.orc(3, 1); r.pass(1.5f)
        assertEquals(HEARTS - 1, r.hearts); assertEquals(1, r.bumps)
        r.pass(0.5f); assertEquals(HEARTS - 1, r.hearts)
        r.pass(20f); assertEquals(0, r.hearts); assertTrue(r.over); assertFalse(r.cleared)
    }

    @Test fun `spring boots clear a wall and an orc`() {
        val m = drawn("#####", "#S.r#", "#####", "#..G#", "#####"); val r = run(m, 1, 0, 0, 0); r.steer(2)
        assertTrue(r.use(Special.BOOTS)); r.pass(0.6f); assertEquals(m.at(1, 3), r.wick.tile); assertEquals(0, r.satchel[0])
        assertFalse("none left", r.use(Special.BOOTS))
        val o = run(drawn(*lane), 1, 0, 0, 0); o.steer(1); o.orc(2, 1).be(Mood.LAUGH, 9f); o.steer(-1); o.wick.face = 1
        assertTrue(o.use(Special.BOOTS)); o.pass(0.5f); assertEquals(o.maze.at(3, 1), o.wick.tile); assertEquals(HEARTS, o.hearts)
    }

    @Test fun `grass and the cloak hide her, and orcs see along a lane but not through a wall`() {
        fun spotted(prepare: (Run) -> Unit, vararg rows: String): Boolean { val r = run(drawn(*rows)); prepare(r); r.orc(6, 1).be(Mood.LAUGH, 0.05f); r.step(DT); r.pass(0.1f); return r.happened(Event.SPOTTED) }
        assertTrue(spotted({ }, "#########", "#S......#", "#r.....G#", "#########"))
        assertFalse(spotted({ it.wick.put(it.maze.at(1, 1)) }, "#########", "#\"......#", "#r.S...G#", "#########"))
        assertFalse(spotted({ it.use(Special.CLOAK) }, "#########", "#S......#", "#r.....G#", "#########"))
        assertFalse(spotted({ }, "#########", "#S.#....#", "#r.....G#", "#########"))
    }

    @Test fun `a pie draws them and a bell sends them to sleep`() {
        val r = run(drawn(*lane)); val o = r.orc(9, 1, face = 1); assertTrue(r.use(Special.PIE)); assertFalse("one at a time", r.use(Special.PIE))
        r.steer(-1); r.use(Special.CLOAK); r.pass(3f); assertEquals(Mood.EAT, o.mood); assertEquals(HEARTS, r.hearts)
        val b = run(drawn(*lane)); val p = b.orc(4, 1); b.use(Special.BELL); b.pass(3f); assertEquals(Mood.SLEEP, p.mood); assertEquals(b.maze.at(4, 1), p.tile)
    }

    @Test fun `a rammer charges, hits the wall and sees stars`() {
        val r = run(drawn("############", "#S.......r.#", "#.########.#", "#.........G#", "############")); val o = r.orc(7, 1, Kind.RAMMER)
        r.pass(0.4f); assertEquals(Mood.WIND_UP, o.mood); r.steer(2); r.pass(1.6f); assertEquals(Mood.DIZZY, o.mood); assertEquals(HEARTS, r.hearts)
    }

    @Test fun `a smasher makes its own way`() {
        val r = run(drawn("###########", "#S........#", "#########.#", "#r.......G#", "###########")); val o = r.orc(1, 3, Kind.SMASHER); o.goal = r.maze.at(1, 1); o.keen = 9f
        r.pass(1.4f); assertEquals(1, r.walls); assertTrue(r.maze.open[r.maze.at(1, 2)])
    }

    @Test fun `a chucker's snowball slows but doesn't hurt`() { val r = run(drawn(*lane)); r.orc(6, 1, Kind.CHUCKER); r.pass(1.2f); assertTrue(r.slow > 0); assertEquals(HEARTS, r.hearts) }

    @Test fun `ground rules`() {
        val pad = run(drawn("########", "#S.p..r#", "#.####G#", "#......#", "########")); pad.steer(1); pad.pass(1f); assertTrue(pad.padDown[pad.maze.at(3, 1)] > 0); assertFalse(pad.canStand(pad.maze.at(3, 1))); pad.pass(PAD_DOWN_S + 1); assertTrue(pad.canStand(pad.maze.at(3, 1)))
        val ice = run(drawn("##########", "#Siiii..r#", "#.######G#", "##########")); ice.steer(1); ice.pass(0.3f); ice.steer(-1); ice.pass(2f); assertEquals("slid to the end", ice.maze.at(6, 1), ice.wick.tile)
        val vent = run(drawn("#####", "#Sv.#", "#rG.#", "#####")); vent.steer(1); vent.pass(0.25f); vent.steer(-1); vent.pass(VENT_REST + VENT_GLOW + VENT_BURST); assertEquals(HEARTS - 1, vent.hearts)
        val whirl = run(drawn("#########", "#S1.#1..#", "#..r#..G#", "#########")); whirl.steer(1); whirl.pass(0.3f); assertTrue(whirl.maze.x(whirl.wick.on) >= 5)
        val tide = run(drawn("########", "#S~~~.r#", "######G#", "########")); tide.pass(TIDE_OUT + 0.5f); val o = tide.orc(5, 1); tide.pass(TIDE_IN - 2f); assertTrue("kept out", tide.maze.x(o.on) >= 5); assertEquals(HEARTS, tide.hearts)
    }

    @Test fun `a bubble takes the bump`() {
        val m = drawn(*lane); m.boosts[m.at(2, 1)] = Boost.BUBBLE; val r = run(m); r.steer(1); r.pass(0.3f); assertTrue(r.bubble); r.orc(5, 1); r.pass(0.8f)
        assertFalse(r.bubble); assertEquals(HEARTS, r.hearts)
    }

    @Test fun `long play makes no mess`() { // every kind at once, in the biggest maze, for ten minutes
        val r = Run(Level(World.CLOUDCROWN, Twist.WARDEN, 3, 1f), intArrayOf(3, 3, 3, 3), 1); Kind.entries.forEach { r.orcs += Orc(r.maze, r.maze.gate, it) }
        val d = kotlin.random.Random(1); repeat(36_000) { if (it % 20 == 0) r.steer(d.nextInt(4)); r.step(1f / 60); if (r.over) return; for (o in r.orcs) assertTrue(r.maze.open[o.on]) }
    }

    /** Rubbish on the heap is what makes a cheap tablet stutter. */
    @Test fun `a run makes nothing while it goes`() {
        val threads = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        for (w in World.entries) {
            val run = Run(levelFor(w, 95, 24), startHearts = HEARTS_MOST)
            fun go(n: Int) = repeat(n) { run.steer(it / 40 % 4); run.step(1 / 120f); run.events.clear() }
            go(600)
            val before = threads.getThreadAllocatedBytes(Thread.currentThread().id); go(3000)
            val made = threads.getThreadAllocatedBytes(Thread.currentThread().id) - before
            assertTrue("$w made $made bytes", made < 20_000)
        }
    }
}
