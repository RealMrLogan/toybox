package io.github.realmrlogan.jawbreaker.run

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbsTest {
    private val thumbs = Thumbs()

    @Test fun `a thumb that slips off its pedal still holds it`() {
        thumbs.down(0, Button.GAS)
        thumbs.move(0, null)
        assertTrue(thumbs.holds(Button.GAS))
        thumbs.up(0)
        assertFalse(thumbs.holds(Button.GAS))
    }

    @Test fun `a thumb can slide from one pedal to the next`() {
        thumbs.down(0, Button.GAS)
        thumbs.move(0, Button.BOOST)
        assertTrue(thumbs.holds(Button.BOOST))
        assertFalse(thumbs.holds(Button.GAS))
    }

    @Test fun `a finger that started somewhere else presses nothing by sliding`() {
        thumbs.down(0, Button.PAUSE)
        thumbs.move(0, Button.GAS)
        assertFalse(thumbs.holds(Button.GAS))
    }

    @Test fun `each finger holds its own pedal`() {
        thumbs.down(0, Button.BRAKE)
        thumbs.down(1, Button.BOOST)
        thumbs.up(0)
        assertFalse(thumbs.holds(Button.BRAKE))
        assertTrue(thumbs.holds(Button.BOOST))
    }
}
