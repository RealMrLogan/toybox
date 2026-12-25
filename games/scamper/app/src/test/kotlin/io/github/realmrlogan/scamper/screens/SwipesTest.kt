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
        assertNull(swipes.move(-60f, 0f))
        assertEquals(Swipe.LEFT, swipes.move(-90f, 0f))
    }

    @Test fun `the same finger can turn into another swipe`() {
        swipes.down(0f, 0f)
        assertEquals(Swipe.RIGHT, swipes.move(30f, 0f))
        assertEquals(Swipe.UP, swipes.move(32f, -25f))
        assertEquals(Swipe.DOWN, swipes.move(32f, 0f))
    }
}
