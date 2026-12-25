package io.github.realmrlogan.dangledusk.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageTest {
    private fun stage(script: String) = Stage(Level(0, script), live = true)
    private fun Stage.run(s: Float) = apply { repeat((s / STEP_S).toInt()) { step() } }
    private fun Stage.heard(): List<What> { val l = ArrayList<What>(); eachEvent { l += it.what }; return l }

    @Test fun `a snipped spark falls into the mouth below it`() {
        val s = stage("friend 8 2; spark 8 6; pin 8 8; fly 8 4"); s.run(1f); assertFalse(s.over); s.cut(0); s.run(2f)
        assertTrue(s.fed); assertEquals(1, s.flies); assertEquals(1, s.touches); assertEquals(listOf(What.SNIP, What.FLY, What.FED), s.heard())
    }
    @Test fun `one swipe is one touch, however much it cuts`() {
        val s = stage("friend 2 2; spark 8 4; pin 6 8; pin 10 8"); s.run(0.5f); assertTrue(s.swipe(3f, 6f, 13f, 6f, same = false)); assertEquals(1, s.touches); assertTrue(s.threads.all { it.cut }); assertFalse(s.swipe(3f, 6f, 13f, 6f, same = false)); s.run(3f); assertTrue(s.lost)
    }
    @Test fun `a thorn puts it out`() { val s = stage("friend 2 2; spark 8 6; pin 8 8; thorn 8 3 0.5"); s.cut(0); s.run(2f); assertTrue(s.lost); assertTrue(What.OUT in s.heard()) }
    @Test fun `a drum throws it up and a board doesn't`() {
        fun top(what: String): Float { val s = stage("friend 2 2; spark 8 6; pin 8 8; $what 8 1.5 4 0"); s.cut(0); var hit = false; var top = 0f; repeat(400) { s.step(); if (s.bodies[0].y < 2.2f) hit = true; if (hit) top = maxOf(top, s.bodies[0].y) }; return top }
        assertTrue(top("drum") > 4f); assertTrue(top("board") < 3f)
    }
    @Test fun `the lamp moves far shadows only`() { val s = stage("friend 2 2; spark 8 6; pin 8 8; board 5 3 2 0 3; pin 12 8"); s.slide(LAMP, 1f); s.run(1f); assertEquals(1f, s.lamp, 0.001f); assertEquals(8f, s.pinX(0), 0f); assertEquals(8f, s.pinX(1), 0.001f) }
    @Test fun `a spool ties the spark once`() { val s = stage("friend 2 2; spark 8 6; pin 8 8; spool 9.5 3.5 1.7"); s.cut(0); s.run(2f); assertFalse(s.over); assertTrue(s.tied(1)); s.cut(1); s.run(3f); assertTrue(s.lost) }
    @Test fun `a jellyfish carries it up until it pops`() { val s = stage("friend 2 2; spark 8 7; pin 8 8.6; jelly 8 3"); s.cut(0); s.run(1.2f); assertEquals(2, s.bodies[0].jelly + 1); s.tap(1); assertEquals(-1, s.bodies[0].jelly); s.run(3f); assertTrue(s.lost) }
    @Test fun `what goes in at one door comes out of the other`() { val s = stage("friend 2 2; spark 8 6; pin 8 8; door 8 1 90 3 7 0"); s.cut(0); s.run(1.2f); assertTrue(What.DOOR in s.heard()); assertTrue(s.bodies[0].x in 3f..9f); assertTrue(s.bodies[0].vx > 1f) }
    @Test fun `a reel winds while it's held`() { val s = stage("friend 2 2; spark 8 4; reel 8 8 1 0"); s.hold(0); s.run(0.5f); val y = s.bodies[0].y; assertTrue(y > 4.8f); s.letGo(0); s.run(0.5f); assertEquals(y, s.bodies[0].y, 0.4f); assertEquals(1, s.touches) }
    @Test fun `a sandbag that misses costs candle, and another one comes`() {
        val s = Stage(Level(11, "friend 14 2; boss MAGPIE 3 40; path 12 2 13 2; bag 2 8.5 2"), live = true); s.run(1f); val before = s.boss!!.candle; s.cut(0); s.run(1.5f); assertTrue(before - s.boss!!.candle > 4f); s.run(1.5f); assertTrue(s.tied(0)); assertTrue(What.MISS in s.heard())
    }
    @Test fun `it always goes the same way`() { val l = Level.ALL[40]; val a = Solver.play(l, l.how); val b = Solver.play(l, l.how); assertEquals(a.time, b.time, 0f); val c = Stage(l); repeat(50) { c.step() }; val d = c.copy(); repeat(200) { c.step(); d.step() }; assertEquals(c.bodies[0].y, d.bodies[0].y, 0f) }

    /** A frame has 16 ms, on a tablet perhaps ten times as slow as this. */
    @Test fun `the rules take hardly any time`() {
        val all = Level.ALL.map { Stage(it, live = true) }; repeat(3) { for (s in all) s.run(1f) }
        var worst = 0f; for (l in Level.ALL) { val s = Stage(l, live = true); val t = System.nanoTime(); s.run(4f); val each = (System.nanoTime() - t) / 4f / 60 / 1e6f; worst = maxOf(worst, each) }
        println("rules: $worst ms a frame at worst"); assertTrue("$worst ms", worst < 1f)
    }
}
