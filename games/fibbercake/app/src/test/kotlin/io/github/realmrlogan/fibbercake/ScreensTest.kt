package io.github.realmrlogan.fibbercake

import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.fibbercake.play.Filling
import io.github.realmrlogan.fibbercake.play.Knife
import io.github.realmrlogan.fibbercake.screens.PlayActivity
import io.github.realmrlogan.fibbercake.screens.PlayView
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
    private val hand by lazy { Hand(game) }
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { (shown().firstOrNull { it.isClickable && it.contentDescription?.startsWith(says) == true } ?: error("no $says among ${shown().filter { it.isClickable }.map { it.contentDescription }}")).performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { repeat(18) { Thread.sleep(30); frames(1) } }
    private fun save(n: Int, stars: Int = 7) = saved.edit().run { for (i in 0 until n) putInt("stars$i", if (stars == 7 && i % 5 == 3) 3 else stars); apply() }
    private fun go(moves: Sequence<Unit>) { for (m in moves) frames(1) }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }
    private fun level(n: Int) { press("All cakes"); press("Level $n,") }
    private fun leave() { press("Pause"); press("Home") }
    private fun win() { go(hand.carve()); go(hand.feed()); assertTrue(game.stage!!.won); frames(230) }

    @Test fun `from the first cake to the next`() {
        controller; settle(); frames(60); picture("title"); frames(85); picture("title-cut")
        press("Play"); frames(40); picture("start")
        go(hand.cut(stay = true)); picture("aim"); game.letGo(); frames(20)
        go(hand.cut()); frames(5); picture("knife"); frames(25); picture("apart")
        go(hand.serve(0, stay = true)); picture("carry"); hand.guest(0).let { (x, y) -> hand.touch(MotionEvent.ACTION_UP, x, y) }; frames(45); picture("snug"); frames(35); picture("munch"); frames(60); picture("happy")
        frames(170); picture("end"); assertEquals(7, saved.getInt("stars0", 0))
        press("Next"); assertEquals(1, game.stage!!.level.index)
        go(hand.cut()); frames(30); press("Pause"); picture("paused")
        val t = game.stage!!.clock; frames(60); assertEquals(t, game.stage!!.clock, 0f)
        press("Carry on"); frames(30); assertTrue(game.stage!!.clock > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Home"); assertNull(game.stage); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `every table`() {
        save(71); controller; settle()
        fun look(n: Int, name: String) { level(n); frames(30); go(hand.carve()); picture(name); leave() }
        look(7, "cafe"); look(12, "cafe-big"); look(20, "toys"); look(30, "shed"); look(36, "shed-big"); look(44, "beach-shut"); look(56, "attic"); look(66, "camp"); look(68, "camp-pebbles"); look(72, "camp-big")
        for ((n, name) in listOf(5 to "cafe", 21 to "toys", 29 to "shed", 45 to "beach", 53 to "attic", 69 to "camp")) { level(n); frames(60); go(hand.spot(game.hunt!!.fibber)); frames(28); picture("hunt-$name"); frames(130); leave() }
    }

    @Test fun `spot the fibber`() {
        save(4); controller; settle(); press("Play"); frames(60); picture("hunt")
        val h = game.hunt!!; go(hand.spot((h.fibber + 1) % 3)); frames(6); assertEquals(1, h.wrong); picture("hunt-wrong"); frames(60)
        go(hand.find()); assertTrue(h.won); frames(60); picture("hunt-end"); assertEquals(3, saved.getInt("stars4", 0))
    }

    @Test fun `the other cards`() {
        save(40); controller; settle(); picture("title-later")
        press("All cakes"); picture("cakes"); settle(); picture("cakes"); press("Back")
        press("Pantry"); picture("pantry"); settle(); picture("pantry"); press("Red velvet"); assertEquals(Filling.entries.first { it.title == "Red velvet" }.ordinal, saved.getInt("filling", 0)); press("Pizza wheel"); assertEquals(Knife.PIZZA.ordinal, saved.getInt("knife", 0)); press("Back")
        press("The Late Rush"); val r = game.rush!!; frames(40); picture("rush")
        go(hand.carve()); go(hand.feed()); frames(130); settle(); assertEquals(1, r.served); picture("rush-2")
        var n = 0; while (!r.over && n++ < 9000) { frames(1); if (n % 200 == 0) Thread.sleep(20) }; frames(90); picture("rush-end"); assertEquals(1, saved.getInt("best", 0))
    }

    @Test fun `losing is kind`() {
        controller; settle(); press("Play"); val s = game.stage!!
        for (i in 0..2) { val y = 330f + i * 110f; go(hand.drag({ hand.screen(-60f, y) }, { hand.screen(1060f, y + 20) })); frames(30); if (i == 0) { go(hand.serve(0)); frames(38); picture("too"); frames(70) } }
        assertTrue(s.stuck); frames(200); picture("lost"); press("New cake"); frames(20)
        for (i in 0..2) { val y = 330f + i * 110f; go(hand.drag({ hand.screen(-60f, y) }, { hand.screen(1060f, y + 20) })); frames(30) }
        frames(200); press("Show me"); frames(20); picture("shown"); win(); assertEquals(1, saved.getInt("stars0", 0))
    }

    @Test fun `a tap serves, and a tap on a shy guest looks again`() {
        save(36); controller; settle(); level(37); frames(400); val s = game.stage!!; val g = s.guests[0]; assertTrue(!s.shows(g))
        hand.guest(0).let { (x, y) -> hand.touch(MotionEvent.ACTION_DOWN, x, y); frames(2); hand.touch(MotionEvent.ACTION_UP, x, y) }; assertTrue(s.shows(g)); frames(20); picture("beach")
        go(hand.carve()); go(hand.serve(0, tap = true)); assertTrue(s.won)
    }

    /** Leaving while a cake is still loading must not start it later. */
    @Test fun `home wins over a cake that is still loading`() {
        controller; settle()
        shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.stage); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the cake`() {
        controller; settle(); press("Play"); go(hand.cut()); frames(20); val s = game.stage
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(5)
        assertSame(s, game.stage); assertTrue(game.height > game.width); assertEquals(2, s!!.pieces.size); picture("turned")
        go(hand.feed()); assertTrue(s.won); assertNotNull(game.stage)
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        fun buttons() { for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least) }
        save(67); controller; settle(); frames(40); picture("$name-title"); buttons()
        press("All cakes"); picture("$name-cakes"); settle(); picture("$name-cakes"); press("Back")
        press("Pantry"); picture("$name-pantry"); settle(); picture("$name-pantry"); press("Back")
        for ((n, what) in listOf(8 to "one", 18 to "two", 66 to "three", 60 to "big")) { level(n); frames(30); go(hand.carve()); picture("$name-$what"); buttons(); if (n == 18) { press("Pause"); picture("$name-paused"); press("Home") } else leave() }
        level(69); frames(60); go(hand.spot(game.hunt!!.fibber)); frames(25); picture("$name-hunt"); leave()
        press("The Late Rush"); frames(30); picture("$name-rush"); leave()
        level(1); win(); picture("$name-end"); buttons()
    }
}
