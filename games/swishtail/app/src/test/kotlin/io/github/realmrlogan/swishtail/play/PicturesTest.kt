package io.github.realmrlogan.swishtail.play

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class PicturesTest {
    private val widths = listOf(6.7f, 8f, 11f) // half of a 4:3 tablet, a 16:10 tablet and a long phone

    @Test fun `a careful player can win every seal in every picture`() {
        for (p in Picture.ALL) for (w in widths) {
            var seals = 0
            for (seed in 1..4) if (seals != 7) seals = seals or Hand(Run(p, w), 0.4f, careful = true, seed).play().seals
            assertEquals("${p.title}, half width $w", 7, seals)
        }
    }

    @Test fun `a careless player always gets on, with help`() {
        for (p in Picture.ALL) {
            val progress = Progress(MapStore())
            var tries = 0
            while (progress.seals(p) == 0 && tries < 5) { progress.finish(Hand(Run(p, 8f, progress.help(p)), 0.9f, careful = false, seed = tries + 1).play()); tries++ }
            assertTrue("${p.title} took $tries tries", progress.seals(p) != 0)
        }
    }

    @Test fun `pictures last about a minute, and always end`() {
        for (p in Picture.ALL) {
            val run = Run(p, 8f)
            var s = 0f
            while (!run.over && s < 200f) { run.step(DT); s += DT }
            println("${p.title}: ${s.toInt()} s untouched, ${p.throws.size} throws, worth ${p.worth}")
            assertTrue("${p.title} lasts $s s", s in 38f..80f)
        }
    }

    @Test fun `in the first two scrolls a blot never gets in front of fruit`() {
        for (p in Picture.ALL.take(PER_SCROLL * 2)) for (w in widths) {
            val run = Run(p, w)
            repeat(120 * 70) {
                run.step(DT)
                for (b in run.air) if (b.live && b.kind == Kind.BLOT) for (f in run.air) if (f.live && f.kind != Kind.BLOT && b.y in 0f..9f && f.y in 0f..9f)
                    assertTrue("${p.title} at ${run.time}", hypot(b.x - f.x, b.y - f.y) > 1.5f)
            }
        }
    }

    @Test fun `everything comes well into view`() {
        for (p in Picture.ALL) for (w in widths) {
            val run = Run(p, w)
            var seen = 0
            val seenNow = BooleanArray(run.air.size)
            repeat(120 * 70) {
                run.step(DT)
                run.air.forEachIndexed { i, f ->
                    if (!f.live) { if (seenNow[i]) seen++; seenNow[i] = false }
                    else if (f.y in 0.8f..9.2f && kotlin.math.abs(f.x) < w - 0.5f) seenNow[i] = true
                }
            }
            val spawned = p.throws.sumOf { (if (it.circled) 2 else 1).toInt() }
            assertTrue("${p.title}: $seen of $spawned", seen >= spawned - 2)
        }
    }
}

class MapStore : ProgressStore {
    val map = HashMap<String, Int>()
    override fun get(name: String) = map[name] ?: 0
    override fun set(name: String, value: Int) { map[name] = value }
}
