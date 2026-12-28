package io.github.realmrlogan.skidderwink

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import io.github.realmrlogan.skidderwink.play.Event
import io.github.realmrlogan.skidderwink.play.Happening
import io.github.realmrlogan.skidderwink.play.Place
import io.github.realmrlogan.skidderwink.play.Rival
import io.github.realmrlogan.skidderwink.scene.Shot
import io.github.realmrlogan.skidderwink.screens.Game
import io.github.realmrlogan.skidderwink.screens.HudView
import io.github.realmrlogan.skidderwink.screens.PlayActivity
import io.github.realmrlogan.skidderwink.screens.Tile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
    private val me get() = game.race.cars[0]

    @Before fun clock() {
        ShadowChoreographer.setPaused(true) // frames come as the test moves the clock, not as fast as they can
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun find(says: String) = shown().firstOrNull { (it is Button || it is Tile) && it.contentDescription?.startsWith(says) == true }
    private fun press(says: String) { assertTrue("$says can be pressed", find(says)!!.run { isEnabled && performClick() }); frames(4); ready() }
    /** A race on another table starts when that has been made, in the background. */
    private fun ready() {
        val wanted = PlayActivity::class.java.getDeclaredField("wanted").apply { isAccessible = true }
        var n = 0
        while (wanted.get(activity.get()) != null && n++ < 1000) { Thread.sleep(5); frames(1) }
        assertNull("the race starts", wanted.get(activity.get())); frames(4)
    }
    private fun reads(s: String) = shown().any { it is TextView && s in it.text }
    private fun frames(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    /** What the drawing thread would do. */
    private fun play(n: Int) = repeat(n) { game.step(1 / 60f); if (game.playing) game.heard += game.race.news; game.race.news.clear() }
    private fun save(races: Int, stars: Int = 3) = saved.edit().run {
        for (i in 0 until races) { putInt("stars_$i", if (i % 3 == 2) stars - 1 else stars); if (i % 2 == 0) putInt("crown_$i", 1) }
        apply()
    }

    /** Nothing here asks for a picture by itself, and the flat layer notices what happened as it draws. */
    private fun look(n: Int = 1) = repeat(n) { root.draw(Canvas(Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888))); frames(6) }

    private fun picture(name: String) {
        frames(3)
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        inside(name)
    }

    /** Nothing that can be pressed is too small, off the screen or under something else that can, and no text is cut off. */
    private fun inside(name: String) {
        val d = root.resources.displayMetrics.density
        val pressed = shown().filter { it is Button || it is Tile }
        val places = pressed.map { v -> val at = IntArray(2); v.getLocationInWindow(at); Rect(at[0], at[1], at[0] + v.width, at[1] + v.height) }
        pressed.forEachIndexed { i, v ->
            val r = places[i]
            assertTrue("$name: ${v.contentDescription} is ${r.width() / d} x ${r.height() / d} dp", r.width() >= 48 * d - 1 && r.height() >= 48 * d - 1)
            assertTrue("$name: ${v.contentDescription} is at $r", r.left >= 0 && r.right <= root.width)
            if (v is Button) {
                assertTrue("$name: ${v.contentDescription} is at $r", r.top >= 0 && r.bottom <= root.height)
                places.forEachIndexed { k, o -> if (k != i && pressed[k] is Button) assertFalse("$name: ${v.contentDescription} is under ${pressed[k].contentDescription}", Rect.intersects(r, o)) }
                if (v.text.isNotEmpty()) assertTrue("$name: '${v.text}' fits", v.layout.getEllipsisCount(0) == 0 && v.layout.getLineWidth(0) <= v.width - v.paddingLeft - v.paddingRight + 1)
            } else if (v is TextView && v.maxLines == 1) assertTrue("$name: '${v.text}' fits", v.layout.getLineWidth(0) <= v.width)
        }
    }

    private var down = 0L
    private fun touch(action: Int, vararg at: Pair<Float, Float>) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now
        val ids = Array(at.size) { i -> MotionEvent.PointerProperties().apply { id = i } }
        val where = Array(at.size) { i -> MotionEvent.PointerCoords().apply { x = at[i].first; y = at[i].second; pressure = 1f; size = 1f } }
        MotionEvent.obtain(down, now, action, at.size, ids, where, 0, 0, 1f, 1f, 0, 0, 0, 0).let { hud.dispatchTouchEvent(it); it.recycle() }
    }

    /** Hands the players' cars to a scripted player, who dares [nerve] of what's possible. */
    private fun auto(nerve: Float = 0.94f, until: () -> Boolean) {
        var n = 0
        while (!until() && n++ < 60 * 200) { for (i in 0 until game.people) game.hold(i, Rival.drive(game.race, game.race.cars[i], nerve)); play(1) }
        assertTrue("it gets there", until())
    }

    @Test fun `every sound, picture and piece of music is there`() {
        val assets = RuntimeEnvironment.getApplication().assets
        assertEquals(Happening.entries.map { "${it.name.lowercase()}.wav" }.toSet() + "motor.wav", assets.list("sounds")!!.toSet())
        assertEquals(Place.entries.map { "${it.name.lowercase()}.ogg" }.toSet() + "home.ogg", assets.list("music")!!.toSet())
        assertEquals(Place.entries.map { "${it.name.lowercase()}.webp" }.toSet() + "road.webp" + "logo.webp", assets.list("pictures")!!.toSet())
    }

    @Test fun `from the first screen through a race to the next one`() {
        activity; play(200); picture("title")
        press("Play The Rug 1"); assertTrue(game.live); play(60); picture("lights")
        touch(MotionEvent.ACTION_DOWN, 300f to 300f); play(140); assertTrue(me.speed > 3f); look(); picture("hint")
        touch(MotionEvent.ACTION_UP, 300f to 300f); val v = me.speed; play(10); assertTrue("letting go brakes", me.speed < v)
        hud.onKeyDown(KeyEvent.KEYCODE_SPACE, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SPACE)); assertTrue(me.holding)
        hud.onKeyUp(KeyEvent.KEYCODE_SPACE, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SPACE)); assertFalse(me.holding)
        auto { me.zip > 0.1f && me.lap == 0 }; look(); picture("play")
        press("Pause"); picture("paused")
        val t = game.race.time; play(60); assertEquals(t, game.race.time, 0f)
        touch(MotionEvent.ACTION_DOWN, 640f to 700f); assertFalse("a touch on the card isn't one on the table", me.holding); touch(MotionEvent.ACTION_UP, 640f to 700f)
        press("Carry on"); play(20); picture("count"); assertEquals(t, game.race.time, 0f)
        play(120); assertTrue(game.race.time > t)
        activity.pause(); assertTrue(find("Carry on") != null); activity.resume()
        press("Carry on"); play(100)
        auto { game.race.over }; look(2); picture("won"); look(30); picture("end")
        assertTrue(reads("won") || reads("perfect"))
        assertEquals(3, saved.getInt("stars_0", 0))
        press("Next"); assertEquals(1, game.event.index)
        press("Pause"); press("Home"); press("Exit"); assertTrue(activity.get().isFinishing)
    }

    @Test fun `the map and the garage`() {
        save(8)
        activity; press("All races"); picture("map")
        assertFalse(find("The Railway, race 1")!!.isEnabled && Event.ALL[10].place.needs > 22)
        press("The Rug, race 3"); assertEquals(2, game.event.index)
        press("Pause"); press("Home"); press("Cars"); assertEquals(Shot.GARAGE, game.shot); picture("garage")
        press("The next car"); press("Grape paint"); press("Drive it"); assertEquals("Beetle in Grape", 2 to 5, saved.getInt("body_0", 0) to saved.getInt("coat_0", 0))
        press("Cars"); repeat(2) { press("The car before") }; assertFalse("the last car is still locked", find("44 more")!!.isEnabled); picture("garage-locked")
        press("Player 2"); press("Lime paint"); press("Drive it"); assertEquals(3, saved.getInt("coat_1", 0))
    }

    @Test fun `two players on one tablet`() {
        save(8)
        activity; press("Two players"); picture("map-two"); press("Breakfast, race 1")
        assertEquals(Shot.TABLE, game.shot); assertNotEquals(game.rides[0].coat, game.rides[1].coat); play(200)
        val (a, b) = game.race.cars
        touch(MotionEvent.ACTION_DOWN, 200f to 600f); assertTrue(a.holding && !b.holding)
        touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 200f to 600f, 1100f to 600f); assertTrue(a.holding && b.holding)
        touch(MotionEvent.ACTION_POINTER_UP, 200f to 600f, 1100f to 600f); assertTrue(!a.holding && b.holding)
        play(40); look(); picture("two")
        auto { game.race.over }; look(32); picture("two-end")
        assertTrue(reads("Player")); assertEquals("a race for two gives no stars", 2, saved.getInt("stars_5", 0))
    }

    @Test fun `turning the screen keeps the race and lays everything out again`() {
        save(8); activity; press("Play")
        val race = game.race
        RuntimeEnvironment.setQualifiers("w800dp-h1280dp-port-mdpi")
        activity.configurationChange(); frames(4)
        assertTrue(race === game.race); assertTrue(find("Pause") != null)
        press("Pause"); picture("turned-paused"); press("Home"); picture("turned-title")
        press("All races"); picture("turned-map"); press("Back"); press("Cars"); picture("turned-garage"); press("Back")
        press("Play"); auto { game.race.over }; look(32); picture("turned-end")
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("phone")
    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun `a phone held upright`() = small("upright")

    private fun small(name: String) {
        save(9)
        activity; picture("$name-title")
        press("Cars"); picture("$name-garage"); press("Back")
        press("All races"); picture("$name-map")
        press("Breakfast, race 5"); auto { game.race.time > 6f }; look(); picture("$name-play")
        auto { game.race.over }; look(32); picture("$name-end")
        press("Home"); press("Two players"); press("The Rug, race 1"); auto { game.race.time > 6f }; look(); picture("$name-two")
    }
}
