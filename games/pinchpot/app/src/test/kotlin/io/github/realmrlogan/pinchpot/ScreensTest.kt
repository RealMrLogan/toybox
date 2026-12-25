package io.github.realmrlogan.pinchpot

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
import io.github.realmrlogan.pinchpot.play.Bot
import io.github.realmrlogan.pinchpot.play.Kind
import io.github.realmrlogan.pinchpot.play.COLS
import io.github.realmrlogan.pinchpot.play.Piece
import io.github.realmrlogan.pinchpot.play.Place
import io.github.realmrlogan.pinchpot.play.Run
import io.github.realmrlogan.pinchpot.scene.Held
import io.github.realmrlogan.pinchpot.screens.PlayActivity
import io.github.realmrlogan.pinchpot.screens.PlayView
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
    private fun settle() { repeat(24) { Thread.sleep(25); frames(1) } }
    private fun save(levels: Int, stars: (Int) -> Int = { if (it % 4 == 0) 3 else 7 }) = saved.edit().run { for (i in 0 until levels) putInt("stars$i", stars(i)); for (k in 0 until minOf(14, levels)) putInt("made$k", 1); for (f in 0..6) putInt("beat$f", 300 / (f + 1)); apply() }

    private fun picture(name: String) {
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888); root.draw(Canvas(b))
        File("build/screens").mkdirs(); File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        for (x in 0 until b.width step 40) for (y in 0 until b.height step 40) assertEquals("$name has a hole at $x,$y", 255, Color.alpha(b.getPixel(x, y)))
    }

    private var down = 0L
    private fun touch(action: Int, x: Float, y: Float) { val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now; MotionEvent.obtain(down, now, action, x, y, 0).let { game.dispatchTouchEvent(it); it.recycle() } }
    private fun shelf(h: Held) = game.layout!!.let { it.shelfX + it.shelfW / 2 to it.shelfY + (h.ordinal + 0.5f) * it.slot }

    /** Lets the scripted player at the real thing until [until]. The clock runs quicker than the drawing. */
    private fun bot(until: (Run) -> Boolean) { val r = game.run!!; val b = Bot(r, listens = false); while (!r.over && !until(r)) b.step(); frames(3) }

    @Test fun `every piece of music is there`() = assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg" + "boss.ogg", RuntimeEnvironment.getApplication().assets.list("music")!!.toSet())

    @Test fun `from the first screen through a level to the next`() {
        controller; settle(); frames(20); picture("title")
        press("Play"); picture("news"); val r = game.run!!; assertEquals(0f, r.time, 0f)
        press("Ready"); frames(60); assertTrue(r.time > 0f); picture("first")
        // Drag red out of its tub, then tap yellow and tap a tile.
        val l = game.layout!!; val (rx, ry) = shelf(Held.RED); touch(MotionEvent.ACTION_DOWN, rx, ry); touch(MotionEvent.ACTION_MOVE, l.px(3f), l.py(2f)); frames(2); picture("drag"); touch(MotionEvent.ACTION_UP, l.px(3f), l.py(2f)); assertEquals(Kind.FLICK, r.at(2, 3)?.kind)
        val (yx, yy) = shelf(Held.YELLOW); touch(MotionEvent.ACTION_DOWN, yx, yy); touch(MotionEvent.ACTION_UP, yx, yy); assertEquals(Held.YELLOW, game.inHand)
        touch(MotionEvent.ACTION_DOWN, l.px(3f), l.py(2f)); touch(MotionEvent.ACTION_UP, l.px(3f), l.py(2f)); assertEquals("red and yellow", Kind.POPPER, r.at(2, 3)?.kind); assertNull(game.inHand)
        press("Pause"); picture("paused"); val t = r.time; frames(60); assertEquals(t, r.time, 0f)
        press("Carry on"); frames(30); assertTrue(r.time > t)
        press("Go faster"); val from = r.time; frames(60); assertTrue(r.time - from > 1.7f); press("Go slower")
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume(); press("Carry on")
        bot { false }; assertTrue(r.won); frames(150); settle(); frames(100); picture("end")
        press("Next"); assertEquals(1, game.run!!.level.index)
        controller.get().onBackPressed(); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `the garden and the rockpools`() { save(39); controller; settle(); place(6, 8); place(7, 6, boss = true); place(14, 9); place(15, 7, boss = true) }
    @Test fun `the kiln and the attic`() { save(39); controller; settle(); place(22, 10); place(23, 8, boss = true); place(30, 10); place(31, 8, boss = true) }
    @Test fun `the wheel`() { save(39); controller; settle(); place(38, 12); place(39, 9, boss = true) }

    private fun place(level: Int, wave: Int, boss: Boolean = false) {
        press("All levels"); press("${io.github.realmrlogan.pinchpot.play.Level.ALL[level].title},"); if (boss) picture("news-$level"); press("Ready"); frames(4)
        val r = game.run!!; bot { if (boss) it.boss.let { b -> b != null && b.x < 7.7f && b.acted < 0.4f && b.age > 14f } else it.wave >= wave && it.foes.count { f -> f.live && f.x < 7.5f } > 5 }
        frames(12); picture("level-$level"); if (r.over) settle() else press("Pause"); if (game.run != null) { frames(150); press("Home") }
    }

    @Test fun `the other cards`() {
        save(40) { if (it % 3 == 0) 3 else 7 }; controller; settle()
        press("All levels"); picture("levels"); press("Twice fired"); picture("levels-hard"); press("Back")
        press("Colour book"); picture("book"); press("Back"); press("Workbench"); press("Sponge"); picture("tools"); press("Back")
        press("All levels"); press("The Long Table"); press("Ready"); bot { it.wave > 11 }; picture("long")
        bot { false }; frames(130); settle(); picture("long-end"); assertEquals(game.run!!.wavesStood, saved.getInt("best", 0))
    }

    @Test fun `a boss's lullaby is broken by a tap`() {
        controller; settle(); press("Play"); press("Ready"); val r = game.run!!; val l = game.layout!!
        bot { it.cells.any { p -> p != null } }; val p = r.cells.first { it != null }!!; p.asleep = 9f; r.cells[COLS + 4] = Piece(Kind.GLOOP, 1, 4); frames(40); picture("asleep")
        touch(MotionEvent.ACTION_DOWN, l.px(p.col.toFloat()), l.py(p.row.toFloat())); assertEquals(0f, p.asleep, 0f)
    }

    @Test fun `home wins over a level that is still loading`() {
        controller; settle(); shown().first { it is Button && it.text == "Play" }.performClick(); controller.get().onBackPressed(); settle()
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `a new size keeps the run`() {
        controller; settle(); press("Play"); press("Ready"); bot { it.wave > 1 }; val r = game.run
        RuntimeEnvironment.setQualifiers("w960dp-h600dp-land-mdpi"); controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertNotNull(r); assertSame(r, game.run); picture("resized")
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    private fun small(name: String, least: Int = 96) {
        save(20); controller; settle(); picture("$name-title")
        for (b in shown().filterIsInstance<Button>()) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        press("All levels"); picture("$name-levels"); press("Back"); press("Colour book"); picture("$name-book"); press("Back"); press("Workbench"); picture("$name-tools"); press("Back")
        press("Play"); picture("$name-news"); press("Ready"); bot { it.wave >= 6 }; frames(4); picture("$name-play")
        for (b in shown().filterIsInstance<Button>()) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        assertTrue("the shelf's things are ${game.layout!!.slot}", game.layout!!.slot >= least)
        press("Pause"); picture("$name-paused"); press("Carry on"); bot { false }; frames(150); settle(); frames(100); picture("$name-end")
    }
}
