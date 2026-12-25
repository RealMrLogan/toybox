package io.github.realmrlogan.leapleaf

import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.leapleaf.play.Bot
import io.github.realmrlogan.leapleaf.play.Boss
import io.github.realmrlogan.leapleaf.play.Chapter
import io.github.realmrlogan.leapleaf.play.Run
import io.github.realmrlogan.leapleaf.play.Side
import io.github.realmrlogan.leapleaf.screens.PageCard
import io.github.realmrlogan.leapleaf.screens.PlayActivity
import io.github.realmrlogan.leapleaf.screens.PlayView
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
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("stars$i", s); for (g in 0..3) putInt("met$g", 90 / (g + 1)); apply() }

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

    /** A scripted player climbs until [until], or the climb ends. It wins or loses like anyone else. */
    private fun play(most: Int, until: (Run) -> Boolean = { false }) {
        val r = game.run!!; val bot = Bot(r, 4)
        repeat(most) { if (r.over || until(r)) return; bot.step(); bot.step(); frames(1) }
    }

    /** The end card waits for the party. */
    private fun finish() { val r = game.run!!; play(20_000); assertTrue(r.over); frames(130); settle(); frames(80) }

    @Test fun `every piece of music is there`() {
        val there = RuntimeEnvironment.getApplication().assets.list("music")!!.toSet()
        assertEquals(Chapter.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "boss.ogg", there)
    }

    @Test fun `from the first screen up a page to the next`() {
        controller; settle(); frames(20); picture("title"); frames(75); picture("title-jump")
        press("Play"); frames(20); picture("first"); play(400); picture("early")
        press("Pause"); picture("paused")
        val t = game.run!!.time; frames(60); assertEquals(t, game.run!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Carry on"); finish(); while (!game.run!!.won) { press("Again"); finish() }; picture("end")
        press("Next"); frames(60); assertEquals(1, game.run!!.page.index)
        press("Pause"); press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a finger steers, a tap turns the page, and so does a second finger`() {
        controller; settle(); press("Play"); frames(10)
        val r = game.run!!; val x = r.x
        touch(MotionEvent.ACTION_DOWN, 600f, 500f); frames(2); touch(MotionEvent.ACTION_MOVE, 680f, 505f); frames(12); touch(MotionEvent.ACTION_UP, 680f, 505f); frames(1)
        assertEquals(x + 80 / (800 / 14f) * 1.35f, r.x, 0.3f); assertEquals(Side.DAY, r.side)
        frames(20); touch(MotionEvent.ACTION_DOWN, 300f, 500f); frames(3); touch(MotionEvent.ACTION_UP, 303f, 500f); assertEquals(Side.NIGHT, r.side)
        frames(20); touch(MotionEvent.ACTION_DOWN, 1110f, 700f); assertEquals("the corner turns it at once", Side.DAY, r.side); touch(MotionEvent.ACTION_UP, 1110f, 700f); assertEquals(Side.DAY, r.side)
        frames(8); picture("turning")
    }

    @Test fun `every chapter`() {
        save(*(0 until 59).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray())
        controller; settle()
        for ((i, n) in listOf(4, 14, 27, 35, 42, 57).withIndex()) {
            press("All pages"); press("Page ${n + 1},"); play(1500) { it.time > 9f && it.high > 40f && it.sinceFlip > 0.4f && it.side == (if (i % 2 == 0) Side.NIGHT else Side.DAY) && it.foeTo - it.foeFrom > 0 }; frames(1); picture("chapter-${i + 1}")
            if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    /** Nobody steers, so what's rising catches up. */
    @Test fun `what comes from below, and the wind`() {
        save(*(0 until 59).map { it to 7 }.toTypedArray()); controller; settle()
        for (n in listOf(15, 28, 38, 43, 60)) {
            press("All pages"); press("Page $n,"); val r = game.run!!
            repeat(1500) { if (!r.over && r.danger < r.camera + 1.2f) frames(1) }; picture("below-$n"); press("Pause"); press("Home")
        }
        press("All pages"); press("Page 22,"); play(3000) { it.wind != 0f }; frames(3); picture("wind"); press("Pause"); press("Home")
        frames(170); picture("title-night")
    }

    @Test fun `every boss`() {
        save(*(0 until 60).map { it to 7 }.toTypedArray()); for (i in 0..59) saved.edit().putInt("tries$i", 8).apply()
        controller; settle()
        for (i in 0..5) {
            press("All pages"); press("Page ${i * 10 + 10},"); play(9000) { it.boss?.mood == Boss.Mood.WARNS && it.boss!!.time > 0.4f }; picture("boss-${i + 1}")
            if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    @Test fun `the other cards`() {
        save(*(0 until 14).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray())
        controller; settle(); picture("title-later")
        press("All pages"); picture("pages"); press("Back")
        press("The Drawer Gang"); picture("gang"); press("Back")
        press("Papers"); press("Gingham"); picture("papers"); press("Back")
        press("All pages"); press("The Endless Scroll"); play(900); picture("endless")
        val r = game.run!!; while (!r.over) { r.aim(3f); r.flip(); r.step() } // so much happens in one frame that some of it is never told
        frames(130); settle(); picture("endless-end"); assertEquals(r.high.toInt(), saved.getInt("best", 0))
    }

    /** Leaving while a page is still loading must not start it later. */
    @Test fun `home wins over a page that is still loading`() {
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
        save(*(0 until 60).map { it to 7 }.toTypedArray())
        controller; settle(); picture("$name-title")
        press("All pages"); picture("$name-pages"); press("Back")
        press("The Drawer Gang"); picture("$name-gang"); press("Back")
        press("Papers"); picture("$name-papers"); press("Back")
        press("All pages"); press("Page 15,"); play(420); picture("$name-play"); press("Pause"); picture("$name-paused")
        for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        press("Home"); press("All pages"); press("Page 10,"); play(6000) { it.boss?.mood == Boss.Mood.RESTS }; picture("$name-boss"); finish(); picture("$name-end")
        assertTrue(shown().none { it is PageCard })
    }
}
