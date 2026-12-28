package io.github.realmrlogan.skidderwink.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Every track can be built, and fits its table. */
class TracksTest {
    @Test fun `every track can be built`() {
        val wrong = Event.ALL.flatMap { e -> Track(e.plan).faults.map { "${e.index} ${e.plan.name}: $it" } }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun `every track is one smooth way round, on the table`() {
        for (e in Event.ALL) Track(e.plan).run {
            for (i in 0 until size) {
                val j = (i + 1) % size
                val d = kotlin.math.sqrt((x[i] - x[j]).let { it * it } + (y[i] - y[j]).let { it * it } + (z[i] - z[j]).let { it * it })
                assertTrue("${plan.name}: a step of $d at ${i * whole / size}", d in 0.1f..0.45f)
                val same = aheadX[i] * aheadX[j] + aheadY[i] * aheadY[j] + aheadZ[i] * aheadZ[j]
                assertTrue("${plan.name}: a kink at ${i * whole / size}, $same", same > 0.93f || !solid[i] || !solid[j])
                assertTrue(abs(x[i]) < 22f && abs(z[i]) < 14f && y[i] >= -0.01f)
            }
        }
    }

    @Test fun `nobody has a shorter way`() {
        for (e in Event.ALL) Track(e.plan).run {
            assertEquals(plan.name, 1, swaps.size % 2)
            assertEquals(plan.name, 0, if (plan.lanes == 2) 0 else plan.laps % 2) // each lane is driven as often as the one across from it
        }
    }

    @Test fun `every place brings something new`() {
        val brings = listOf(null, Thing.MILK, Thing.TRAIN, Thing.JUMP, Thing.LOOP, Thing.PAW)
        for (p in Place.entries) for (k in 0 until RACES) {
            val has = Track(p.races[k]).spots.map { it.thing }.toSet() - Thing.SWAP
            brings[p.ordinal]?.let { assertTrue("${p.races[k].name} has $has", it in has) }
            assertTrue(p.races[k].name, has.all { brings.indexOf(it) in 1..p.ordinal })
        }
        assertEquals(Event.ALL.size, Event.ALL.map { it.plan.name }.toSet().size)
    }
}
