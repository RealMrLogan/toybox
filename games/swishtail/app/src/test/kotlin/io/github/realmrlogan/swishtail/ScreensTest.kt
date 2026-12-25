package io.github.realmrlogan.swishtail

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.swishtail.play.Kind
import io.github.realmrlogan.swishtail.play.PER_SCROLL
import io.github.realmrlogan.swishtail.play.Picture
import io.github.realmrlogan.swishtail.play.Scroll
import io.github.realmrlogan.swishtail.screens.PlayActivity
import io.github.realmrlogan.swishtail.screens.PlayView
import io.github.realmrlogan.swishtail.screens.ScrollCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    private val activity by lazy { Robolectric.buildActivity(PlayActivity::class.java).setup() }
    private val root by lazy { activity.get().findViewById<ViewGroup>(android.R.id.content) }
    private val game by lazy { all(root).filterIsInstance<PlayView>().first() }

    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)

    @Before fun clock() {
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    @Test fun `every piece of music is there`() {
        val there = RuntimeEnvironment.getApplication().assets.list("music")!!.toSet()
        assertEquals(Scroll.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "big_blot.ogg", there)
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { shown().first { it is Button && it.contentDescription?.startsWith(says) == true || it is ScrollCard && it.contentDescription.startsWith(says) }.performClick(); settle() }
    private fun settle() { repeat(12) { Thread.sleep(25); ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) } }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    private fun save(vararg seals: Pair<Int, Int>) = saved.edit().run { for ((i, s) in seals) putInt("seals$i", s); apply() }

    private fun picture(name: String): Bitmap {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
        return b
    }

    private var down = 0L
    private fun touch(action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now
        MotionEvent.obtain(down, now, action, x, y, 0).let { game.dispatchTouchEvent(it); it.recycle() }
    }

    /** Swipes through whatever is worth cutting, keeping off blots. Stops half way through a stroke once [until] is true. */
    private fun play(limit: Int, until: () -> Boolean = { false }) {
        val unit = game.height / 10f
        repeat(limit) {
            val r = game.run ?: return
            if (r.over || until()) return
            val f = r.air.filter { it.live && it.kind != Kind.BLOT && it.y in 1.5f..8.5f && it.cool == 0f }.maxByOrNull { a -> r.air.count { it.live && it.kind != Kind.BLOT && kotlin.math.abs(it.y - a.y) < 0.9f } }
            val b = r.big?.takeIf { it.here && it.age > 1.5f }
            if (f == null && b == null) { frames(4); return@repeat }
            val x = b?.x ?: f!!.x; val y = b?.y ?: f!!.y; val a = b?.line ?: 0.05f
            val l = if (b != null) 3.4f else 5.5f
            fun px(k: Float) = game.width / 2 + (x + kotlin.math.cos(a) * k * l) * unit
            fun py(k: Float) = (y + kotlin.math.sin(a) * k * l) * unit
            touch(MotionEvent.ACTION_DOWN, px(-1f), py(-1f))
            for (i in 1..8) { frames(1); touch(MotionEvent.ACTION_MOVE, px(i / 4f - 1), py(i / 4f - 1)); if (i == 7 && until()) return }
            touch(MotionEvent.ACTION_UP, px(1f), py(1f)); frames(8)
        }
    }

    private fun midFlourish() = game.run!!.strokes[0].run { down && count >= 3 }

    /** Leaving while a picture is still loading must not start it later. */
    @Test fun `home wins over a run that is still loading`() {
        activity; settle()
        shown().first { it is Button && it.text == "Play" }.performClick()
        activity.get().run { shown().first { it.contentDescription == "Pause" }.performClick() }
        press("Home"); settle(); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `from the first screen through a picture to the end card`() {
        activity; settle(); frames(20); picture("title")
        press("Play"); frames(70); picture("hint")
        play(400) { game.run!!.colour > 0.45f && midFlourish() }; picture("half")
        play(400); frames(130); settle(); picture("end")
        assertTrue(shown().any { it is Button && it.text == "Next" })
        press("Next"); frames(60); assertEquals(1, game.run!!.picture!!.index)
        press("Pause"); picture("paused")
        val t = game.run!!.time; frames(60); assertEquals(t, game.run!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.time > t)
        activity.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); activity.resume()
        press("Home"); press("Exit"); assertTrue(activity.get().isFinishing)
    }

    @Test fun `every scroll draws, and so do the wall, the brushes and the Long Scroll`() {
        save(*(0 until 29).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray())
        activity; settle(); picture("title-late")
        press("All pictures"); Thread.sleep(600); settle(); picture("wall")
        for (s in 0 until 5) {
            press(Picture.ALL[s * PER_SCROLL + 4].title); frames(180); play(60) { game.run!!.colour > 0.4f && midFlourish() }; picture("scroll-${s + 1}")
            press("Pause"); press("Home"); press("All pictures")
        }
        press("Moon Garden 6"); frames(180); play(400) { game.run!!.big!!.done == 2 }; picture("big-blot")
        press("Pause"); press("Home"); press("Brushes"); picture("brushes"); press("Rainbow"); press("Back"); press("All pictures")
        press("Long Scroll"); frames(120); play(25); play(9) { game.run!!.cut > 8 }; picture("long")
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("phone")

    private fun small(name: String) {
        save(*(0 until 8).map { it to 7 }.toTypedArray())
        activity; settle(); picture("$name-title")
        press("Brushes"); picture("$name-brushes"); press("Back")
        press("All pictures"); Thread.sleep(600); settle(); picture("$name-wall")
        press("Blossom Hill 5"); play(60) { game.run!!.cut > 6 && game.run!!.air.count { it.live } > 1 }; picture("$name-play")
        game.run!!.let { r -> while (!r.over) r.step(1 / 120f) }; frames(120); settle(); picture("$name-end")
        for (b in shown().filterIsInstance<Button>()) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= 96 && b.height >= 96)
    }
}
