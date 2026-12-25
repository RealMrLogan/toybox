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
import io.github.realmrlogan.jawbreaker.garage.Challenge
import io.github.realmrlogan.jawbreaker.garage.Coat
import io.github.realmrlogan.jawbreaker.garage.ENDLESS
import io.github.realmrlogan.jawbreaker.garage.Garage
import io.github.realmrlogan.jawbreaker.garage.GarageActivity
import io.github.realmrlogan.jawbreaker.garage.Hat
import io.github.realmrlogan.jawbreaker.garage.MenuView
import io.github.realmrlogan.jawbreaker.garage.Part
import io.github.realmrlogan.jawbreaker.garage.PrefsGarageStore
import io.github.realmrlogan.jawbreaker.garage.Ride
import io.github.realmrlogan.jawbreaker.garage.ScrapRun
import io.github.realmrlogan.jawbreaker.menu.Menu
import io.github.realmrlogan.jawbreaker.menu.MenuHost
import io.github.realmrlogan.jawbreaker.menu.MenuState
import io.github.realmrlogan.jawbreaker.menu.Page
import io.github.realmrlogan.jawbreaker.menu.Tab
import io.github.realmrlogan.jawbreaker.run.Gadget
import io.github.realmrlogan.jawbreaker.run.RunActivity
import io.github.realmrlogan.jawbreaker.run.Worlds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    /** Touches what goes by [name] on the menu screen that was drawn last. */
    private fun MenuView.tap(name: String) { val (x, y) = menu!!.ui.find(name)!!; touch(MotionEvent.ACTION_DOWN, x, y) }

    /** Draws [view] and checks that nothing was left unpainted. The menus are kept in build/screens. */
    private fun picture(view: View, name: String): Bitmap {
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        if (!name.startsWith("track")) { // hundreds of those, and writing them takes longer than the test
            File("build/screens").mkdirs()
            File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40)
            assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
        return b
    }

    @Test fun `the garage leads to the map`() {
        val garage = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        val view = screenOf(garage) as MenuView
        picture(view, "garage")
        view.tap("Drive"); picture(view, "drive")
        view.tap("Map"); picture(view, "map")
        view.tap(Worlds.name(1)) // still locked
        assertEquals(null, shadowOf(garage).nextStartedActivity)
        view.tap(Worlds.name(0))
        assertEquals(RunActivity::class.java.name, shadowOf(garage).nextStartedActivity.component!!.className)
    }

    @Test fun `back goes up one screen and then out`() {
        val garage = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        val view = screenOf(garage) as MenuView
        picture(view, "garage"); view.tap("Drive"); picture(view, "drive"); view.tap("Map")
        garage.onBackPressed()
        assertEquals(Page.DRIVE, view.menu!!.state.page)
        assertEquals(false, garage.isFinishing)
        garage.onBackPressed()
        assertTrue(garage.isFinishing)
    }

    /** Every screen on a tablet, a phone and a small phone: painted all over, with nothing to touch that is off the screen or too small. */
    @Test fun `every menu screen fits every size`() {
        val app = RuntimeEnvironment.getApplication(); Robolectric.buildActivity(GarageActivity::class.java).setup() // loads the font
        val store = PrefsGarageStore(app); val garage = Garage(store); val career = Career(store, garage)
        val host = object : MenuHost {
            override fun drive(track: Int, overdrive: Boolean) {}
            override fun driveScrap() {}; override fun drive(challenge: Challenge) {}; override fun exit() {}
            override fun soundOn() = true
            override fun toggleSound() {}
            override fun clank() {}
        }
        for ((w, h) in listOf(1280 to 800, 800 to 360, 640 to 360)) for (page in Page.entries) {
            val menu = Menu(garage, career, w, h, MenuState(), host)
            menu.go(page)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            menu.draw(Canvas(b), 0.1f)
            for (x in 0 until w step 20) for (y in 0 until h step 20) assertEquals("$page has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
            for (name in menu.ui.names) { val (x, y) = menu.ui.find(name)!!; assertTrue("$page: $name at $x,$y on $w", x > 0 && x < w && y > 0 && y < h) }
            assertTrue("$page", menu.ui.names.containsAll(Tab.entries.map { it.title }))
        }
    }

    @Test fun `cosmetics can be tried on bought and worn`() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("garage", Context.MODE_PRIVATE).edit().putInt("bolts", 300).commit()
        val view = screenOf(Robolectric.buildActivity(GarageActivity::class.java).setup().get()) as MenuView
        picture(view, "garage"); view.tap("Style"); picture(view, "style"); view.tap("Hat"); picture(view, "hats")
        view.tap("Siren"); picture(view, "siren")
        val wardrobe = PrefsGarageStore(app).let { Career(it, Garage(it)).wardrobe }
        assertEquals(Hat.NONE, wardrobe.look.hat)
        view.tap("Buy"); picture(view, "siren-bought")
        assertEquals(Hat.SIREN, wardrobe.look.hat)
        assertEquals(50, PrefsGarageStore(app).bolts)
        view.tap("Traffic cone"); picture(view, "cone"); view.tap("Buy")
        assertEquals(Hat.SIREN, wardrobe.look.hat)
    }

    @Test fun `exit closes the game`() {
        val garage = Robolectric.buildActivity(GarageActivity::class.java).setup().get()
        val view = screenOf(garage) as MenuView
        picture(view, "garage")
        view.tap("Exit")
        assertTrue(garage.isFinishing)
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
        assertEquals(listOf(Ride.GOLIATH, Coat.GOLD, Gadget.SHIELD), listOf(career.ride, career.wardrobe.look.coat, career.gadget))
        assertEquals(3 to 5, garage.level(Part.WELDER) to garage.level(Part.GADGET))
        assertTrue(career.overdriveOpen)
        assertEquals(0, career.totalCrowns)
        assertTrue(garage.wasFull(Part.GADGET)) // and the cosmetic for a part that was full before there were any
        assertTrue(career.wardrobe.owns(Hat.DISH))
        val screen = Robolectric.buildActivity(GarageActivity::class.java).setup().get(); val view = screenOf(screen) as MenuView
        picture(view, "garage-1_13"); view.tap("Drive"); picture(view, "drive"); view.tap("Map"); picture(view, "map")
        view.tap("Overdrive"); picture(view, "map-overdrive")
        view.tap(Worlds.name(48)) // open, but not finished
        assertEquals(null, shadowOf(screen).nextStartedActivity)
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

    /** From the menu through a drive and back, as a player would. */
    @Test fun `a scrap run is saved at every step`() {
        val app = RuntimeEnvironment.getApplication()
        val screen = Robolectric.buildActivity(GarageActivity::class.java).setup(); val view = screenOf(screen.get()) as MenuView
        fun scrap() = PrefsGarageStore(app).let { Career(it, Garage(it)).scrap }
        picture(view, "garage"); view.tap("Drive"); picture(view, "drive"); view.tap("Scrap run go"); picture(view, "scrap"); view.tap("Start")
        picture(view, "scrap-part"); view.tap(scrap().run!!.offer[0].title); picture(view, "scrap-road"); view.tap("Road 1 go")
        assertEquals(ScrapRun.Stage.DRIVE, scrap().run!!.stage)
        screen.pause()
        val run = Robolectric.buildActivity(RunActivity::class.java, shadowOf(screen.get()).nextStartedActivity).setup()
        val road = screenOf(run.get()); picture(road, "scrap-drive")
        run.get().onBackPressed(); picture(road, "scrap-paused"); run.get().onBackPressed()
        assertTrue(run.get().isFinishing)
        screen.resume(); picture(view, "scrap-again")
        assertTrue("Drive on go" in view.menu!!.ui.names) // leaving isn't losing
        view.tap("Give up"); picture(view, "scrap-sure"); assertNotNull(scrap().run)
        view.tap("Give up"); assertNull(scrap().run)
        // Nothing to go on with: the road closes at once instead of crashing.
        assertTrue(Robolectric.buildActivity(RunActivity::class.java, RunActivity.scrap(app)).create().get().isFinishing)
    }

    @Test fun `today's run can be driven`() {
        val screen = Robolectric.buildActivity(GarageActivity::class.java).setup(); val view = screenOf(screen.get()) as MenuView
        picture(view, "garage"); view.tap("Drive"); picture(view, "drive"); view.tap("Today's run go")
        val run = Robolectric.buildActivity(RunActivity::class.java, shadowOf(screen.get()).nextStartedActivity).setup()
        picture(screenOf(run.get()), "today"); run.pause().stop().destroy()
    }

    /** What 1.27 wrote, with everything bought: the way on is a rebuild. */
    @Test fun `an update keeps the progress that 1_27 saved`() {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("garage", Context.MODE_PRIVATE).edit().apply {
            putInt("bolts", 777); for (p in Part.entries) { putInt("level_${p.name}", p.levels); putBoolean("full_${p.name}", true) }
            for (i in 0 until 70) { putInt("stars_$i", 3); putInt("gears_$i", 7) }
            putString("worn_HAT", "SIREN"); putBoolean("bought_HAT_SIREN", true); putString("coat", "GOLD")
        }.commit()
        val view = screenOf(Robolectric.buildActivity(GarageActivity::class.java).setup().get()) as MenuView
        picture(view, "garage"); view.tap("Parts"); picture(view, "parts"); view.tap("Rebuild"); picture(view, "rebuild")
        view.tap("Deep plate"); picture(view, "rebuild-pick"); view.tap("Rebuild"); picture(view, "rebuild-sure"); view.tap("Rebuild"); picture(view, "rebuilt")
        val store = PrefsGarageStore(app); val garage = Garage(store); val career = Career(store, garage)
        assertEquals(1, career.rebuild.rank); assertTrue(garage.levels().values.all { it == 0 })
        assertEquals(listOf(777, 210, 210), listOf(garage.bolts, career.totalStars, career.totalGears))
        assertEquals(Hat.SIREN, career.wardrobe.look.hat)
        assertTrue(career.wardrobe.owns(Hat.DISH))
    }
}
