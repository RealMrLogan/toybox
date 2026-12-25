package io.github.realmrlogan.flapjack.menu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Head roughly as measured: 136 dp character, ~460 dp wide title.
class FitMenuTest {
    private val headW = 460f
    private val headH = 380f
    private fun fit(w: Float, h: Float) = fitMenu(w - 48f, h - minOf(96f, h * 0.12f), 88f, h > w, headW, headH)

    @Test fun tabletLandscapeIsDesignSize() = fit(1280f, 800f).let { assertEquals(1f, it.k); assertEquals(1f, it.buttonK); assertFalse(it.twoColumns) }
    @Test fun tabletPortraitIsDesignSize() = fit(800f, 1280f).let { assertEquals(1f, it.k); assertFalse(it.twoColumns) }

    @Test fun phonePortraitFitsWidth() = fit(411f, 914f).let {
        assertFalse(it.twoColumns)
        assertTrue(headW * it.k <= 411f - 48f)
        assertTrue(360f * it.buttonK <= 411f - 48f)
        assertTrue(60f * it.buttonK >= 56f - 1e-3f)
    }

    @Test fun phoneLandscapeGoesTwoColumns() = fit(914f, 411f).let {
        assertTrue(it.twoColumns)
        val h = 411f - 411f * 0.12f
        assertTrue(headH * it.k <= h)
        assertTrue(244f * it.buttonK <= h - 88f)
        assertTrue((headW + 40f) * it.k + 360f * it.buttonK <= 914f - 48f)
        assertTrue(60f * it.buttonK >= 56f - 1e-3f)
        assertTrue(it.k > 0.6f)
    }
}

class FitMenuTinyTest {
    @Test fun tinyWindowsNeverGoNegative() =
        fitMenu(300f, 100f, 88f, portrait = true, headW = 460f, headH = 380f).let { assertTrue(it.k > 0f && it.buttonK > 0f) }
}
