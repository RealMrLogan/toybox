package io.github.realmrlogan.dabblewing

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
import io.github.realmrlogan.dabblewing.play.Bot
import io.github.realmrlogan.dabblewing.play.Place
import io.github.realmrlogan.dabblewing.play.Run
import io.github.realmrlogan.dabblewing.screens.HillCard
import io.github.realmrlogan.dabblewing.screens.PlayActivity
import io.github.realmrlogan.dabblewing.screens.PlayView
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

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { shown().first { it.isClickable && it.contentDescription?.startsWith(says) == true }.performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { repeat(14) { Thread.sleep(25); frames(1) } }
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("stars$i", s); for (g in 0..2) putInt("met$g", 90 / (g + 1)); apply() }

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

    /** A scripted player goes on until [until], or the run ends. It wins or loses like anyone else. */
    private fun play(most: Int, until: (Run) -> Boolean = { false }) {
        val r = game.run!!; val bot = Bot(r, 4)
        repeat(most) { if (r.over || until(r)) return; bot.step(); bot.step(); frames(1) }
    }

    /** The end card waits for the party. */
    private fun finish() { val r = game.run!!; play(20_000); assertTrue(r.over); frames(150); settle(); frames(80) }
    private fun hill(n: Int) { press("All hills"); press("Hill $n,") }

    @Test fun `every piece of music is there`() {
        val there = RuntimeEnvironment.getApplication().assets.list("music")!!.toSet()
        assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "boss.ogg", there)
    }

    @Test fun `from the first screen over a hill to the next`() {
        controller; settle(); frames(200); picture("title")
        press("Play"); frames(20); picture("first"); play(400); picture("early")
        press("Pause"); picture("paused")
        val t = game.run!!.time; frames(60); assertEquals(t, game.run!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Carry on"); play(20_000); frames(40); picture("home"); frames(120); settle(); frames(80); while (!game.run!!.won) { press("Again"); finish() }; picture("end")
        press("Next"); frames(60); assertEquals(1, game.run!!.level.index)
        press("Pause"); press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a finger anywhere curls Dab up, till it is lifted`() {
        controller; settle(); press("Play"); frames(10)
        val r = game.run!!
        touch(MotionEvent.ACTION_DOWN, 1200f, 500f); assertTrue(r.tucked); frames(30); assertTrue(r.tucked); touch(MotionEvent.ACTION_UP, 1180f, 505f); assertTrue(!r.tucked)
        touch(MotionEvent.ACTION_DOWN, 200f, 700f); press("Pause"); assertTrue("pausing lets go", !r.tucked)
        press("Carry on"); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertTrue(r.tucked); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SPACE)); assertTrue(!r.tucked)
    }

    @Test fun `every place by day`() = places(listOf(5, 15, 25, 33, 42, 53), "day")
    @Test fun `and by moonlight`() = places(listOf(8, 14, 22, 31, 40, 50), "moon")

    private fun places(hills: List<Int>, name: String) {
        save(*(0 until 54).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray()); if (name == "moon") saved.edit().run { for (i in 0..53) putInt("moonstars$i", 7); apply() }
        controller; settle()
        for ((i, n) in hills.withIndex()) {
            press("All hills"); press(if (name == "moon") "Hill $n by moonlight," else "Hill $n,"); play(2600) { it.x > 200f + 40 * i && (it.swoops > 1 || it.time > 25f) && it.sinceLand in 0.45f..0.7f && !it.onGround }; frames(1); picture("$name-${i + 1}")
            if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    /** Nobody touches anything, so the rain catches up. */
    @Test fun `the rain`() {
        save(*(0 until 53).map { it to 7 }.toTypedArray()); controller; settle(); hill(30)
        val r = game.run!!; repeat(6000) { if (!r.over && r.x - r.rain > 6f) frames(1) }; picture("rain"); repeat(6000) { if (!r.over) frames(1) }; frames(20); picture("rain-lost"); frames(150); settle(); picture("lost")
    }

    @Test fun `every boss`() {
        save(*(0 until 54).map { it to 7 }.toTypedArray()); for (i in 0..53) saved.edit().putInt("tries$i", 8).apply()
        controller; settle()
        for (i in 0..5) {
            hill(i * 9 + 9); play(9000) { it.time > 6f && it.boss!!.x - it.x in 7f..15f && !it.boss!!.safe && it.swoops > 0 && it.sinceLand > 0.4f }; picture("boss-${i + 1}")
            if (i == 0) { finish(); picture("boss-end") } else if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    @Test fun `the other cards`() {
        save(*(0 until 14).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray())
        controller; settle(); frames(300); picture("title-later")
        press("All hills"); picture("hills"); press("Back")
        press("The Smudges"); picture("smudges"); press("Back")
        press("Coats"); press("Plum"); picture("coats"); press("Back")
        press("All hills"); press("The Long Way"); play(1500); picture("endless")
        val r = game.run!!; while (!r.over) r.step() // so much happens in one frame that some of it is never told
        frames(170); settle(); picture("endless-end"); assertEquals(r.far.toInt(), saved.getInt("best", 0))
    }

    /** Leaving while a hill is still loading must not start it later. */
    @Test fun `home wins over a hill that is still loading`() {
        controller; settle()
        shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the run`() {
        controller; settle(); press("Play"); play(100)
        val r = game.run
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertNotNull(r); assertSame(r, game.run); assertTrue(game.height > game.width); picture("turned")
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        save(*(0 until 54).map { it to 7 }.toTypedArray())
        controller; settle(); frames(200); picture("$name-title")
        press("All hills"); picture("$name-hills"); press("Back")
        press("The Smudges"); picture("$name-smudges"); press("Back")
        press("Coats"); picture("$name-coats"); press("Back")
        hill(16); play(900); picture("$name-play"); press("Pause"); picture("$name-paused")
        for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        press("Home"); hill(9); play(6000) { it.time > 6f && it.boss!!.tired && it.boss!!.x - it.x < 16f }; picture("$name-boss"); finish(); picture("$name-end")
        assertTrue(shown().none { it is HillCard })
    }
}
