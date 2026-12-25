package io.github.realmrlogan.dangledusk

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
import io.github.realmrlogan.dangledusk.play.*
import io.github.realmrlogan.dangledusk.screens.PlayActivity
import io.github.realmrlogan.dangledusk.screens.PlayView
import io.github.realmrlogan.dangledusk.screens.SceneCard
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
    private fun settle() { repeat(14) { java.lang.Thread.sleep(25); frames(1) } }
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("stars$i", s); apply() }
    private fun saveAll() = save(*(0 until 72).map { it to if (it % 4 == 1) 3 else 7 }.toTypedArray())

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

    private fun wait(until: (Stage) -> Boolean) { val s = game.stage!!; repeat(3000) { if (s.over || until(s)) return; frames(1) }; error("nothing came of it") }
    /** Does what the scene's own way says, or some of it. */
    private fun play(how: List<Touch>, until: (Stage) -> Boolean = { false }) { var k = 0; wait { s -> while (k < how.size && how[k].at <= s.time) { val t = how[k++]; if (t.what == Touch.Kind.SNIP) s.threads.indexOfFirst { it.part == t.on && !it.cut }.let { if (it >= 0) { s.cut(it); s.strands[it].snip(NODES / 2) } } else s.touch(t) }; until(s) } }
    private fun end() { frames(130); settle(); frames(90) }
    private fun scene(n: Int) { press("All scenes"); press("Scene $n,"); frames(2) }
    private fun home() { if (!game.stage!!.over) press("Pause") else end(); press("Home") }

    @Test fun `every sound and piece of music is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        assertEquals(Act.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "title.ogg" + "boss.ogg", assets.list("music")!!.toSet())
        assertEquals(What.entries.map { "${it.name.lowercase().replace("_", "")}.wav" }.toSet() + "tap.wav" + "star.wav", assets.list("sounds")!!.toSet())
    }

    @Test fun `a new player goes from scene to scene`() {
        controller; settle(); frames(150); picture("title")
        press("Play"); frames(70); picture("first"); assertEquals(0, game.stage!!.level.index)
        press("Pause"); picture("paused"); val t = game.stage!!.time; frames(60); assertEquals(t, game.stage!!.time, 0f)
        press("Carry on"); frames(30); assertTrue(game.stage!!.time > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume(); press("Carry on")
        press("Again"); play(Level.ALL[0].how); assertTrue(game.stage!!.fed); frames(40); picture("fed"); end(); picture("end")
        press("Next"); frames(60); assertEquals(1, game.stage!!.level.index)
        press("Pause"); press("Home"); assertNull(game.stage); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `a swipe snips, a tap puffs, and the lamp slides`() {
        saveAll(); controller; settle(); val u = 1280 - 2 * 92f; val unit = minOf(u / WIDE, (800 - 26f) / TALL)
        fun sx(x: Float) = (1280 - WIDE * unit) / 2 + x * unit
        val low = 800 - (800 - TALL * unit) * 0.42f - 2;
        fun sy(y: Float) = low - y * unit
        scene(1); val s = game.stage!!; val b = s.bodies[0]; val y = sy((b.y + s.pinY(0)) / 2); val x = sx((b.x + s.pinX(0)) / 2)
        touch(MotionEvent.ACTION_DOWN, x - 90, y); touch(MotionEvent.ACTION_MOVE, x - 30, y); touch(MotionEvent.ACTION_MOVE, x + 60, y); touch(MotionEvent.ACTION_UP, x + 90, y); assertTrue(s.threads[0].cut); assertEquals(1, s.touches); home()
        val fan = Level.ALL.first { l -> l.parts.any { it is Fan } }; scene(fan.index + 1); val i = fan.parts.indexOfFirst { it is Fan }; touch(MotionEvent.ACTION_DOWN, sx(fan.parts[i].x), sy(fan.parts[i].y)); touch(MotionEvent.ACTION_UP, sx(fan.parts[i].x), sy(fan.parts[i].y)); assertTrue(game.stage!!.state[i] > 0f); home()
        val lamp = Level.ALL.first { it.lamp }; scene(lamp.index + 1); val ly = sy(io.github.realmrlogan.dangledusk.scene.LAMP_Y); touch(MotionEvent.ACTION_DOWN, sx(8f), ly); touch(MotionEvent.ACTION_MOVE, sx(9f), ly); touch(MotionEvent.ACTION_MOVE, sx(13f), ly); touch(MotionEvent.ACTION_UP, sx(13f), ly); frames(70); assertEquals(1f, game.stage!!.lamp, 0.01f); assertEquals(1, game.stage!!.touches)
    }

    /** Eight of them each, so that they can run side by side. */
    private fun scenes(vararg n: Int) { saveAll(); controller; settle(); for ((k, i) in n.withIndex()) { saved.edit().putInt("friend", (i / 7) % 10).apply(); scene(i); frames(30); picture("scene-$i"); val l = Level.ALL[i - 1]; if (k % 2 == 0) { play(l.all) { it.time > l.all.last().at + 0.25f }; picture("scene-$i-play") }; home() } }
    @Test fun `scenes of the first acts`() = scenes(5, 9, 11, 14, 17, 21)
    @Test fun `scenes of the middle acts`() = scenes(27, 30, 33, 38, 41, 45)
    @Test fun `scenes of the last acts`() = scenes(50, 54, 58, 63, 66, 70)

    @Test fun `every boss`() {
        saveAll(); controller; settle()
        for (i in 0..5) {
            scene(i * 12 + 12); val s = game.stage!!; wait { it.time > 2.5f }; picture("boss-${i + 1}")
            wait { q -> if (q.boss!!.dazed <= 0f && q.bodies.none { it.live && it.y < 5.5f }) q.parts.indices.firstOrNull { q.tied(it) && Bots.would(q, it) }?.let { p -> val t = q.threads.indexOfFirst { it.part == p && !it.cut }; q.cut(t); q.strands[t].snip(NODES / 2) }; q.boss!!.dazed > 0f }
            frames(8); picture("boss-${i + 1}-hit"); if (i == 0) { while (!s.over) { if (s.boss!!.dazed <= 0f) s.boss!!.hit(); if (s.boss!!.beaten && s.spark == null) s.bodies += Body(s.boss!!.x, s.boss!!.y, SPARK_R, false); frames(4) }; assertTrue(s.fed); end(); picture("boss-end") }
            if (i > 0) home() else press("Home")
        }
    }

    @Test fun `the other cards`() {
        save(*(0 until 32).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray()); controller; settle(); frames(200); picture("title-later")
        press("All scenes"); picture("scenes"); press("Back"); press("Friends"); press("Cinder"); picture("friends"); assertEquals(1, saved.getInt("friend", 0)); press("Back")
        press("All scenes"); press("The Long Swing"); val s = game.stage!!; assertTrue(s.endless); frames(70); picture("endless"); s.cut(0); wait { false }; end(); picture("endless-end"); assertEquals(s.score, saved.getInt("best", 0))
    }

    @Test fun `someone who is stuck is shown how`() {
        save(0 to 7, 1 to 7); saved.edit().putInt("tries2", 2).apply(); controller; settle(); press("Play"); val s = game.stage!!; for (i in s.threads.indices) s.cut(i); wait { false }; end(); picture("lost")
        press("Show me how"); frames(400); val h = game.stage!!; assertTrue(h.helped); assertTrue("it waits", h.time <= h.level.how[0].at + 0.05f); picture("help")
    }

    @Test fun `turning the screen keeps the scene`() {
        save(0 to 7); controller; settle(); press("Play"); frames(40); val s = game.stage
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi"); controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertNotNull(s); assertSame(s, game.stage); assertTrue(game.height > game.width); picture("turned")
    }

    /** Leaving while a scene is still loading must not start it later. */
    @Test fun `home wins over a scene that is still loading`() {
        save(0 to 7); controller; settle(); shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60); assertNull(game.stage); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        saveAll(); saved.edit().putInt("tries40", 3).apply(); controller; settle(); frames(120); picture("$name-title")
        fun big() { for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least) }
        big(); press("All scenes"); big(); picture("$name-scenes"); press("Back"); press("Friends"); picture("$name-friends"); press("Back")
        scene(41); frames(50); picture("$name-play"); big(); press("Pause"); picture("$name-paused"); big(); press("Home")
        scene(48); wait { it.time > 2f }; picture("$name-boss"); home(); scene(3); play(Level.ALL[2].how); end(); picture("$name-end"); big(); assertTrue(shown().none { it is SceneCard })
    }
}
