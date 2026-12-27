package io.github.realmrlogan.warblewall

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
import io.github.realmrlogan.warblewall.play.Bot
import io.github.realmrlogan.warblewall.play.Glaze
import io.github.realmrlogan.warblewall.play.HIGHEST
import io.github.realmrlogan.warblewall.play.Kind
import io.github.realmrlogan.warblewall.play.LOWEST
import io.github.realmrlogan.warblewall.play.Row
import io.github.realmrlogan.warblewall.play.Run
import io.github.realmrlogan.warblewall.play.State
import io.github.realmrlogan.warblewall.scene.Layout
import io.github.realmrlogan.warblewall.screens.PlayActivity
import io.github.realmrlogan.warblewall.screens.PlayView
import io.github.realmrlogan.warblewall.screens.SongCard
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
    private fun settle() { repeat(18) { Thread.sleep(30); frames(1) } }
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) putInt("stars$i", s); apply() }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }

    /** Plays until [until], or the song ends. */
    private fun play(bot: Bot = Bot(.05f, seed = 3), most: Int = 6000, until: (Run) -> Boolean = { false }) {
        val r = game.run!!; var n = 0; while (!r.over && !until(r) && n++ < most) { bot.step(r); frames(1) }
    }
    /** Only taps when the song waits for it, so every other tile is missed. */
    private fun lose() { val r = game.run!!; val bot = Bot(); var n = 0; while (!r.over && n++ < 6000) { if (r.state == State.WAITING) bot.step(r); frames(1) }; assertEquals(State.LOST, r.state); frames(90); settle(); frames(60) }
    private fun seen(r: Run, what: (Row) -> Boolean) = r.chart.rows.any { r.down(it) in .35f..0.7f && what(it) }
    /** The end card waits a moment, so that the finished wall is seen. */
    private fun win(bot: Bot = Bot(.05f, seed = 3)) { play(bot); assertTrue("lost ${game.run!!.song?.title}", game.run!!.won); frames(150); settle(); frames(120) }

    @Test fun `every note of every instrument is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        for (g in Glaze.entries) assertEquals(g.title, (LOWEST..HIGHEST).map { "$it.ogg" }.toSet(), assets.list("voices/${g.name.lowercase()}")!!.toSet())
    }

    @Test fun `from the first screen through a song to the next`() {
        controller; settle(); frames(20); picture("title")
        press("Play"); frames(20); picture("start")
        play { it.next == 3 }; picture("early"); play { it.holding >= 0 && it.next > 5 }; frames(25); picture("hold")
        play { it.through > .55f }; picture("half")
        win(); picture("end"); assertEquals(1, saved.getInt("shown", 0))
        press("Next"); assertEquals(1, game.run!!.song!!.index); play { it.next > 12 }
        press("Pause"); picture("paused")
        val t = game.run!!.clock; frames(60); assertEquals(t, game.run!!.clock, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.clock > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `every hall`() {
        save(*(0 until 29).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray())
        controller; settle()
        fun go(song: Int, name: String, what: (Row) -> Boolean) {
            press("All songs"); press("Song ${song + 1},"); play { it.next > 20 && seen(it, what) }; picture(name); press("Pause"); press("Home")
        }
        go(5, "hall-2-market") { it.kind == Kind.PAIR }; go(6, "hall-2-cat") { it.cat >= 0 }; go(9, "hall-2-boss") { it.swat }; go(10, "hall-3-harbour") { it.floats }
        go(15, "hall-4-garden") { it.bud }; go(20, "hall-5-tower") { it.kind == Kind.RING }; go(25, "hall-6-palace") { it.kind == Kind.GLIDE }
        press("All songs"); press("Song 30,"); play { r -> r.chart.naps.any { r.at in it.from + 1f..it.to - 1f } }; picture("hall-6-nap"); press("Pause"); press("Home")
    }

    @Test fun `the other cards`() {
        save(*(0 until 17).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray())
        controller; settle(); picture("title-later")
        press("All songs"); picture("songs"); press("Back")
        press("Birds"); picture("birds"); press("Robin"); press("Back")
        press("Tiles"); press("Poppy"); picture("tiles"); assertEquals(Glaze.POPPY.ordinal, saved.getInt("glaze", 0)); press("Back")
        press("All songs"); press("The Long Song"); play { it.next > 60 }; picture("long")
        val r = game.run!!; lose(); picture("long-end"); assertEquals(r.played, saved.getInt("best", 0))
    }

    @Test fun `after the last song the encores open`() {
        save(*(0 until 29).map { it to 7 }.toTypedArray())
        controller; settle(); press("Play"); win(); picture("last"); press("Home")
        press("All songs"); press("Encores"); picture("encores"); press("Song 1,"); assertTrue(game.run!!.encore); play { it.next > 20 }; picture("encore")
    }

    @Test fun `losing is kind`() {
        controller; settle(); press("Play"); play { it.next > 30 }; lose(); picture("lost"); press("Again"); assertNotNull(game.run); assertTrue(game.run!!.ease < 1f)
    }

    private fun touch(action: Int, vararg at: Pair<Float, Float>) {
        val now = SystemClock.uptimeMillis()
        val ids = Array(at.size) { i -> MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        val where = Array(at.size) { i -> MotionEvent.PointerCoords().apply { x = at[i].first; y = at[i].second; pressure = 1f; size = 1f } }
        MotionEvent.obtain(now, now, action, at.size, ids, where, 0, 0, 1f, 1f, 0, 0, 0, 0).let { game.dispatchTouchEvent(it); it.recycle() }
    }

    @Test fun `two thumbs and a keyboard`() {
        save(*(0 until 5).map { it to 7 }.toTypedArray())
        controller; settle(); press("All songs"); press("Song 6,")
        val r = game.run!!; val l = Layout(game.width, game.height, 1f, 0f, 0f); fun x(lane: Int) = l.x0 + (lane + .5f) * l.lane
        play { r.chart.rows[r.next].let { it.kind == Kind.PAIR && r.down(it) > .6f } }
        val p = r.chart.rows[r.next]; val was = r.next
        touch(MotionEvent.ACTION_DOWN, x(p.lane) to 500f); assertEquals(was, r.next)
        touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), x(p.lane) to 500f, x(p.other) to 500f); assertEquals(was + 1, r.next)
        touch(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), x(p.lane) to 500f, x(p.other) to 500f); touch(MotionEvent.ACTION_UP, x(p.lane) to 500f)
        touch(MotionEvent.ACTION_DOWN, 20f to 500f); assertEquals("beside the wall", 0, r.slips); touch(MotionEvent.ACTION_UP, 20f to 500f)
        play { r.chart.rows[r.next].let { it.kind == Kind.TAP && !it.floats && r.down(it) > .6f } }
        val n = r.next; val key = listOf(KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_F, KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_K)[r.chart.rows[n].lane]
        game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key)); game.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key)); assertEquals(n + 1, r.next)
    }

    /** Leaving while a song is still loading must not start it later. */
    @Test fun `home wins over a song that is still loading`() {
        controller; settle()
        shown().first { it is Button && it.text == "Play" }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the run`() {
        controller; settle(); press("Play"); play { it.next > 6 }
        val r = game.run; val at = r!!.next
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(5)
        assertSame(r, game.run); assertTrue(game.height > game.width && r.next >= at); picture("turned")
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        save(*(0 until 21).map { it to 7 }.toTypedArray())
        controller; settle(); picture("$name-title")
        press("All songs"); picture("$name-songs"); press("Back")
        press("Birds"); picture("$name-birds"); press("Back")
        press("Tiles"); picture("$name-tiles"); press("Back")
        press("All songs"); press("Song 21,"); play { it.choir == 3 && seen(it) { r -> r.kind == Kind.RING } }; picture("$name-play"); press("Pause"); picture("$name-paused"); press("Home")
        press("All songs"); press("Song 1,"); picture("$name-start")
        for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        win(); picture("$name-end")
        for (b in shown().filter { it is Button }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        assertTrue(shown().none { it is SongCard })
    }
}
