package io.github.realmrlogan.gamekit

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExitTest {
    private val game = Robolectric.buildActivity(Activity::class.java).setup().get()

    @Test fun `opens Toybox and closes the game`() {
        val store = ComponentName(TOYBOX, "$TOYBOX.ui.StoreActivity")
        shadowOf(game.packageManager).run {
            addActivityIfNotPresent(store)
            addIntentFilterForActivity(store, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        game.exitToToybox()
        assertEquals(store, shadowOf(game).nextStartedActivity.component)
        assertTrue(game.isFinishing)
    }

    @Test fun `closes the game when Toybox isn't there`() {
        game.exitToToybox()
        assertNull(shadowOf(game).nextStartedActivity)
        assertTrue(game.isFinishing)
    }
}
