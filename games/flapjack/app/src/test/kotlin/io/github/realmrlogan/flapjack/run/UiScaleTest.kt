package io.github.realmrlogan.flapjack.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// density 2: screen px = 2 × dp
class UiScaleTest {
    private fun card(wDp: Float, hDp: Float) = uiScale(wDp * 2, hDp * 2, 540f, 445f, 0.9f * 2)

    @Test fun tabletLandscapeMatchesDesign() = assertEquals(2f, card(1280f, 800f), 1e-4f)
    @Test fun phoneLandscapeUsesFloor() = assertEquals(1.8f, card(914f, 411f), 1e-4f)
    @Test fun phonePortraitFitsWidth() = assertTrue(500 * card(411f, 914f) < 411f * 2)
    @Test fun tabletPortraitFitsWidth() = assertTrue(500 * card(800f, 1280f) < 800f * 2)
    @Test fun cardFitsShortScreens() = assertTrue(427 * card(914f, 300f) < 300f * 2)
}

// Phone at 420 dpi (density 2.625), screens in px.
class FitCardTest {
    private val d = 2.625f
    private fun fit(wDp: Float, hDp: Float) = fitCard(wDp * d, hDp * d, 0.9f * d)

    @Test fun tabletLandscapeSideBySide() = fit(1280f, 800f).let { assertFalse(it.stacked); assertEquals(uiScale(1280 * d, 800 * d, 540f, 445f, 0.9f * d), it.scale, 0f) }
    @Test fun tabletPortraitSideBySide() = assertFalse(fit(800f, 1280f).stacked)
    @Test fun phoneLandscapeSideBySide() = assertFalse(fit(914f, 411f).stacked)
    @Test fun shortLandscapeStaysSideBySide() = assertFalse(fit(914f, 300f).stacked)

    @Test fun phonePortraitStacksReadably() = fit(411f, 914f).let {
        assertTrue(it.stacked)
        val k = it.scale / d // dp per design px
        assertTrue(20 * k >= 16f)  // labels
        assertTrue(56 * k >= 40f)  // values
        assertTrue(28 * k >= 24f)  // "Tap anywhere to fly again"
        assertTrue(420 * k + 2 * 16 <= 411f) // card + margins
        assertTrue(637 * k <= 914f)          // card + shadow
    }
}
