package io.github.realmrlogan.sparklode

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
import android.widget.TextView
import io.github.realmrlogan.sparklode.play.CELLS
import io.github.realmrlogan.sparklode.play.Eye
import io.github.realmrlogan.sparklode.play.FULL_CHARGE
import io.github.realmrlogan.sparklode.play.Level
import io.github.realmrlogan.sparklode.play.Place
import io.github.realmrlogan.sparklode.play.Run
import io.github.realmrlogan.sparklode.play.SIDE
import io.github.realmrlogan.sparklode.play.Treasure
import io.github.realmrlogan.sparklode.scene.Layout
import io.github.realmrlogan.sparklode.screens.LevelCard
import io.github.realmrlogan.sparklode.screens.PlayActivity
import io.github.realmrlogan.sparklode.screens.PlayView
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
    private val eye = Eye()

    @Before fun clock() {
        RuntimeEnvironment.getApplication().applicationInfo.run { flags = flags and ApplicationInfo.FLAG_DEBUGGABLE.inv() } // no frame rate in the pictures
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun press(says: String) { (shown().firstOrNull { it.isClickable && it.contentDescription?.startsWith(says) == true } ?: error("no $says in ${shown().mapNotNull { it.contentDescription }}")).performClick(); settle() }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** Waits for what loads in the background. */
    private fun settle() { var n = 0; do { Thread.sleep(20); frames(1) } while (++n < 6 || !game.ready && n < 400) }
    private fun save(vararg stars: Pair<Int, Int>) = saved.edit().run { for ((i, s) in stars) { putInt("stars$i", s); Level.ALL[i].treasure?.let { putInt("found${it.name}", 1) } }; apply() }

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
    private val layout get() = Layout(game.width, game.height, game.resources.displayMetrics.density, 0f, 0f)
    private fun tap(i: Int) { val l = layout; touch(MotionEvent.ACTION_DOWN, l.midX(i), l.midY(i)); frames(1); touch(MotionEvent.ACTION_UP, l.midX(i), l.midY(i)) }
    private fun drag(a: Int, b: Int) { val l = layout; touch(MotionEvent.ACTION_DOWN, l.midX(a), l.midY(a)); frames(1); touch(MotionEvent.ACTION_MOVE, l.midX(b), l.midY(b)); touch(MotionEvent.ACTION_UP, l.midX(b), l.midY(b)) }

    /** Plays by touch until [until], or the level is over. */
    private fun play(moves: Int, until: (Run) -> Boolean = { false }) {
        val r = game.run ?: return
        repeat(moves) {
            var n = 0; while (!r.ready && !r.over && n++ < 3000) { frames(1); if (until(r)) return }
            if (r.over || r.won || until(r)) return
            if (eye.look(r)) drag(eye.from, eye.to)
            frames(4)
        }
    }
    private fun rest() { val r = game.run!!; var n = 0; while (!r.ready && !r.over && n++ < 3000) frames(1) }

    /** Tries until the level is won. The end card comes a moment after. */
    private fun win() { repeat(9) { play(400); rest(); frames(110); settle(); if (game.run!!.won) return; press("Again") }; error("never won") }

    @Test fun `every piece of music and every picture is there`() {
        val a = RuntimeEnvironment.getApplication().assets; val places = Place.entries.map { it.name.lowercase() } + "home"
        assertEquals(places.map { "$it.ogg" }.toSet(), a.list("music")!!.toSet())
        assertEquals(places.flatMap { listOf("$it-wide.webp", "$it-tall.webp") }.toSet(), a.list("art/places")!!.toSet())
        assertEquals(Treasure.entries.map { "${it.name.lowercase()}.webp" }.toSet(), a.list("art/treasures")!!.toSet())
    }

    @Test fun `from the first screen through a level to the next`() {
        controller; settle(); frames(30); picture("title")
        press("Play"); frames(16); picture("opening"); rest(); frames(90); picture("first")
        val r = game.run!!
        val wrong = (0 until CELLS - 1).first { it % SIDE < SIDE - 1 && !r.board.works(it, it + 1) }; val had = r.moves
        drag(wrong, wrong + 1); rest(); assertEquals(had, r.moves) // a swap that does nothing is free
        eye.look(r); tap(eye.from); tap(eye.to); rest(); assertEquals(had - 1, r.moves) // tap and tap works like a drag
        win(); picture("end")
        press("Next"); rest(); assertEquals(1, game.run!!.level.index); picture("second")
        press("Pause"); picture("paused")
        val t = game.run!!.clock; frames(60); assertEquals(t, game.run!!.clock, 0f)
        press("Carry on"); frames(30); assertTrue(game.run!!.clock > t)
        controller.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); controller.resume()
        press("Home"); assertNull(game.run); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `every place`() {
        save(*(0 until 47).map { it to if (it % 4 == 0) 3 else 7 }.toTypedArray())
        controller; settle()
        for ((i, n) in listOf(8, 15, 22, 29, 38, 47).withIndex()) {
            press("All levels"); press("Level ${n + 1},"); rest(); picture("place-${i + 1}")
            play(14) { it.made > 3 && it.combo > 1 && it.phase == Run.Phase.BURN && it.clock > 0.06f }; frames(2); picture("place-${i + 1}-busy")
            if (!game.run!!.over) press("Pause") else { frames(120); settle() }; press("Home")
        }
    }

    @Test fun `Mudge comes up where he is sent`() {
        save(*(0 until 12).map { it to 7 }.toTypedArray())
        controller; settle(); press("All levels"); press("The Quiet Seam"); rest()
        play(60) { it.awake && it.ready }; frames(20)
        val r = game.run!!; assertEquals(FULL_CHARGE, r.charge); picture("awake")
        press("Mudge is awake"); frames(20); picture("aiming")
        val score = r.score; tap(27); frames(10); picture("thump"); rest(); assertTrue(r.score > score); assertTrue(!game.aiming)
    }

    @Test fun `the other cards`() {
        save(*(0 until 21).map { it to if (it % 3 == 0) 3 else 7 }.toTypedArray())
        controller; settle(); picture("title-later")
        press("All levels"); picture("map"); press("Back")
        press("Treasures"); picture("treasures"); press("Back")
        press("Cuts"); press("Sea glass"); picture("cuts"); press("Back")
        press("All levels"); press("The Deep"); play(9); rest(); frames(30); picture("deep")
        win0(); picture("deep-end"); assertTrue(saved.getInt("deepest", 0) > 0)
    }
    private fun win0() { val r = game.run!!; play(2000); rest(); assertTrue(r.over); frames(110); settle() }

    /** Leaving while a level is still loading must not start it later. */
    @Test fun `home wins over a level that is still loading`() {
        controller; settle()
        shown().first { it.contentDescription?.startsWith("Play") == true }.performClick(); shown().first { it.contentDescription == "Pause" }.performClick()
        press("Home"); frames(60)
        assertNull(game.run); assertTrue(shown().any { it is Button && it.text == "Play" })
    }

    @Test fun `turning the screen keeps the run`() {
        controller; settle(); press("Play"); rest(); play(2); rest()
        val r = game.run; val wall = r!!.board.what.toList()
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        controller.configurationChange(Configuration(RuntimeEnvironment.getApplication().resources.configuration)); settle(); frames(10)
        assertNotNull(r); assertSame(r, game.run); assertEquals(wall, r.board.what.toList()); assertTrue(game.height > game.width); picture("turned")
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `an upright tablet`() = small("tablet-upright", 48)
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `an upright phone`() = small("upright")
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("long-phone")

    /** The longest of Mudge's tips has to fit above him. */
    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a tip fits on a small phone`() {
        save(*(0 until 5).map { it to 7 }.toTypedArray()); controller; settle(); press("Play"); rest(); picture("small-tip")
        val tip = shown().filterIsInstance<TextView>().first { it.text.startsWith("Five in a line") }; assertTrue("${tip.layout.height} in ${tip.height}", tip.layout.height <= tip.height - tip.paddingTop - tip.paddingBottom); assertTrue(tip.bottom <= layout.mudge.top + 1)
    }

    private fun small(name: String, least: Int = 96) {
        save(*(0 until 32).map { it to 7 }.toTypedArray())
        controller; settle(); picture("$name-title")
        press("All levels"); picture("$name-map"); press("Back")
        press("Treasures"); picture("$name-treasures"); press("Back")
        press("Cuts"); picture("$name-cuts"); press("Back")
        press("All levels"); press("Level 33,"); rest(); picture("$name-embers"); press("Pause"); picture("$name-paused"); press("Home")
        press("All levels"); press("Level 2,"); rest(); play(2); picture("$name-play")
        for (b in shown().filter { it.isClickable && it !== game }) assertTrue("${b.contentDescription} is ${b.width}x${b.height}", b.width >= least && b.height >= least)
        win(); picture("$name-end")
        assertTrue(shown().none { it is LevelCard })
    }
}
