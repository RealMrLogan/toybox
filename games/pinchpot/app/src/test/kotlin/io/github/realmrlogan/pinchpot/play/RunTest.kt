package io.github.realmrlogan.pinchpot.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunTest {
    private fun run(level: Int = 1, tool: Tool = Tool.WARM) = Run(Level.ALL[level], 1, tool)
    private fun Run.wait(s: Float) { repeat((s / STEP_S).toInt()) { step(); eachEvent { } } }
    /** Puts [k] down without paying for it. */
    private fun Run.put(k: Kind, row: Int, col: Int) = Piece(k, row, col).also { cells[row * COLS + col] = it }

    @Test fun `two clays make the same thing whichever goes first, and a mix takes no more`() {
        for (a in Clay.entries) for (b in Clay.entries) assertEquals(Kind.mix(Kind.of(a), b), Kind.mix(Kind.of(b), a))
        assertEquals(10, Clay.entries.flatMap { a -> Clay.entries.map { b -> Kind.mix(Kind.of(a), b) } }.toSet().size)
        assertNull(Kind.mix(Kind.POPPER, Clay.RED))
    }

    @Test fun `clay costs clay, and its tub needs a moment`() {
        val r = run(); val had = r.clay
        assertTrue(r.press(Clay.YELLOW, 0, 0)); assertEquals(had - Clay.YELLOW.cost, r.clay)
        assertFalse("the tub is still hard", r.press(Clay.YELLOW, 1, 0)); r.wait(Clay.YELLOW.wait + 0.1f); assertTrue(r.press(Clay.YELLOW, 0, 0)); assertEquals(Kind.HONEYPOT, r.at(0, 0)?.kind)
        assertFalse("white comes later", r.press(Clay.WHITE, 3, 3))
        val before = r.clay; assertTrue(r.peel(0, 0)); assertNull(r.at(0, 0)); assertEquals(before + 2, r.clay)
    }

    @Test fun `pellets stop at a shield, and lobs go over it`() {
        fun left(k: Kind): Pair<Float, Float> { val r = run(); r.put(k, 2, 1); val f = r.spawn(FoeKind.BUTTON, 2, 6f)!!; r.wait(4f); return f.hp to f.armour }
        assertEquals(FoeKind.BUTTON.hp, left(Kind.FLICK).first, 0f); assertTrue(left(Kind.FLICK).second < FoeKind.BUTTON.armour)
        assertTrue(left(Kind.POPPER).first < FoeKind.BUTTON.hp); assertEquals(FoeKind.BUTTON.armour, left(Kind.POPPER).second, 0f)
    }

    @Test fun `a Spring hops over a Slab but not over a Castle`() {
        fun gotTo(k: Kind): Float { val r = run(); r.put(k, 2, 4); val f = r.spawn(FoeKind.SPRING, 2, 5.5f)!!; r.wait(7f); return f.x }
        assertTrue(gotTo(Kind.SLAB) < 3.6f); assertTrue(gotTo(Kind.CASTLE) > 4f)
    }

    @Test fun `Flutters ignore walls, and goo and Puffs hold the others up`() {
        val r = run(); r.put(Kind.CASTLE, 0, 4); val fly = r.spawn(FoeKind.FLUTTER, 0, 5f)!!; r.wait(6f); assertTrue(fly.x < 4f)
        fun walked(k: Kind?): Float { val q = run(); if (k != null) q.put(k, 1, 2); val f = q.spawn(FoeKind.BRICK, 1, 5f)!!; q.wait(5f); return 5f - f.x }
        assertTrue(walked(Kind.GLOOP) < walked(null) * 0.7f); assertTrue(walked(Kind.PUFF) < walked(null) * 0.7f)
    }

    @Test fun `a Marble waits, then bowls over a whole row`() {
        val r = run(); r.put(Kind.MARBLE, 3, 1); r.wait(2f); assertNotNull(r.at(3, 1))
        val row = listOf(3.2f, 4.2f, 5.2f).map { r.spawn(FoeKind.CRUMB, 3, it)!! }; val other = r.spawn(FoeKind.CRUMB, 2, 4f)!!
        r.wait(2f); assertNull(r.at(3, 1)); assertTrue(row.none { it.live }); assertTrue(other.live)
    }

    @Test fun `a Lantern and a hot tile hurry clay, and a Cuddle mends it`() {
        val r = run(16); val p = r.put(Kind.FLICK, 0, 6); val plain = r.pace(p); r.put(Kind.LANTERN, 1, 6); assertTrue(r.pace(p) > plain); r.hot[6] = true; assertTrue(r.pace(p) > plain * 2)
        val q = r.put(Kind.SLAB, 3, 6); q.hp = 10f; r.put(Kind.CUDDLE, 3, 5); r.wait(5f); assertTrue(q.hp in 11f..13f)
    }

    @Test fun `mending never keeps up with nibbling, so no level can stick`() {
        val r = run(); r.put(Kind.SLAB, 2, 4).hp = 12f; r.put(Kind.CUDDLE, 2, 3); r.put(Kind.CUDDLE, 1, 3); r.put(Kind.CUDDLE, 3, 3)
        val f = r.spawn(FoeKind.CRUMB, 2, 4.6f)!!; r.wait(60f); assertTrue(f.x < 4f || !f.live || r.lost)
    }

    @Test fun `the wheel carries a quarter turn's worth of clay round`() {
        val r = run(33); val p = r.put(Kind.FLICK, WHEEL_ROW, WHEEL_COL); val still = r.put(Kind.SLAB, 0, 0)
        while (r.turning == 0f) r.step(); assertEquals(WHEEL_ROW to WHEEL_COL + 2, p.row to p.col); assertEquals(p, r.at(WHEEL_ROW, WHEEL_COL + 2)); assertNull(r.at(WHEEL_ROW, WHEEL_COL)); assertEquals(0, still.col)
        assertNull("nothing can be pressed on while it turns", r.would(Clay.RED, WHEEL_ROW, WHEEL_COL)); r.wait(2f); assertEquals(0f, p.turn, 0f)
    }

    @Test fun `the tide soaks the far tiles and then goes out`() {
        val r = run(9); val wet = r.put(Kind.FLICK, 0, 7); val dry = r.put(Kind.FLICK, 0, 2)
        while (!r.tide) r.step(); assertTrue(r.soaked(wet)); assertFalse(r.soaked(dry)); while (r.tide && !r.over) r.step(); assertFalse(r.soaked(wet))
    }

    @Test fun `a rolling pin saves each row once, and the next one through ends it`() {
        val r = run(); r.spawn(FoeKind.BRICK, 2, 0.2f); r.wait(9f); assertEquals(1, r.pinsUsed); assertEquals(2, r.pins[2]); assertFalse(r.over)
        r.spawn(FoeKind.SCUTTLE, 2, 0.2f); r.wait(5f); assertTrue(r.lost); assertEquals(0, r.stars)
    }

    @Test fun `spare pins come back once`() {
        val r = run(tool = Tool.PINS); r.spawn(FoeKind.SCUTTLE, 2, 0f); r.wait(5f); assertEquals(0, r.pins[2]); r.spawn(FoeKind.SCUTTLE, 2, 0f); r.wait(5f); assertEquals(2, r.pins[2])
    }

    @Test fun `the mallet has to be earned, and flattens what's under it`() {
        val r = run(); assertFalse(r.squash(2, 5f)); repeat(24) { r.spawn(FoeKind.CRUMB, 0, 8f)!!.hp = 0.1f; r.put(Kind.THUMPER, 0, 7); r.wait(1f) }
        assertEquals(1f, r.mallet, 0f); val near = r.spawn(FoeKind.THIMBLE, 2, 5.5f)!!; val far = r.spawn(FoeKind.THIMBLE, 2, 8.5f)!!
        assertTrue(r.squash(2, 5f)); assertFalse(near.health > 4f && near.live); assertTrue(far.live); assertEquals(0f, r.mallet, 0.2f)
    }

    @Test fun `the last boss's crust shrugs off pellets`() {
        val r = run(39); while (r.boss == null && !r.over) { r.step(); for (f in r.foes) f.live = false }
        val b = r.boss!!; while (b.x > 7.7f) r.step(); val crust = b.crust; r.put(Kind.TRIPLET, b.row, 1); r.wait(5f)
        assertEquals(b.full, b.hp, 0f); assertTrue(b.crust > crust - 6f)
    }

    @Test fun `nothing is made while it runs`() { // no garbage, so no stutter
        val r = Run(Level.LONG, 3); val b = Bot(r); while (r.wave < 12 && !r.over) b.step(); assertFalse(r.over)
        val threads = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean; val me = Thread.currentThread().threadId(); val deaf: (Event) -> Unit = { }
        repeat(600) { r.step(); r.eachEvent(deaf) }; val from = threads.getThreadAllocatedBytes(me); repeat(600) { r.step(); r.eachEvent(deaf) }; val made = threads.getThreadAllocatedBytes(me) - from
        assertTrue("$made bytes in ten seconds", made < 20_000)
    }
}
