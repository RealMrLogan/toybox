package io.github.realmrlogan.tanglewick

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.tanglewick.play.Event
import io.github.realmrlogan.tanglewick.play.Special
import io.github.realmrlogan.tanglewick.play.Steersman
import io.github.realmrlogan.tanglewick.play.Wardrobe
import io.github.realmrlogan.tanglewick.play.World
import io.github.realmrlogan.tanglewick.scene.Atlas
import io.github.realmrlogan.tanglewick.scene.Dress
import io.github.realmrlogan.tanglewick.screens.PlayActivity
import io.github.realmrlogan.tanglewick.screens.PlayView
import io.github.realmrlogan.tanglewick.screens.Ui
import io.github.realmrlogan.tanglewick.screens.pictureOf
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

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun named(v: View) = (v.createAccessibilityNodeInfo().contentDescription ?: v.contentDescription)?.toString().orEmpty()
    private fun press(says: String) { (shown().firstOrNull { it.isClickable && named(it).startsWith(says) } ?: error("No $says among ${shown().filter { it.isClickable }.map(::named)}")).performClick(); frames(3) }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    private fun save(vararg what: Pair<String, Any>) = saved.edit().run { for ((k, v) in what) putString(k, v.toString()); apply() }
    private fun upTo(w: Int, percent: Int) = save(*(0 until w).map { "percent_${World.entries[it].name}" to 100 }.toTypedArray(), *(if (w < 8) arrayOf("percent_${World.entries[w].name}" to percent, "world" to w, "cleared_${World.entries[w].name}" to percent / 4) else emptyArray()))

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

    /** Lets a scripted player steer for [s] seconds, or until [until]. */
    private fun play(s: Float, until: () -> Boolean = { false }) {
        val r = game.run!!; val guide = Steersman(r)
        var n = 0
        while (n++ < s * 60 && !r.over && !until()) { r.steer(guide.way()); frames(1) }
    }

    @Test fun `every picture and sound is there`() {
        val app = RuntimeEnvironment.getApplication(); val atlas = Atlas(app.assets); Ui.load(app)
        for (i in Wardrobe.all) { pictureOf(i); Dress(atlas) { s -> if (s == i.slot) i else Wardrobe.of(s).first() } }
        assertEquals((World.entries.map { it.name.lowercase() } + "home" + "warden").map { "$it.ogg" }.toSet(), app.assets.list("music")!!.toSet())
        assertEquals((Event.entries.map { it.name.lowercase() } + "tap" + "buy" + "no").map { "$it.wav" }.toSet(), app.assets.list("sounds")!!.toSet())
    }

    @Test fun `from the first screen through a maze to the next`() {
        activity; frames(40); picture("title")
        press("Play"); frames(20); picture("first")
        // A finger that comes down anywhere and drags steers Wick.
        val r = game.run!!; val i = r.wick.tile; val d = (0..3).first { r.maze.open[i + r.maze.step[it]] }
        touch(MotionEvent.ACTION_DOWN, 300f, 500f); frames(1)
        touch(MotionEvent.ACTION_MOVE, 300f + 60 * intArrayOf(0, 1, 0, -1)[d], 500f + 60 * intArrayOf(-1, 0, 1, 0)[d]); frames(30)
        assertTrue("Wick didn't walk", r.wick.tile != i)
        touch(MotionEvent.ACTION_UP, 300f, 500f); frames(30); val stood = r.wick.tile; frames(30); assertEquals(stood, r.wick.tile)
        press("Pause"); picture("paused")
        val t = r.time; frames(60); assertEquals(t, r.time, 0f)
        press("Carry on"); frames(20); assertTrue(r.time > t)
        activity.pause(); assertTrue(shown().any { it is Button && it.text == "Carry on" }); activity.resume()
        press("Carry on"); play(90f); frames(90); Thread.sleep(1200); picture("end")
        assertTrue(r.cleared); assertTrue(saved.getString("percent_GREENHOLLOW", "0")!!.toInt() >= 4)
        press("Next"); frames(10); assertFalse(game.run === r)
        press("Pause"); press("Home"); press("Exit"); assertTrue(activity.get().isFinishing)
    }

    private fun leave() { if (game.run!!.over) frames(100) else press("Pause"); press("Home") }

    @Test fun `every world draws`() {
        activity
        for (w in 0 until 8) {
            upTo(w, 40); save("losses_${World.entries[w].name}" to 0, "special_BOOTS" to 2, "special_BELL" to 1); press("Map"); press(World.entries[w].title); frames(30)
            play(9f); picture("world-${w + 1}")
            leave()
        }
    }

    @Test fun `wardens, specials and the end of a world`() {
        for (w in listOf(0, 4, 7)) {
            upTo(w, 95); save("coins" to 500, "special_BOOTS" to 2, "special_CLOAK" to 2, "special_PIE" to 1, "special_BELL" to 1); if (w == 0) { activity; frames(2) }
            press("Map"); press(World.entries[w].title); assertTrue(game.run!!.level.warden)
            frames(300); play(5f); if (game.run!!.over) { leave(); continue }
            if (w == 0) { press(Special.CLOAK.title); frames(12); picture("cloak"); press(Special.PIE.title); press(Special.BOOTS.title); frames(12); picture("jump"); press(Special.BELL.title); frames(8) }
            picture("warden-${w + 1}")
            if (w == 0) { play(120f); frames(90); Thread.sleep(1200); picture("world-end") ; press("Home") } else leave()
        }
    }

    @Test fun `the map and the wardrobe`() {
        upTo(3, 62); save("coins" to 340, "owned" to "FOLK/fox HAT/straw OUTFIT/stripes BACK/red FRIEND/duckling", "worn_FOLK" to "fox", "worn_HAT" to "straw", "worn_OUTFIT" to "stripes", "worn_FRIEND" to "duckling", "wild_best" to 6)
        activity; frames(30); picture("title-late"); press("Map"); picture("map"); press("Frostfall"); picture("map-locked"); press("Wardrobe"); picture("wardrobe")
        press("Hats"); press("Witch"); picture("wardrobe-try"); press("Buy"); assertEquals("65", saved.getString("coins", "")); assertEquals("witch", saved.getString("worn_HAT", ""))
        for (t in listOf("Clothes", "Backs", "Lanterns", "Friends", "Footsteps")) { press(t); picture("wardrobe-${t.lowercase()}") }
        press("Back"); press("Everwild"); frames(60); picture("wild"); press("Pause"); press("Map")
        assertTrue(shown().any { named(it).startsWith("Greenhollow, 100") })
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("phone")

    private fun small(name: String) {
        upTo(5, 30); save("coins" to 90, "special_BOOTS" to 2, "special_CLOAK" to 1, "special_PIE" to 3, "special_BELL" to 1)
        activity; frames(30); picture("$name-title"); sizes()
        press("Map"); picture("$name-map"); sizes(); press("Wardrobe"); picture("$name-wardrobe"); sizes(); press("Back"); press("Glimmer"); play(6f); picture("$name-play"); sizes()
        press("Pause"); picture("$name-paused"); sizes(); press("Carry on")
        while (!game.run!!.over) { game.run!!.run { steer(-1); step(1 / 60f); if (time > 200) error("Nobody came") } }
        frames(100); picture("$name-end"); sizes()
    }
    private fun sizes() { for (b in shown().filterIsInstance<Button>()) assertTrue("${named(b)} is ${b.width}x${b.height}", b.width >= 96 && b.height >= 96) }
}
