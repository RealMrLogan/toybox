package io.github.realmrlogan.waddlemore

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
import io.github.realmrlogan.waddlemore.play.Bot
import io.github.realmrlogan.waddlemore.play.Place
import io.github.realmrlogan.waddlemore.play.ROAD
import io.github.realmrlogan.waddlemore.play.Stage
import io.github.realmrlogan.waddlemore.play.TestKind
import io.github.realmrlogan.waddlemore.play.Run
import io.github.realmrlogan.waddlemore.screens.RoadCard
import io.github.realmrlogan.waddlemore.screens.PlayActivity
import io.github.realmrlogan.waddlemore.screens.PlayView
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
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("p0stars$i", s); putInt("p0stage", 4); putInt("p0points3", 30); for (k in 0..7) { putInt("p0asked$k", 40 + 9 * k); putInt("p0right$k", 36 + 5 * k) }; apply() }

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
    private fun play(most: Int, good: Float = 0.9f, until: (Run) -> Boolean = { false }) {
        val r = game.run!!; val bot = Bot(r, 4, good)
        repeat(most) { if (r.over || until(r)) return; bot.look(); frames(1) }
    }

    /** The end card waits for the party. */
    private fun finish(good: Float = 0.9f) { val r = game.run!!; play(12_000, good); assertTrue(r.over); frames(110); settle(); frames(80) }
    private fun road(n: Int) { press("All roads"); press("Road $n,") }
    /** A gate that is near enough to read. */
    private val gateNear: (Run) -> Boolean = { r -> r.gate?.let { it.x - r.x < 6f } == true }

    @Test fun `every sound and piece of music is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "title.ogg" + "boss.ogg", assets.list("music")!!.toSet())
        assertTrue(assets.list("sounds")!!.size > 20)
    }

    @Test fun `a new player picks some sums, then goes from road to road`() {
        controller; settle(); frames(200); picture("title")
        press("Play"); picture("sums-first"); assertNull(game.run); press("Add."); frames(30); assertSame(Stage.ADD, game.run!!.learner.stage); play(900, until = gateNear); picture("first")
        press("Pause"); picture("paused")
        val t = game.run!!.time; frames(60); assertEquals(t, game.run!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Carry on"); play(20_000) { it.homeFor > 0.9f }; picture("home"); finish(); while (!game.run!!.won) { press("Again"); finish() }; picture("end")
        press("Next"); frames(60); assertEquals(1, game.run!!.road.index)
        press("Pause"); press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a slide steers, and a tap on a sign goes to it`() {
        save(0 to 7); controller; settle(); press("Play"); play(900) { it.gate != null }
        val r = game.run!!; r.aim = 0f
        touch(MotionEvent.ACTION_DOWN, 1200f, 500f); touch(MotionEvent.ACTION_MOVE, 1200f, 540f); touch(MotionEvent.ACTION_MOVE, 1200f, 590f); assertTrue(r.aim > 0.2f); touch(MotionEvent.ACTION_UP, 1200f, 590f); assertTrue(!r.hurry)
        val g = r.gate!!; val y = root.height * 0.42f
        touch(MotionEvent.ACTION_DOWN, 900f, y); touch(MotionEvent.ACTION_UP, 902f, y + 2); assertTrue(r.hurry); assertEquals(g.middle(0), r.aim, 0.01f)
        fun key(code: Int) { game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)) }
        key(KeyEvent.KEYCODE_DPAD_DOWN); assertEquals(g.middle(1), r.aim, 0.01f); repeat(4) { key(KeyEvent.KEYCODE_DPAD_UP) }; assertEquals(g.middle(0), r.aim, 0.01f)
        assertTrue(r.aim in -ROAD..ROAD)
    }

    @Test fun `every place`() {
        save(*(0 until 48).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray()); for (i in 0..47) saved.edit().putInt("p0tries$i", 3).apply()
        controller; settle()
        for ((i, n) in listOf(5, 13, 21, 29, 37, 46).withIndex()) {
            saved.edit().putInt("p0flock", i + 1).putInt("p0stage", 1 + (i + 2) % 5).apply(); road(n)
            play(4000) { gateNear(it) && it.time > 14f }; picture("place-${i + 1}-gate")
            play(4000) { r -> r.movers.any { it.x - r.x in -1f..3f } || r.bars.any { it.x0 - r.x in 0f..3f } || r.bands.any { it.x - r.x in 0f..3f } }; picture("place-${i + 1}-play")
            if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    @Test fun `a golden nest`() {
        save(*(0 until 48).map { it to 7 }.toTypedArray()); controller; settle(); road(10)
        play(6000) { r -> r.tests.any { it.kind == TestKind.NEST && it.x - r.x in 2f..7f } }; picture("nest"); play(200); picture("nest-after")
    }

    @Test fun `walls and bridges`() {
        save(*(0 until 48).map { it to 7 }.toTypedArray()); saved.edit().putInt("p0stage", 2).putInt("p0points1", 10).apply(); controller; settle(); road(11)
        val shots = HashSet<String>(); val r = game.run!!; val bot = Bot(r, 4, 1f); var missed = 0
        fun snap(name: String) { if (shots.add(name)) picture(name) }
        repeat(6000) {
            if (r.over || shots.size >= 8) return@repeat
            val g = r.gate; if (g != null && missed < 1 && r.asked > 0) { r.aim = g.middle((g.right(r.n) + 1) % g.lanes); r.go() } else bot.look()
            frames(1); if (r.back != null) missed = 1
            for (q in r.tests) {
                val kind = q.kind.name.lowercase(); val on = q.x - r.x
                if (q.target > 0 && q.result == 0 && g == null && on in 1.6f..3f) snap("$kind-near"); if (q.result == 1 && r.time - q.time in 0.18f..0.3f) snap("$kind-open")
                if (q.misses > 0 && r.time - q.missed in 0.1f..0.2f) snap("shut"); if (q.misses > 0 && r.gate?.test === q && r.time - r.gate!!.shown > 0.4f) snap("again")
            }
            if (g != null && g.x - r.x < 3.6f) snap("sum")
        }
        assertTrue("$shots", shots.containsAll(listOf("sum", "wall-near", "wall-open", "bridge-near", "bridge-open", "shut", "again")))
    }

    @Test fun `every boss`() {
        save(*(0 until 48).map { it to 7 }.toTypedArray()); for (i in 0..47) saved.edit().putInt("p0tries$i", 8).apply()
        controller; settle()
        for (i in 0..5) {
            road(i * 8 + 8); play(9000) { r -> r.boss?.let { it.x - r.x < 9f && r.gate != null } == true }; picture("boss-${i + 1}")
            if (i == 0) { play(3000) { r -> r.boss!!.let { it.x - r.x < 2.2f } }; frames(6); picture("boss-bump"); finish(); picture("boss-end") } else if (!game.run!!.over) press("Pause") else finish(); press("Home")
        }
    }

    @Test fun `the other cards`() {
        save(*(0 until 14).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray()); saved.edit().putInt("p1stage", 1).putInt("p1stars0", 7).apply()
        controller; settle(); frames(300); picture("title-later")
        press("All roads"); picture("roads"); press("Back")
        press("Flocks"); press("Pigs"); picture("flocks"); press("Back")
        press("Sums"); picture("sums"); press("Back")
        press("Player 1, change"); picture("players"); press("Player 3"); press("Count."); assertNull("picked from the first screen, so back to it", game.run); assertEquals(1, saved.getInt("p2stage", 0))
        press("Player 3, change"); press("Player 1")
        press("All roads"); press("The Long Parade"); play(1500); picture("endless")
        val r = game.run!!; while (!r.over) r.step() // nobody steers, so it ends
        frames(110); settle(); picture("endless-end"); assertEquals(r.far, saved.getInt("p0best", 0))
    }

    @Test fun `the end card offers harder sums once these are easy`() {
        save(0 to 7); saved.edit().putInt("p0stage", 1).putInt("p0points0", 48).putInt("p0tries1", 3).apply(); controller; settle()
        press("Play"); finish(good = 1f); picture("harder"); press("Try harder sums"); assertEquals(2, saved.getInt("p0stage", 0))
    }

    @Test fun `a flock that runs out`() {
        save(*(0 until 31).map { it to 7 }.toTypedArray()); saved.edit().putInt("p0stars30", 7).apply(); controller; settle(); road(32)
        val r = game.run!!; repeat(9000) { if (!r.over) { r.gate?.let { g -> r.aim = g.middle((0 until g.lanes).minBy { l -> g.signs[l].of(r.n) }) }; frames(1) } }; frames(20); picture("lost-road"); frames(100); settle(); picture("lost")
    }

    /** Leaving while a road is still loading must not start it later. */
    @Test fun `home wins over a road that is still loading`() {
        save(0 to 7); controller; settle()
        shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the run`() {
        save(0 to 7); controller; settle(); press("Play"); play(100)
        val r = game.run
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertNotNull(r); assertSame(r, game.run); assertTrue(game.height > game.width); play(900, until = gateNear); picture("turned")
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        save(*(0 until 48).map { it to 7 }.toTypedArray()); saved.edit().putInt("p0tries15", 8).putInt("p0stage", 5).putInt("p0points4", 40).apply()
        controller; settle(); frames(200); picture("$name-title")
        press("All roads"); picture("$name-roads"); press("Back")
        press("Flocks"); picture("$name-flocks"); press("Back")
        press("Sums"); picture("$name-sums"); press("Back")
        press("Player 1, change"); picture("$name-players"); press("Back")
        road(14); play(3000) { gateNear(it) && it.time > 12f }; picture("$name-play"); press("Pause"); picture("$name-paused")
        for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        press("Home"); road(16); play(9000) { r -> r.boss?.let { it.x - r.x < 9f && r.gate != null } == true }; picture("$name-boss"); finish(); picture("$name-end")
        assertTrue(shown().none { it is RoadCard })
    }
}
