package io.github.realmrlogan.scamper.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The fairness rules, checked on every trail and on a few long Wild Runs. */
class CourseTest {
    private val trails = Trail.ALL.map { it.title to Course(Route(it), it.seed) }
    private val wild = (0 until 20).map { "Wild $it" to Course(Route(null), it).apply { reach(6000f) } }
    private val all = trails + wild

    @Test fun `every row can be passed from anywhere the last one leaves you`() {
        for ((name, course) in all) {
            var here = setOf(1)
            for (row in course.rows) {
                val passable = (0 until LANES).filter { row.cells[it] !in Course.BLOCKED }
                for (from in here) assertTrue("$name at ${row.at}: stuck in lane $from before ${row.cells}", passable.any { Course.canReach(from, it, row.cells) })
                here = passable.filter { to -> here.any { Course.canReach(it, to, row.cells) } }.toSet()
            }
        }
    }

    @Test fun `there is always time for the next move`() {
        for ((name, course) in all) for ((a, b) in course.rows.zipWithNext()) {
            val seconds = (b.at - a.at) / course.route.speed(a.at)
            val least = course.route.trail?.zone?.minGap ?: Zone.ISLES.minGap
            assertTrue("$name at ${a.at}: $seconds s", seconds >= least - 0.001f)
        }
    }

    @Test fun `coins never lead into anything`() {
        for ((name, course) in all) for (c in course.coins) {
            for (o in course.obstacles) if ((o.wide || o.lane == c.lane) && kotlin.math.abs(o.at - c.at) < 1.2f) {
                assertTrue("$name at ${c.at}: coin inside ${o.kind}", c.y > if (o.kind == Kind.LOW) 1.2f else 3.6f)
            }
            if (c.y < 1f) assertNotNull("$name at ${c.at}: coin over a gap", course.height(c.lane, c.at))
        }
    }

    @Test fun `a boulder has a clear lane to roll down`() {
        for ((name, course) in all) for (b in course.obstacles.filter { it.kind == Kind.BOULDER }) {
            val from = b.at + 0.5f
            val to = b.place(0f) + 1f
            assertTrue(name, course.obstacles.none { it !== b && (it.wide || it.lane == b.lane) && it.at in from..to })
            var d = b.at - 1f
            while (d < to) { assertEquals("$name at $d", Floor.PATH, course.tile(b.lane, d)); d += 1f }
        }
    }

    @Test fun `a penguin slides in from an empty lane, in good time`() {
        for ((name, course) in all) for (p in course.obstacles.filter { it.kind == Kind.PENGUIN }) {
            assertEquals(name, 1, kotlin.math.abs(p.from - p.lane))
            assertEquals(name, '.', course.rows.first { it.at == p.at }.cells[p.from])
            val settled = p.at - course.route.speed(p.at) // a second before they meet
            assertEquals("$name at ${p.at}", laneX(p.lane), p.x(settled), 0.01f)
        }
    }

    @Test fun `a bounce pad has path to stand on and room to land`() {
        for ((name, course) in all) for (pad in course.pads) {
            for (d in listOf(pad.at - 1f, pad.at + 1f, pad.at + 2 * BOUNCE_BEFORE)) assertEquals("$name at $d", Floor.PATH, course.tile(pad.lane, d))
        }
    }

    @Test fun `trails are varied`() {
        for ((name, course) in trails) {
            val rows = course.rows.map { minOf(it.cells, it.cells.reversed()) }
            assertTrue("$name: ${rows.toSet()}", rows.toSet().size >= 8)
            assertTrue("$name repeats itself", rows.zipWithNext().count { (a, b) -> a == b } <= 2)
        }
    }

    @Test fun `a trail is the same every time`() {
        for ((name, course) in trails) {
            val again = Course(Route(course.route.trail), course.route.trail!!.seed)
            assertEquals(name, course.rows.map { it.at to it.cells }, again.rows.map { it.at to it.cells })
        }
    }

    @Test fun `each trail has a fair number of coins, and takes about a minute`() {
        for ((name, course) in trails) {
            assertTrue("$name: ${course.coins.size} coins", course.coins.size in 50..160)
            val seconds = course.route.length / course.route.speed(0f)
            assertTrue("$name: $seconds s", seconds in 40f..70f)
        }
    }

    @Test fun `each zone uses its new idea`() {
        val signs = mapOf(Zone.RIVER to 'g', Zone.RUINS to '^', Zone.CANYON to 'b', Zone.PEAKS to 'p', Zone.ISLES to 's')
        for ((name, course) in trails) {
            val zone = course.route.trail!!.zone
            signs[zone]?.let { s -> assertTrue(name, course.rows.count { s in it.cells } >= 3) }
            for ((other, s) in signs) if (other > zone) assertTrue("$name has $s too early", course.rows.none { s in it.cells })
        }
    }
}
