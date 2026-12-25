package io.github.realmrlogan.jawbreaker

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import io.github.realmrlogan.jawbreaker.garage.Career
import io.github.realmrlogan.jawbreaker.garage.Coat
import io.github.realmrlogan.jawbreaker.garage.ENDLESS
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.GarageActivity
import io.github.realmrlogan.jawbreaker.garage.MapActivity
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.garage.PrefsGarageStore
import io.github.realmrlogan.jawbreaker.garage.Ride
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.RunActivity
import io.github.realmrlogan.jawbreaker.run.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

/** Opens every screen with Android's own drawing code, to catch what the pure tests can't: crashes and blank paint. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private fun screenOf(a: Activity): View = a.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)

    private fun View.touch(action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis()
        dispatchTouchEvent(MotionEvent.obtain(now, now, action, x, y, 0))
    }

    /** Draws [view] and checks that nothing was left unpainted. The picture is kept in build/screens. */
    private fun picture(view: View, name: String): Bitmap {
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40)
            assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
        return b
    }

    @Test fun `the garage leads to the map`() {
        val garage = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        val view = screenOf(garage)
        picture(view, "garage")
        view.touch(MotionEvent.ACTION_DOWN, 100f, view.height - 80f)
        assertEquals(MapActivity::class.java.name, shadowOf(garage).nextStartedActivity.component!!.className)
    }

    @Test fun `exit closes the game`() {
        val garage = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        val view = screenOf(garage)
        view.touch(MotionEvent.ACTION_DOWN, view.width * 0.45f + 60f, 60f)
        assertTrue(garage.isFinishing)
    }

    @Test fun `the map opens the first track and not a locked one`() {
        val map = Robolectric.buildActivity(MapActivity::class.java).setup().get()
        val view = screenOf(map)
        picture(view, "map")
        view.touch(MotionEvent.ACTION_UP, view.width * 0.4f, view.height * 0.35f)
        assertEquals(null, shadowOf(map).nextStartedActivity)
        view.touch(MotionEvent.ACTION_UP, view.width * 0.14f, view.height * 0.35f)
        assertEquals(RunActivity::class.java.name, shadowOf(map).nextStartedActivity.component!!.className)
    }

    /** Exactly what version 1.7 wrote. If this fails, players lose their progress. */
    @Test fun `an update keeps the progress that 1_7 saved`() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("garage", Context.MODE_PRIVATE).edit().apply {
            putInt("bolts", 321); putInt("level_ENGINE", 10); putInt("level_JAW", 7); putInt("level_ARMOUR", 4); putInt("level_BOOST", 1)
            for (i in 0 until 32) putInt("stars_$i", 1 + i % 3)
            putInt("losses_31", 3); putString("ride", "SHUNTER"); putBoolean("muted", true)
        }.commit()
        val store = PrefsGarageStore(app); val garage = Garage(store); val career = Career(store, garage)
        assertEquals(321, garage.bolts)
        assertEquals(listOf(10, 7, 4, 1, 0, 0, 0, 0, 0, 0), Part.entries.map(garage::level))
        assertEquals((0 until 32).sumOf { 1 + it % 3 }, career.totalStars)
        assertEquals(Ride.SHUNTER, career.ride)
        assertTrue(store.muted)
        assertEquals(32, career.newestOpen) // straight on to the first new track
        assertTrue(career.endlessOpen)
        assertEquals(Gadget.MINES, career.gadget)
        val late = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        picture(screenOf(late), "garage-late")
    }

    /** What 1.13 added to the save. */
    @Test fun `an update keeps the progress that 1_13 saved`() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("garage", Context.MODE_PRIVATE).edit().apply {
            putInt("bolts", 5000); putInt("level_WELDER", 3); putInt("level_GADGET", 5)
            for (i in 0 until 48) { putInt("stars_$i", 3); putInt("gears_$i", 7) }
            putInt("farthest", 1234); putString("ride", "GOLIATH"); putString("coat", "GOLD"); putString("gadget", "SHIELD")
        }.commit()
        val store = PrefsGarageStore(app); val garage = Garage(store); val career = Career(store, garage)
        assertEquals(listOf(144, 144, 1234, 48), listOf(career.totalStars, career.totalGears, career.farthest, career.newestOpen))
        assertEquals(listOf(Ride.GOLIATH, Coat.GOLD, Gadget.SHIELD), listOf(career.ride, career.coat, career.gadget))
        assertEquals(3 to 5, garage.level(Part.WELDER) to garage.level(Part.GADGET))
        assertTrue(career.overdriveOpen)
        assertEquals(0, career.totalCrowns)
        val map = Robolectric.buildActivity(MapActivity::class.java).setup().get(); val view = screenOf(map)
        view.touch(MotionEvent.ACTION_UP, view.width * 0.2f, 70f) // overdrive, then the first plate of the newest world, which isn't finished
        picture(view, "map-overdrive")
        view.touch(MotionEvent.ACTION_UP, view.width * 0.14f, view.height * 0.35f)
        assertEquals(null, shadowOf(map).nextStartedActivity)
    }

    @Test fun `back pauses a run before it leaves`() {
        val run = Robolectric.buildActivity(RunActivity::class.java, RunActivity.intent(RuntimeEnvironment.getApplication(), 0)).setup()
        val view = screenOf(run.get())
        view.touch(MotionEvent.ACTION_DOWN, view.width - 90f, view.height - 90f)
        run.get().onBackPressed()
        assertEquals(false, run.get().isFinishing)
        run.get().onBackPressed()
        assertTrue(run.get().isFinishing)
    }

    @Test fun `every track drives pauses and closes`() {
        for (track in ENDLESS until Worlds.size) {
            val run = Robolectric.buildActivity(RunActivity::class.java, RunActivity.intent(RuntimeEnvironment.getApplication(), track)).setup()
            val view = screenOf(run.get())
            val start = picture(view, "track-${track + 1}-start")
            view.touch(MotionEvent.ACTION_DOWN, view.width - 90f, view.height - 90f) // gas
            repeat(240) {
                ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS)
                view.draw(Canvas(start)) // each frame asks for the next one
            }
            picture(view, "track-${track + 1}")
            run.pause()
            assertNotEquals(0, picture(view, "track-${track + 1}-paused").getPixel(view.width / 2, view.height / 2))
            run.resume().pause().stop().destroy()
        }
    }
}
