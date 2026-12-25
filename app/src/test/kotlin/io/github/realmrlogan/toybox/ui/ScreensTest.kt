package io.github.realmrlogan.toybox.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import io.github.realmrlogan.toybox.Toybox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit

/** Opens the real screens on a device with games installed, and updates one. Pictures are kept in build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val app get() = RuntimeEnvironment.getApplication() as Toybox
    private val games = listOf("flapjack", "jawbreaker", "scamper", "sandyclaws")
    private val updating = "test.flapjack"

    @Before fun installGames() {
        File(app.filesDir, "catalog.json").writeText(games.joinToString(",", """{"format":1,"apps":[""", "]}") {
            """{"packageName":"test.$it","name":"${it.replaceFirstChar(Char::uppercase)}","versionCode":1,"size":10,
                "apk":"$it.apk","sha256":"${"0".repeat(64)}","added":"2026-01-01"}"""
        })
        games.forEach { name ->
            val main = ComponentName("test.$name", "test.$name.Main")
            shadowOf(app.packageManager).run {
                installPackage(PackageInfo().apply { packageName = "test.$name"; longVersionCode = 1 })
                addActivityIfNotPresent(main)
                addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    /** Lets the store's own threads finish, then whatever they posted to the screen. */
    private fun settle() = repeat(3) {
        app.store.io.submit {}.get(60, TimeUnit.SECONDS)
        ShadowLooper.idleMainLooper()
    }

    private fun Activity.find(description: String): View? {
        fun View.search(): View? = if (contentDescription == description) this
            else (this as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { g.getChildAt(it).search() } }
        return window.decorView.search()
    }

    private fun Activity.picture(name: String) {
        val view = window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `a game's icon is off while it updates and back on afterwards`() {
        val store = Robolectric.buildActivity(StoreActivity::class.java).setup().get()
        settle()
        val events = app.store.events
        assertTrue(store.find("Play Flapjack")!!.isEnabled)

        events.setProgress(updating, 0f)
        ShadowLooper.idleMainLooper() // without waiting for the shelf to reload
        assertNull(store.find("Play Flapjack"))
        assertFalse(store.find("Updating Flapjack")!!.isEnabled)
        settle()
        store.picture("updating-waiting")

        events.setProgress(updating, 0.42f)
        settle()
        store.picture("updating-42")
        shadowOf(store).clearNextStartedActivities()
        store.find("Updating Flapjack")!!.performClick()
        assertFalse(app.store.launch(updating))
        assertNull(shadowOf(app).nextStartedActivity)
        assertTrue(store.find("Play Scamper")!!.isEnabled)

        events.clearProgress(updating)
        ShadowLooper.idleMainLooper()
        store.find("Play Flapjack")!!.let { assertTrue(it.isEnabled); it.performClick() }
        assertEquals(updating, shadowOf(app).nextStartedActivity.component!!.packageName)
    }

    @Test fun `a game's page can't play it while it updates`() {
        val page = Robolectric.buildActivity(GameActivity::class.java, GameActivity.intent(app, updating)).setup().get()
        settle()
        assertNotNull(page.find("Play"))
        app.store.events.setProgress(updating, 0.42f)
        ShadowLooper.idleMainLooper()
        assertNull(page.find("Play"))
        assertFalse(page.find("Updating…")!!.isEnabled)
        page.picture("page-updating")
        app.store.events.clearProgress(updating)
        ShadowLooper.idleMainLooper()
        assertTrue(page.find("Play")!!.isEnabled)
    }
}
