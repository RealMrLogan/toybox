package io.github.realmrlogan.flapjack.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// pipe x 100..150, gap 200..300, radius 10
class HitsTest {
    @Test fun insideGapIsSafe() = assertFalse(hits(125f, 250f, 10f, 100f, 50f, 200f, 300f))
    @Test fun hitsTopPipe() = assertTrue(hits(125f, 205f, 10f, 100f, 50f, 200f, 300f))
    @Test fun hitsBottomPipe() = assertTrue(hits(125f, 295f, 10f, 100f, 50f, 200f, 300f))
    @Test fun clearBeforePipe() = assertFalse(hits(80f, 100f, 10f, 100f, 50f, 200f, 300f))
    @Test fun grazesCorner() = assertTrue(hits(95f, 195f, 10f, 100f, 50f, 200f, 300f))
    @Test fun missesCornerDiagonally() = assertFalse(hits(92f, 208f, 10f, 100f, 50f, 200f, 300f))
}

class ContactTest {
    private val out = FloatArray(2)
    private fun at(cx: Float, cy: Float): List<Float> { contact(cx, cy, 100f, 50f, 200f, 300f, out); return out.toList() }

    @Test fun cornerOfTopPipe() = assertEquals(listOf(100f, 200f), at(95f, 205f))
    @Test fun underTopPipe() = assertEquals(listOf(125f, 200f), at(125f, 205f))
    @Test fun onTopOfBottomPipe() = assertEquals(listOf(125f, 300f), at(125f, 295f))
    @Test fun sideOfTopPipe() = assertEquals(listOf(100f, 150f), at(92f, 150f))
}

class OverlapsTest {
    @Test fun touching() = assertTrue(overlaps(0f, 0f, 10f, 15f, 0f, 6f))
    @Test fun apart() = assertFalse(overlaps(0f, 0f, 10f, 17f, 0f, 6f))
}
