package io.github.realmrlogan.hopstitch

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.hopstitch.play.Autopilot
import io.github.realmrlogan.hopstitch.play.Blanket
import io.github.realmrlogan.hopstitch.play.Event
import io.github.realmrlogan.hopstitch.play.Journey
import io.github.realmrlogan.hopstitch.play.Phase
import io.github.realmrlogan.hopstitch.screens.Game
import io.github.realmrlogan.hopstitch.screens.HudView
import io.github.realmrlogan.hopstitch.screens.PatchView
import io.github.realmrlogan.hopstitch.screens.PlayActivity
import io.github.realmrlogan.hopstitch.screens.SwatchView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/**
 * Opens the real screens with Android's own drawing code. There's no OpenGL here, so the test steps the game itself, and the
 * pictures in build/screens are see-through where the 3D would be.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val activity by lazy { Robolectric.buildActivity(PlayActivity::class.java).setup() }
    private val root by lazy { activity.get().findViewById<ViewGroup>(android.R.id.content) }
    private val hud by lazy { all(root).filterIsInstance<HudView>().first() }
    private val game by lazy { PlayActivity::class.java.getDeclaredField("game").run { isAccessible = true; get(activity.get()) as Game } }
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)

    @Before fun clock() {
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun find(says: String) = shown().firstOrNull { (it is Button || it is PatchView || it is SwatchView) && it.contentDescription?.startsWith(says) == true }
    private fun press(says: String) { assertTrue("$says can be pressed", find(says)!!.run { isEnabled && performClick() }); frames(4) }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** What the drawing thread would do. */
    private fun play(n: Int) = repeat(n) { game.step(1 / 60f); game.cut = false; game.heard += game.run.events; game.run.events.clear() }
    private fun save(knits: Int, buttons: Int = 40) = saved.edit().run {
        for (i in 0 until knits / 3) { putInt("done_$i", 1); putInt("home_$i", 7); if (i % 2 == 0) putInt("gold_$i", 1) }
        putInt("buttons", buttons); apply()
    }

    /** Nothing here asks for a picture by itself, and the flat layer notices what happened as it draws. */
    private fun look() { root.draw(Canvas(Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888))); frames(3) }

    private fun picture(name: String) {
        frames(3)
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        inside(name)
    }

    /** Nothing that can be pressed is too small, off the screen or under something else that can. */
    private fun inside(name: String) {
        val d = root.resources.displayMetrics.density
        val pressed = shown().filter { it is Button || it is PatchView || it is SwatchView }
        val places = pressed.map { v -> val at = IntArray(2); v.getLocationInWindow(at); android.graphics.Rect(at[0], at[1], at[0] + v.width, at[1] + v.height) }
        pressed.forEachIndexed { i, v ->
            val r = places[i]
            assertTrue("$name: ${v.contentDescription} is ${r.width() / d} x ${r.height() / d} dp", r.width() >= 48 * d - 1 && r.height() >= 48 * d - 1)
            assertTrue("$name: ${v.contentDescription} is at $r", r.left >= 0 && r.right <= root.width)
            if (v is Button) {
                assertTrue("$name: ${v.contentDescription} is at $r", r.top >= 0 && r.bottom <= root.height)
                places.forEachIndexed { k, o -> if (k != i && pressed[k] is Button) assertFalse("$name: ${v.contentDescription} is under ${pressed[k].contentDescription}", android.graphics.Rect.intersects(r, o)) }
                if (v.text.isNotEmpty()) assertTrue("$name: '${v.text}' fits", v.layout.getEllipsisCount(0) == 0 && v.layout.getLineWidth(0) <= v.width - v.paddingLeft - v.paddingRight + 1)
            }
        }
    }

    private var down = 0L
    private fun touch(action: Int, x: Float, y: Float) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now
        MotionEvent.obtain(down, now, action, x, y, 0).let { hud.dispatchTouchEvent(it); it.recycle() }
    }
    private fun swipe(dx: Float, dy: Float) { touch(MotionEvent.ACTION_DOWN, 300f, 200f); for (i in 1..4) touch(MotionEvent.ACTION_MOVE, 300 + dx * i, 200 + dy * i); touch(MotionEvent.ACTION_UP, 300 + dx * 4, 200 + dy * 4) }
    private fun tap() { touch(MotionEvent.ACTION_DOWN, 300f, 200f); touch(MotionEvent.ACTION_UP, 302f, 203f) }

    /** Hands the run to the scripted player. */
    private fun auto(until: () -> Boolean = { false }) { Autopilot(game.run).play(200f, until); play(1) }

    @Test fun `every sound and piece of music is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        assertEquals(Event.entries.map { "${it.name.lowercase()}.wav" }.toSet(), assets.list("sounds")!!.toSet())
        assertEquals(Blanket.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "long.ogg", assets.list("music")!!.toSet())
    }

    @Test fun `from the first screen through a journey to the next one`() {
        activity; picture("title")
        press("Play Meadow 1"); picture("hint")
        val at = game.run.purl.spot.row
        tap(); play(20); assertEquals(at + 1, game.run.purl.spot.row)
        swipe(-12f, 2f); play(20); assertEquals(-1f, game.run.purl.x, 0.01f)
        swipe(1f, 12f); play(20); assertEquals(at, game.run.purl.spot.row)
        auto { game.run.string.isNotEmpty() }; picture("play")
        press("Pause"); picture("paused")
        val t = game.run.time; play(60); assertEquals(t, game.run.time, 0f)
        tap(); assertEquals("a tap on the card isn't a hop", t, game.run.time, 0f)
        press("Carry on"); play(20); picture("count"); assertEquals(t, game.run.time, 0f)
        play(120); assertTrue(game.run.time > t)
        activity.pause(); assertTrue(find("Carry on") != null); activity.resume()
        press("Carry on"); play(100)
        auto(); assertEquals(Phase.HOME, game.run.phase); picture("home")
        play(140); look(); picture("end")
        assertEquals(3, saved.getInt("home_0", 0).countOneBits())
        press("Next"); assertEquals(Journey.ALL[1], game.run.journey)
        press("Pause"); press("Home"); press("Exit"); assertTrue(activity.get().isFinishing)
    }

    @Test fun `the quilt, the jumpers and the Long Blanket`() {
        save(33)
        activity; picture("title-late")
        press("All journeys"); picture("quilt")
        press("Harvest 4"); assertEquals(9, game.run.journey!!.index)
        press("Pause"); press("Home"); press("Knit a jumper"); picture("jumpers")
        press("Hearts"); press("Teal yarn"); assertFalse(find("15 more")!!.isEnabled); picture("jumpers-dear")
        press("Sunny yarn"); press("Knit it"); assertEquals(0, saved.getInt("buttons", -1))
        press("All journeys"); press("The Long Blanket")
        press("Pause").also { press("Again") }
        auto { game.run.score > 30 }; picture("long")
        var n = 0
        while (game.run.phase != Phase.OUT && n++ < 6000) play(1)
        play(120); look(); picture("long-end")
        assertTrue(saved.getInt("best", 0) >= 30)
        press("Home")
    }

    @Test fun `turning the screen keeps the run and lays everything out again`() {
        save(33); activity; press("Play")
        val run = game.run
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        activity.configurationChange(); frames(4)
        assertTrue(run === game.run); assertTrue(find("Pause") != null)
        press("Pause"); picture("turned-paused"); press("Home"); picture("turned-title")
        press("All journeys"); picture("turned-quilt"); press("Back"); press("Knit a jumper"); picture("turned-jumpers")
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, activity.get().requestedOrientation)
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("phone")
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `a phone held upright`() = small("upright")

    private fun small(name: String) {
        save(39)
        activity; picture("$name-title")
        press("Knit a jumper"); picture("$name-jumpers"); press("Back")
        press("All journeys"); picture("$name-quilt")
        press("Harvest 6"); auto { game.run.string.isNotEmpty() }; picture("$name-play")
        auto(); play(140); look(); picture("$name-end")
        press("Home"); press("All journeys"); press("The Long Blanket"); auto { game.run.score > 20 }; picture("$name-long")
        var n = 0
        while (game.run.phase != Phase.OUT && n++ < 6000) play(1)
        play(120); look(); picture("$name-long-end")
    }
}
