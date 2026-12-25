package io.github.realmrlogan.wigglewatt

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import io.github.realmrlogan.wigglewatt.play.*
import io.github.realmrlogan.wigglewatt.scene.*
import io.github.realmrlogan.wigglewatt.screens.*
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
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.util.ReflectionHelpers
import java.io.DataOutputStream
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Plays the real screens, but for the graphics chip. Pictures go to build/screens, see-through where the arena would be,
 * each next to what the chip would have been given. tools/shots/shoot.mjs draws that in a browser and puts the two together.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    private val controller by lazy { Robolectric.buildActivity(PlayActivity::class.java).setup() }
    private val root by lazy { controller.get().findViewById<ViewGroup>(android.R.id.content) }
    private val hud by lazy { all(root).filterIsInstance<HudView>().first() }
    private val game: Game by lazy { ReflectionHelpers.getField(controller.get(), "game") }
    private val assets get() = RuntimeEnvironment.getApplication().assets
    private val pictures by lazy { Pictures(assets) }
    private val painter by lazy { Painter(pictures.common.sheet, pictures.of(District.NOODLE).sheet) }
    private val sounds by lazy { Sounds(assets) }
    private val saved get() = RuntimeEnvironment.getApplication().getSharedPreferences("progress", 0)
    private val chip = File("build/chip")

    @Before fun setUp() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(60_000, 0) }
        File("build/screens").mkdirs(); chip.mkdirs()
        File(chip, "shaders.txt").writeText(listOf(GLASS_VERTEX, GLASS_FRAGMENT, GROUND_VERTEX, GROUND_FRAGMENT).joinToString("\n====\n"))
    }

    private fun all(v: View): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { all(v.getChildAt(it)) } else emptyList()
    private fun shown() = all(root).filter { it.isShown }
    private fun pressable(v: View) = v is Button || v is Tile
    private fun find(says: String) = shown().firstOrNull { pressable(it) && it.contentDescription?.startsWith(says) == true }
    private fun press(says: String) { assertTrue("$says can be pressed", find(says)!!.run { isEnabled && performClick() }); idle(4) }
    private fun idle(n: Int) = repeat(n) { ShadowLooper.idleMainLooper(16, TimeUnit.MILLISECONDS) }
    private fun save(vararg what: Pair<String, Int>) = saved.edit().run { for ((k, v) in what) putInt(k, v); apply() }
    private fun saveUpTo(n: Int) = save(*(0 until n).map { "stars$it" to if (it % 3 == 1) 3 else 7 }.toTypedArray())

    private fun first(n: Int) { press("All rounds"); if (find("First time") != null) press("First time"); press("Round $n,") }

    private var was: District? = null
    /** What the drawing thread would do. */
    private fun play(n: Int, how: () -> Unit = {}) = repeat(n) {
        val d = game.arena.level.district; if (d != was) { painter.enter(pictures.of(d).sheet); was = d }
        how(); ArenaView.advance(game, painter, sounds, 1 / 60f)
    }
    /** Hands the round to the scripted player. */
    private fun auto(most: Int, until: (Arena) -> Boolean = { false }) { val p = Autopilot(game.arena, 1f); var n = 0; while (n++ < most && game.arena.phase == Phase.PLAYING && !until(game.arena)) play(1) { p.step() } }
    /** Nothing here asks for a picture by itself, and the flat layer notices what happened as it draws. */
    private fun look() { root.draw(Canvas(Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888))); idle(3) }

    private fun picture(name: String) {
        idle(3); root.getChildAt(0).background = null; hud.readOut = null; if (was == null) play(1)
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val a = game.arena; val c = game.camera
        DataOutputStream(File(chip, "$name.bin").outputStream().buffered()).use { o ->
            o.writeInt(root.width); o.writeInt(root.height); o.writeInt(a.level.district.ordinal); for (v in floatArrayOf(c.x, c.y, c.halfW, c.halfH, a.level.size, a.darkness)) o.writeFloat(v); o.writeInt(MOODS[a.level.district.ordinal].dusk)
            for (q in listOf(painter.glow, painter.glass)) { o.writeInt(q.cornerCount); o.writeInt(q.orderCount); o.writeInt(q.runs); for (i in 0 until q.runs) { o.writeInt(q.runSheet[i]); o.writeInt(q.runEnd[i]) }; for (i in 0 until q.cornerCount * 4) o.writeInt(q.corners[i]); for (i in 0 until q.orderCount) o.writeInt(q.order[i].toInt()) }
        }
        inside(name)
    }

    /** Nothing that can be pressed is too small, off the screen or under something else that can. */
    private fun inside(name: String) {
        val d = root.resources.displayMetrics.density
        val pressed = shown().filter(::pressable)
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
    private fun touch(action: Int, vararg at: Pair<Float, Float>) {
        val now = SystemClock.uptimeMillis(); if (action == MotionEvent.ACTION_DOWN) down = now
        val ids = Array(at.size) { i -> MotionEvent.PointerProperties().apply { id = i } }; val places = Array(at.size) { i -> MotionEvent.PointerCoords().apply { x = at[i].first; y = at[i].second } }
        MotionEvent.obtain(down, now, action, at.size, ids, places, 0, 0, 1f, 1f, 0, 0, 0, 0).let { hud.dispatchTouchEvent(it); it.recycle() }
    }

    @Test fun `every sound, piece of music and picture is there`() {
        assertEquals(What.entries.map { "${it.sound}.wav" }.toSet() + "tap.wav" + "star.wav", assets.list("sounds")!!.toSet())
        assertEquals(District.entries.map { "${it.file}.ogg" }.toSet() + "title.ogg" + "boss.ogg", assets.list("music")!!.toSet())
        for (d in District.entries) { painter.enter(pictures.of(d).sheet); assertEquals(512, pictures.ground(d).w) }
    }

    @Test fun `a new player goes from round to round`() {
        controller; play(60); picture("title")
        press("Play Round 1"); play(80); picture("first"); assertEquals(0, game.arena.level.index)
        // A thumb steers, and a second one hurries.
        touch(MotionEvent.ACTION_DOWN, 300f to 500f); touch(MotionEvent.ACTION_MOVE, 340f to 500f); play(30); assertEquals(0f, game.arena.player.heading, 0.01f)
        touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 340f to 500f, 700f to 500f); play(20); assertTrue(game.arena.player.hurry); picture("hurry")
        touch(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 340f to 500f, 700f to 500f); assertFalse(game.arena.player.hurry)
        touch(MotionEvent.ACTION_MOVE, 300f to 300f); play(60); assertTrue(game.arena.player.heading < -1f); touch(MotionEvent.ACTION_UP, 300f to 300f)
        press("Pause"); picture("paused"); val t = game.arena.time; play(60); assertEquals(t, game.arena.time, 0f)
        press("Carry on"); play(20); picture("count"); assertEquals(t, game.arena.time, 0f); play(120); assertTrue(game.arena.time > t)
        controller.pause(); assertTrue(find("Carry on") != null); controller.resume(); press("Carry on"); play(100)
        auto(9000); assertEquals(Phase.WON, game.arena.phase); play(40); picture("won"); play(120); look(); idle(90); picture("end")
        press("Next"); play(30); assertEquals(1, game.arena.level.index); auto(9000) { it.ringSince < 0.2f && it.done > 0 }; picture("ring")
        press("Pause"); press("Home"); assertFalse(game.playing); press("Exit"); assertTrue(controller.get().isFinishing)
    }

    @Test fun `the lists, the wigglers and the endless night`() {
        saveUpTo(30); save("best" to 212); controller; play(60); picture("title-late")
        press("All rounds"); picture("rounds"); press("Back"); press("Wigglers"); picture("wigglers"); press("Volta"); assertEquals(Skin.VOLTA.ordinal, saved.getInt("skin", 0)); assertFalse(find("Needs")!!.isEnabled); press("Back")
        press("All rounds"); press("All Night"); play(10); auto(3000) { it.time > 40f }; picture("night"); if (game.arena.phase == Phase.PLAYING) press("Pause") else { play(200); look() }; press("Home")
        saveUpTo(54); press("All rounds"); picture("rush"); press("First time"); press("Rush hour"); press("Rush hour 1"); assertTrue(game.arena.level.rush)
    }

    /** Pictures of one round in each district, and of every boss. */
    @Test fun `every district`() {
        saveUpTo(54); save("skin" to 0); controller
        for ((i, n) in listOf(6, 15, 24, 31, 42, 51).withIndex()) { save("skin" to listOf(0, 1, 3, 4, 7, 5)[i]); first(n); play(5); auto(4000) { it.time > 26f && it.player.alive && it.player.insulated <= 0f && it.player.long > 34f }; picture("round-$n"); press("Pause"); press("Home") }
    }
    @Test fun `every boss`() {
        saveUpTo(54); controller
        for (n in 9..54 step 9) { save("skin" to n / 9); first(n); play(5); val b = game.arena.boss!!; auto(3000) { it.time > 7f && b.hits < b.kind.hits - 1 && b.dizzy <= 0f && (b.puff > 0.8f || n == 45) && it.player.alive && kotlin.math.hypot(it.player.x - b.x, it.player.y - b.y) < 11f }; if (game.arena.phase == Phase.PLAYING) { picture("boss-${n / 9}"); press("Pause"); press("Home") } else { play(200); look(); press("Home") } }
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land-xhdpi") fun `a small phone`() = small("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `a long phone`() = small("phone")
    @Test @Config(qualifiers = "w800dp-h1280dp-port-mdpi") fun `a tablet that can't be turned`() = small("upright")

    private fun small(name: String) {
        saveUpTo(30); save("best" to 212); controller; play(60); picture("$name-title")
        press("Wigglers"); picture("$name-wigglers"); press("Back"); press("All rounds"); picture("$name-rounds")
        press("Round 15,"); play(5); auto(4000) { it.time > 24f && it.player.alive }; picture("$name-play"); press("Pause"); picture("$name-paused"); press("Again"); play(5)
        auto(20000); play(200); look(); idle(90); picture("$name-end")
        press("Home"); first(27); play(100); picture("$name-boss")
    }

    /** How long one frame takes to get ready, in the fullest arena there is. */
    @Test fun `a full arena is quick to draw`() {
        val a = Arena(Level.ALL[52], 3, show = true); repeat(3000) { a.step(); a.events.clear() }
        val c = Camera(); var corners = 0; val times = LongArray(600)
        painter.enter(pictures.of(District.TOWER).sheet)
        for (i in times.indices) { a.step(); a.events.clear(); c.follow(a, 1 / 60f); val t = System.nanoTime(); painter.step(1 / 60f); painter.draw(a, c); times[i] = System.nanoTime() - t; corners = maxOf(corners, painter.glass.cornerCount) }
        times.sort(); println("Frame: ${times[300] / 1000} us, slow ${times[590] / 1000} us, $corners corners")
        assertTrue("corners: $corners", corners < 20000)
    }
}
