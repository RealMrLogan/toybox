package io.github.realmrlogan.fizzwhisker

import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.fizzwhisker.play.Bot
import io.github.realmrlogan.fizzwhisker.play.Kind
import io.github.realmrlogan.fizzwhisker.play.Place
import io.github.realmrlogan.fizzwhisker.play.Ride
import io.github.realmrlogan.fizzwhisker.play.Run
import io.github.realmrlogan.fizzwhisker.screens.PlayActivity
import io.github.realmrlogan.fizzwhisker.screens.PlayView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowMediaPlayer
import java.io.File
import java.time.Duration
import java.util.concurrent.TimeUnit

/** Plays the real screens with Android's own drawing code, to catch what the pure tests can't. Pictures go to build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val controller by lazy { Robolectric.buildActivity(PlayActivity::class.java).setup() }
    private val root by lazy { controller.get().findViewById<ViewGroup>(android.R.id.content) }
    private val game by lazy { all(root).filterIsInstance<PlayView>().first() }
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)
    private val run get() = game.run!!

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { shown().last { it.isClickable && it.contentDescription?.startsWith(says) == true }.performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { repeat(14) { Thread.sleep(25); frames(1) } }
    private fun save(vararg what: Pair<String, Int>) = saved.edit().run { for ((k, v) in what) putInt(k, v); apply() }
    /** Somebody who has been at it for a while. */
    private fun veteran() = save("seenStrip" to 1, "runs" to 60, "beaten" to 63, "caps" to 4321, "best" to 1234, "suits" to (0b0111 or (1 shl 11) or (1 shl 18)), "jets" to 0b11111, "gadgets" to 0b1111, "worn" to 0b11, "ride0" to 3, "ride2" to 2, "ride4" to 1, "issue" to 6, "mission0" to 1, "missionsDone" to 2)

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }

    private var down = 0L
    private fun touch(action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now
        MotionEvent.obtain(down, now, action, x, y, 0).let { game.dispatchTouchEvent(it); it.recycle() }
    }

    /** A scripted player goes on until [until], or the run ends. */
    private fun play(most: Int, until: (Run) -> Boolean = { false }) {
        val r = run; val bot = Bot(r, 4)
        repeat(most) { if (r.over || until(r)) return; bot.think(); frames(1) }
    }
    private fun from(p: Place) { press("Choose where"); press(p.title); press("Fly from") }
    private fun leave() { if (!run.over) press("Pause"); press("Home") }
    /** Nobody touches anything until it's over, and the card is there. */
    private fun giveUp() { val r = run; repeat(6000) { if (!r.over) { if (r.phase == Run.Phase.GASP) { touch(MotionEvent.ACTION_DOWN, 300f, 300f); touch(MotionEvent.ACTION_UP, 300f, 300f) }; frames(1) } }; assertTrue(r.over); frames(80); settle() }

    @Test fun `every piece of music is there`() {
        val there = RuntimeEnvironment.getApplication().assets.list("music")!!.toSet()
        assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "boss.ogg", there)
    }

    @Test fun `from the first screen through a run and back`() {
        controller; settle(); frames(160); picture("title")
        press("Fly from"); picture("strip"); press("Go!"); frames(30); picture("first"); play(500); picture("early")
        press("Pause"); picture("paused")
        val t = run.time; frames(60); assertEquals(t, run.time, 0f)
        press("Carry on"); frames(30); assertTrue(run.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Carry on"); giveUp(); picture("end"); assertEquals(1, saved.getInt("runs", 0)); assertEquals(run.metres, saved.getInt("best", 0))
        press("Again"); frames(60); assertTrue(!run.over && run.time > 0.5f); press("Pause"); press("Home"); assertNull(game.run); assertEquals("leaving a run keeps it", 2, saved.getInt("runs", 0))
        press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a finger anywhere flies, till it is lifted`() {
        save("seenStrip" to 1); controller; settle(); press("Fly from"); frames(10); val r = run
        touch(MotionEvent.ACTION_DOWN, 1200f, 500f); assertTrue(r.held); val y = r.body.y; frames(20); assertTrue(r.held && r.body.y > y + 0.5f); touch(MotionEvent.ACTION_UP, 1180f, 505f); assertTrue(!r.held)
        touch(MotionEvent.ACTION_DOWN, 200f, 700f); press("Pause"); assertTrue("pausing lets go", !r.held)
        press("Carry on"); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertTrue(r.held); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SPACE)); assertTrue(!r.held)
    }

    /** All six places, each a good way in, and who waits at the end. */
    @Test fun `the first three places and bosses`() = places(Place.entries.take(3))
    @Test fun `the last three places and bosses`() = places(Place.entries.drop(3))
    private fun places(some: List<Place>) {
        veteran(); controller; settle()
        for (p in some) {
            from(p); val n = p.ordinal + 1
            while (true) { play(3000) { it.boss == null && it.x > 120 && (0 until it.count).count { i -> it.things[i].hurts && it.things[i].x - it.x in 0f..11f } >= 3 }; if (!run.over) break; giveUp(); press("Again") }
            picture("place-$n")
            while (true) { play(9000) { it.boss != null && it.boss!!.time > 1f }; if (!run.over) break; giveUp(); press("Again") }
            picture("splash-$n"); play(2000) { it.boss!!.hits > 0 && it.boss!!.sinceHit in 0.05f..0.3f || it.boss!!.time > 14f }; picture("boss-$n"); play(500) { b -> (0 until b.count).any { b.things[it].kind >= Kind.CORK && b.things[it].hurts } && b.boss!!.sinceHit > 1f }; frames(30); picture("trick-$n")
            leave()
        }
    }

    @Test fun `every ride, and all the other gifts`() {
        veteran(); controller; settle(); press("Fly from"); frames(20)
        for (r in Ride.entries) { run.body.mount(r); run.put(Kind.BUBBLE, run.x + 1f, run.body.y); play(90); picture("ride-${r.name.lowercase()}") }
        run.body.mount(null); run.put(Kind.MAGNET, run.x + 1f, run.body.y); play(20); run.put(Kind.MINT, run.x + 1f, run.body.y); play(50); picture("fizz-time")
        repeat(3) { run.put(Kind.SHAKEN, run.x + 1f + it, run.body.y) }; play(60)
        val r = run; repeat(5000) { if (r.phase != Run.Phase.GASP) frames(1) }; frames(40); picture("gasp"); giveUp(); picture("end-later")
    }

    @Test fun `on to the next place`() {
        veteran(); controller; settle(); press("Fly from"); val r = run
        while (r.place == Place.WORKS && !r.over) { play(4000) { it.boss != null || it.place != Place.WORKS }; val b = r.boss; if (b != null) { while (!b.beaten && !r.over) { b.hit(); frames(8) }; picture("boss-gone") ; play(400) { it.place != Place.WORKS } } }
        assertEquals(Place.KITCHEN, r.place); frames(46); picture("wipe"); frames(60); picture("next-place")
    }

    @Test fun `the other cards`() {
        veteran(); controller; settle(); frames(200); picture("title-later")
        press("Suits and"); picture("suits"); press("Midnight"); press("Drinks"); picture("drinks"); press("Lime"); press("Back"); assertEquals(1, saved.getInt("suit", 0)); assertEquals(2, saved.getInt("jet", 0)); frames(60); picture("title-dressed")
        press("Rides"); picture("rides"); press("Pedal Copter"); assertEquals("the third step", 3, saved.getInt("ride2", 0)); picture("won"); press("Wear it"); assertEquals(3, saved.getInt("suit", 0)); press("Back")
        press("Gadgets"); picture("gadgets"); press("Cap Magnet"); press("Lucky"); assertEquals(0b1010, saved.getInt("worn", 0)); press("Back")
        press("Missions"); picture("missions"); press("Back"); press("Choose where"); picture("places"); press("Back")
        press("The run of the day"); picture("daily"); press("Fly today's"); assertNotNull(run.twist); play(200); picture("daily-run"); while (!run.over) run.step(); frames(80); settle(); picture("daily-end")
    }

    /** Leaving while a place is still loading must not start it later. */
    @Test fun `home wins over a run that is still loading`() {
        veteran(); controller; settle()
        shown().first { it is Button && it.text == "Fly!" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Fly!" })
    }

    @Test fun `turning the screen keeps the run`() {
        veteran(); controller; settle(); press("Fly from"); play(100)
        val r = run
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertSame(r, game.run); assertTrue(game.height > game.width); picture("turned")
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        veteran(); controller; settle(); frames(200); picture("$name-title"); big(least)
        for ((says, short) in listOf("Suits and" to "suits", "Rides" to "rides", "Gadgets" to "gadgets", "Missions" to "missions", "Choose where" to "places", "The run of the day" to "daily")) { press(says); picture("$name-$short"); big(least); press("Back") }
        press("Fly from"); play(900) { it.x > 90 && !it.over }; picture("$name-play"); press("Pause"); picture("$name-paused"); big(least)
        press("Carry on"); play(9000) { it.boss != null && it.boss!!.time > 1.2f }; if (run.boss != null) { picture("$name-splash"); play(1500) { it.boss!!.time > 6f }; picture("$name-boss") }; giveUp(); picture("$name-end"); big(least)
    }
    private fun big(least: Int) { for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least) }
}
