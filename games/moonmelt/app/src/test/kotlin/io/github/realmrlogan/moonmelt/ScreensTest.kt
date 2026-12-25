package io.github.realmrlogan.moonmelt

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
import io.github.realmrlogan.moonmelt.play.Night
import io.github.realmrlogan.moonmelt.play.Place
import io.github.realmrlogan.moonmelt.play.Run
import io.github.realmrlogan.moonmelt.play.choose
import io.github.realmrlogan.moonmelt.screens.BreathButton
import io.github.realmrlogan.moonmelt.screens.NightCard
import io.github.realmrlogan.moonmelt.screens.PlayActivity
import io.github.realmrlogan.moonmelt.screens.PlayView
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
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("stars$i", s); for (g in 0..9) putInt("met$g", 300 / (g + 1)); apply() }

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

    /** Plays by touch until [until], or the night ends. */
    private fun play(drops: Int, until: (Run) -> Boolean = { false }) {
        repeat(drops) {
            val r = game.run ?: return
            if (r.over || until(r)) return
            val u = minOf(game.height / 16.2f, game.width / 11f)
            touch(MotionEvent.ACTION_DOWN, game.width / 2f, game.height / 2f); frames(1)
            touch(MotionEvent.ACTION_UP, game.width / 2f + choose(r) * u * 0.96f, game.height / 2f)
            repeat(50) { frames(1); if (r.over || until(r)) return }
        }
    }

    /** The end card waits for the picture of a full jar. */
    private fun win() { val r = game.run!!; play(400); assertTrue("lost ${r.night.title}", r.won); frames(170); settle() }

    @Test fun `every piece of music is there`() {
        val there = RuntimeEnvironment.getApplication().assets.list("music")!!.toSet()
        assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg", there)
    }

    @Test fun `from the first screen through a night to the next`() {
        controller; settle(); frames(20); picture("title")
        press("Play"); picture("goal"); frames(170); picture("first")
        play(3); picture("early")
        win(); frames(100); picture("end")
        press("Next"); frames(60); assertEquals(1, game.run!!.night.index)
        press("Pause"); picture("paused")
        val t = game.run!!.time; frames(60); assertEquals(t, game.run!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `every place`() {
        save(*(0 until 29).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray())
        controller; settle()
        for ((i, n) in listOf(5, 11, 17, 23, 29).withIndex()) {
            press("All nights"); press("Night ${n + 1},"); frames(150); play(40) { it.drops > (if (n == 5) 30 else 21) && it.pile.pieces.any { p -> p.live && p.hot > 1.2f && p.chain > 1 } }; frames(4); picture("place-${i + 1}")
            if (!game.run!!.over) press("Pause") else { frames(170); settle() }; press("Home")
        }
    }

    @Test fun `the other cards`() {
        save(*(0 until 14).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray())
        controller; settle(); picture("title-later")
        press("All nights"); picture("nights"); press("Back")
        press("Animals"); picture("animals"); press("Back")
        press("Jars"); press("Amber"); picture("jars"); press("Back")
        press("All nights"); press("The Long Night"); play(32); picture("long")
        val r = game.run!!; assertTrue(r.breaths > 0)
        shown().first { it is BreathButton }.performClick(); assertTrue(r.pile.pieces.any { it.live && it.vy > 4f }); frames(14); picture("breath")
        while (!r.over) { r.aim(0f); r.drop(); r.step() }
        frames(130); settle(); picture("long-end"); assertEquals(r.score, saved.getInt("best", 0))
    }

    /** Leaving while a night is still loading must not start it later. */
    @Test fun `home wins over a night that is still loading`() {
        controller; settle()
        shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the run`() {
        controller; settle(); press("Play"); frames(150); play(2)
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
        save(*(0 until 20).map { it to 7 }.toTypedArray())
        controller; settle(); picture("$name-title")
        press("All nights"); picture("$name-nights"); press("Back")
        press("Animals"); picture("$name-animals"); press("Back")
        press("Jars"); picture("$name-jars"); press("Back")
        press("All nights"); press("Night 21,"); picture("$name-goal"); frames(160); play(12); picture("$name-lagoon"); press("Pause"); picture("$name-paused"); press("Home")
        press("All nights"); press("Night 8,"); frames(150); play(6); picture("$name-play")
        for (b in shown().filter { it is Button || it is BreathButton }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        win(); picture("$name-end")
        assertTrue(shown().none { it is NightCard })
    }
}
