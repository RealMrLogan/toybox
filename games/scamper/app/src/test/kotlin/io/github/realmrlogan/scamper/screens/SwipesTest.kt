package io.github.realmrlogan.scamper.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwipesTest {
    private val swipes = Swipes(20f)

    @Test fun `a swipe counts before the finger lifts, by its main direction`() {
        swipes.down(100f, 100f)
        assertNull(swipes.move(110f, 104f))
        assertEquals(Swipe.RIGHT, swipes.move(125f, 108f))
    }

    @Test fun `one long swipe is one move`() {
        swipes.down(0f, 0f)
        assertEquals(Swipe.LEFT, swipes.move(-25f, 0f))
        for (x in 26..600) assertNull(swipes.move(-x.toFloat(), x * 0.3f)) // right across the screen, drifting down
        swipes.down(0f, 0f)
        assertEquals("a new touch is a new swipe", Swipe.LEFT, swipes.move(-25f, 0f))
    }

    @Test fun `a turn back counts from the end of a long swipe`() {
        swipes.down(0f, 0f)
        assertEquals(Swipe.RIGHT, swipes.move(30f, 0f))
        assertNull(swipes.move(300f, 0f))
        assertNull(swipes.move(290f, 0f))
        assertEquals(Swipe.LEFT, swipes.move(275f, 0f))
    }

    @Test fun `the same finger can turn into another swipe`() {
        swipes.down(0f, 0f)
        assertEquals(Swipe.RIGHT, swipes.move(30f, 0f))
        assertEquals(Swipe.UP, swipes.move(32f, -25f))
        assertEquals(Swipe.DOWN, swipes.move(32f, 0f))
    }
}
