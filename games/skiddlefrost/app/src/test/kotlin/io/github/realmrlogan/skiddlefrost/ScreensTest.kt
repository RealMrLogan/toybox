package io.github.realmrlogan.skiddlefrost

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
import io.github.realmrlogan.skiddlefrost.play.Dasher
import io.github.realmrlogan.skiddlefrost.play.Guide
import io.github.realmrlogan.skiddlefrost.play.Ink
import io.github.realmrlogan.skiddlefrost.play.Level
import io.github.realmrlogan.skiddlefrost.play.Run
import io.github.realmrlogan.skiddlefrost.play.Thing
import io.github.realmrlogan.skiddlefrost.play.ThingKind
import io.github.realmrlogan.skiddlefrost.play.curve
import io.github.realmrlogan.skiddlefrost.play.lay
import io.github.realmrlogan.skiddlefrost.screens.PlayActivity
import io.github.realmrlogan.skiddlefrost.screens.PlayView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private val run get() = game.run!!
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun find(says: String) = shown().firstOrNull { it.isClickable && it.contentDescription?.startsWith(says) == true } ?: error("no $says in ${shown().mapNotNull { it.contentDescription }}")
    private fun press(says: String) { find(says).performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { repeat(14) { Thread.sleep(25); frames(1) } }
    private fun save(n: Int, last: Int = 7) = saved.edit().run { for (i in 0 until n) putInt("stars$i", if (i % 3 == 0) last else 7); putInt("hat", 3); putInt("ride", 2); putInt("best", 412); apply() }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }

    private var down = 0L
    private fun touch(action: Int, vararg at: Float) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now; val n = at.size / 2
        MotionEvent.obtain(down, now, action, n, Array(n) { i -> MotionEvent.PointerProperties().apply { id = i } }, Array(n) { i -> MotionEvent.PointerCoords().apply { x = at[i * 2]; y = at[i * 2 + 1]; pressure = 1f; size = 1f } }, 0, 0, 1f, 1f, 0, 0, 0, 0).let { game.dispatchTouchEvent(it); it.recycle() }
    }
    /** A real finger along a line of the window, a few points a frame. */
    private fun draw(p: FloatArray, lift: Boolean = true) {
        val s = game.scene!!
        for (i in p.indices step 2) { touch(if (i == 0) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_MOVE, s.sx(p[i]), s.sy(p[i + 1])); if (i % 6 == 0) frames(1) }
        if (lift) touch(MotionEvent.ACTION_UP, s.sx(p[p.size - 2]), s.sy(p[p.size - 1])); frames(1)
    }
    private fun draw(way: List<Guide>) { for (g in way) { if (run.level.inks.size > 1) press(g.ink.title + " line"); draw(g.points) } }
    private fun ride(most: Int = 6000, until: (Run) -> Boolean = { false }) { if (!run.riding) press("Go"); repeat(most) { if (run.over || until(run)) return; frames(1) } }
    private fun window(n: Int) { press("All windows"); press("Window $n,") }

    @Test fun `every sound and piece of music is there`() {
        val a = RuntimeEnvironment.getApplication().assets
        assertEquals(setOf("home", "dash", "cottage", "train", "greenhouse", "lighthouse", "clock", "dome").map { "$it.ogg" }.toSet(), a.list("music")!!.toSet())
    }

    @Test fun `from the first screen over a window to the next`() {
        controller; settle(); frames(250); picture("title")
        press("Play"); frames(60); picture("first")
        val way = run.level.way[0].points; draw(way.copyOf(way.size / 2 / 2 * 2), lift = false); picture("drawing"); touch(MotionEvent.ACTION_CANCEL, 0f, 0f); assertEquals(0f, run.used, 0f)
        draw(way); assertTrue(run.used > 20f); picture("drawn")
        ride(60); picture("riding"); press("Pause"); picture("paused"); val t = run.time; frames(60); assertEquals(t, run.time, 0f)
        press("Carry on"); frames(10); assertTrue(run.time > t); controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume(); press("Carry on")
        ride(); assertTrue(run.won); frames(25); picture("cocoa"); frames(28); picture("clear"); frames(110); settle(); frames(80); picture("end"); assertEquals(7, saved.getInt("stars0", 0))
        press("Next"); assertEquals(1, run.level.index); press("Pause"); press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a missed ride starts again with its lines, and later the way is shown`() {
        saved.edit().putInt("stars0", 7).apply(); controller; settle(); window(2); draw(floatArrayOf(6.5f, 6f, 10f, 9f, 14f, 10f)); val n = run.pane.n
        repeat(2) { ride(); assertFalse(run.won); frames(80); assertFalse(run.riding); assertEquals(n, run.pane.n) }
        frames(20); picture("missed"); press("Show me"); frames(30); picture("way"); assertEquals(0f, run.used, 0f); press("Pause"); press("Skip this one"); assertEquals(2, run.level.index); press("Pause"); press("Home"); window(2); press("Show me"); draw(run.level.way); val used = run.used
        press("Pause"); press("Home"); press("Play window 2"); assertEquals("lines are kept", used, run.used, 0.1f); ride(); assertTrue(run.won)
    }

    @Test fun `every place`() {
        save(48); controller; settle()
        for (n in listOf(7, 14, 22, 30, 38, 46)) { window(n); lay(run, run.level.way); frames(2); picture("window-$n"); ride(3000) { it.mallows == 2 }; frames(8); picture("ride-$n"); press("Pause"); press("Home") }
    }

    @Test fun `a player's own window is kept`() {
        save(20); controller; settle(); press("My own windows"); picture("own-empty"); press("Empty window 1"); frames(20); picture("free-empty")
        press("Zip line"); draw(curve(floatArrayOf(25.5f, 21f, 30f, 25f, 36f, 27f))); press("Bounce line"); draw(curve(floatArrayOf(36f, 27f, 40f, 27.4f, 44f, 26f))); press("Slide line"); draw(curve(floatArrayOf(46f, 28f, 50f, 30f, 55f, 29f)))
        val s = game.scene!!; fun tap(x: Float, y: Float) { touch(MotionEvent.ACTION_DOWN, s.sx(x), s.sy(y)); touch(MotionEvent.ACTION_UP, s.sx(x), s.sy(y)) }
        press("Marshmallow"); tap(34f, 24f); press("Suction"); tap(48f, 32f); press("Cocoa"); tap(54f, 27f); assertEquals(3, run.things.size); press("Move Teasel"); tap(27f, 19f); assertEquals(27f, run.startX, 0.1f); frames(10); picture("free")
        press("Eraser"); tap(48f, 32f); assertEquals(2, run.things.size)
        val y = game.height / 2f; val u = s.unit; val x = s.camX; touch(MotionEvent.ACTION_DOWN, 500f, y); touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 500f, y, 700f, y); touch(MotionEvent.ACTION_MOVE, 450f, y, 560f, y); frames(2); assertTrue(s.unit < u); assertTrue(s.camX != x); touch(MotionEvent.ACTION_UP, 450f, y); frames(5); picture("free-far")
        press("Go"); frames(20); press("Slide line"); draw(floatArrayOf(60f, 40f, 70f, 42f)); val n = run.pane.n; press("Pause"); picture("free-paused"); press("Look out"); frames(10); picture("free-view"); press("Pause"); press("Home")
        press("My own windows"); picture("own"); press("My window 1"); assertEquals(n, run.pane.n); assertEquals(listOf(ThingKind.MALLOW, ThingKind.MUG), run.things.map { it.kind }); assertEquals(27f, run.startX, 0.1f)
    }

    /** A window that somebody had fun with, for the store page. */
    @Test fun `a full window of one's own`() {
        save(30); controller; settle(); press("My own windows"); press("Empty window 1"); val r = run; r.moveStart(27f, 17f)
        lay(r, listOf(
            Guide(Ink.SLIDE, curve(floatArrayOf(25f, 18f, 28f, 19f, 31f, 23f, 35f, 25.5f, 39f, 24f, 41.5f, 21.5f))), Guide(Ink.ZIP, curve(floatArrayOf(44f, 27f, 48f, 30f, 53f, 29f, 57f, 26f))),
            Guide(Ink.BOUNCE, curve(floatArrayOf(27f, 30f, 28f, 28f, 30f, 28.5f, 30f, 31f, 27f, 34.5f, 24f, 31f, 24f, 28.5f, 26f, 28f, 27f, 30f))),
            Guide(Ink.ZIP, FloatArray(66) { i -> val a = (i / 2) / 32f * 6.283f; if (i % 2 == 0) 50f + 2.2f * kotlin.math.cos(a) else 18.5f + 2.2f * kotlin.math.sin(a) }),
            Guide(Ink.SLIDE, curve(floatArrayOf(33f, 36f, 36f, 32.5f, 39f, 36f))), Guide(Ink.SLIDE, floatArrayOf(34f, 35f, 34f, 38.5f, 38f, 38.5f, 38f, 35f)),
        ))
        for (k in 0..7) { val a = k * 0.7854f; lay(r, listOf(Guide(Ink.ZIP, floatArrayOf(50f + 3.1f * kotlin.math.cos(a), 18.5f + 3.1f * kotlin.math.sin(a), 50f + 4.3f * kotlin.math.cos(a), 18.5f + 4.3f * kotlin.math.sin(a))))) }
        r.things += Thing(ThingKind.MALLOW, 33f, 22.4f); r.things += Thing(ThingKind.MALLOW, 38f, 22.2f); r.things += Thing(ThingKind.CUP, 44f, 35f); r.things += Thing(ThingKind.MUG, 56f, 25f); frames(400); picture("free-full"); press("Go"); ride(400) { it.x > 38f }; frames(4); picture("free-ride")
    }

    @Test fun `the big thaw`() {
        save(8); controller; settle(); press("The big thaw"); frames(30); picture("thaw-first")
        touch(MotionEvent.ACTION_DOWN, 900f, 300f); assertTrue(run.riding); touch(MotionEvent.ACTION_CANCEL, 900f, 300f); run.pen.ink = Ink.SLIDE; val bot = Dasher(run)
        repeat(700) { if (!run.over) { bot.step(); frames(1) } }; picture("thaw"); repeat(20_000) { if (!run.over) frames(1) }; assertTrue(run.over); frames(10); picture("thaw-lost"); frames(100); settle(); picture("thaw-end"); press("Again"); assertFalse(run.over)
        // Caught in a dip, with the thaw coming.
        val y = run.courseLine(24f); run.pane.add(20f, y, 34f, y + 7f, Ink.SLIDE, 1); run.pane.add(34f, y + 7f, 46f, y - 8f, Ink.BOUNCE, 1); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE))
        repeat(3000) { if (!run.over && run.x - run.thaw > 6f) frames(1) }; picture("thaw-near")
    }

    @Test fun `the other cards`() { save(17, 3); controller; settle(); frames(300); picture("title-later"); press("All windows"); picture("windows"); press("Back"); press("Hats"); press("Honey"); assertEquals(2, saved.getInt("hat", 0)); picture("closet"); press("Back") }

    /** Leaving while a window is still loading must not start it later. */
    @Test fun `home wins over a window that is still loading`() {
        controller; settle(); find("Play").performClick(); find("Pause").performClick(); press("Home"); frames(60); assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `keys work too, and turning the screen keeps the lines`() {
        controller; settle(); press("Play"); draw(run.level.way); val r = run; val n = r.pane.n
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi"); controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertSame(r, run); assertEquals(n, run.pane.n); assertTrue(game.height > game.width); picture("turned")
        game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertTrue(run.riding); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertFalse(run.riding); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL)); assertTrue(run.pane.n < n)
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        save(47); controller; settle(); frames(200); picture("$name-title")
        fun big() { for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least) }
        big(); press("All windows"); picture("$name-windows"); press("Back"); press("Hats"); picture("$name-closet"); press("Back"); press("My own windows"); picture("$name-own"); press("Empty window 2"); picture("$name-free"); big(); press("Pause"); picture("$name-paused"); big(); press("Home")
        window(28); lay(run, run.level.way); frames(2); picture("$name-window"); big(); ride(3000) { it.mallows == 1 }; picture("$name-ride"); ride(); assertTrue(run.won); frames(120); settle(); frames(60); picture("$name-end"); big()
    }
}
